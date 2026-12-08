package openhouse.rtc;

import java.nio.ByteBuffer;
import java.util.function.Predicate;

public final class Pacer {
    public static final long TICK_MS = 50;
    static final String LABEL = "oh-ping";

    static final java.util.concurrent.ScheduledExecutorService CLOCK = java.util.concurrent.Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r, "openhouse pacer");
        t.setDaemon(true);
        return t;
    });
    static final long TARGET_NS = Long.getLong("oh.pacer.target", 18) * 1_000_000L, CLEAN_NS = Long.getLong("oh.pacer.clean", 8) * 1_000_000L;

    static final double GROW0 = Double.parseDouble(System.getProperty("oh.pacer.grow0", "1.08"));
    static final double START = Integer.getInteger("oh.pacer.start", 256) * 1024.0, MIN = 48 * 1024, MAX = 64.0 * 1024 * 1024;
    static final long BASE_WINDOW_NS = 30_000_000_000L;

    public static final int PIECE = Integer.getInteger("oh.pacer.piece", 4096);

    final Predicate<byte[]> ping_out;
    public volatile boolean on;
    double rate = START;
    long credit_t;
    long base = Long.MAX_VALUE, base_at;
    long recent = Long.MAX_VALUE;
    long last_cut, last_pong;
    double ceiling;
    int sent_since, got_since;
    boolean limited;
    long seq, ticks, last_q;

    public volatile java.util.function.LongSupplier buffered = () -> 0;
    static final long BACKED_UP = 24 * 1024;

    public Pacer(Predicate<byte[]> ping_out) { this.ping_out = ping_out; on = true; credit_t = System.nanoTime(); }

    public synchronized void tick() {
        long now = System.nanoTime();
        byte[] p = new byte[17];
        ByteBuffer.wrap(p).put((byte) 'P').putLong(seq++).putLong(now);
        boolean went = false;
        try { went = ping_out.test(p); } catch (Throwable ignored) { }
        if (!went) return;
        if (sent_since == 0 && got_since == 0 && last_pong == 0) last_pong = now;
        sent_since++;
        if (!on) return;

        if (++ticks % 2 != 0) return;
        long q = recent == Long.MAX_VALUE ? -1 : recent - base;

        long b2 = base == Long.MAX_VALUE ? 0 : base;
        boolean silent = got_since == 0 && sent_since >= 2 && now - last_pong > Math.max(400_000_000L, 2 * b2 + 200_000_000L);

        boolean lost = silent && last_q > CLEAN_NS;
        long buf = 0;
        try { buf = buffered.getAsLong(); } catch (Throwable ignored) { }
        boolean ours = buf > BACKED_UP;
        if ((lost || (q > TARGET_NS && !ours)) && now - last_cut > 250_000_000L) {
            ceiling = rate;
            rate = Math.max(MIN, rate * (lost ? 0.7 : 0.85));
            last_cut = now;
        } else if (q >= 0 && q < CLEAN_NS && limited) {

            rate = Math.min(MAX, rate * (ceiling == 0 ? GROW0 : rate < ceiling * 0.8 ? 1.12 : 1.03));
        }
        if (q >= 0) last_q = q;
        if (got_since > 0 || silent) { sent_since = 0; got_since = 0; recent = Long.MAX_VALUE; }
        limited = false;

    }

    public synchronized void pong(byte[] b) {
        if (b.length != 17 || b[0] != 'P') return;
        long now = System.nanoTime();
        long rtt = now - ByteBuffer.wrap(b, 9, 8).getLong();
        if (rtt <= 0 || rtt > 10_000_000_000L) return;
        last_pong = now;
        got_since++;
        if (rtt < recent) recent = rtt;
        if (rtt < base || now - base_at > BASE_WINDOW_NS) { base = rtt; base_at = now; }

    }

    public void pay(int n) throws InterruptedException {
        long wait;
        synchronized (this) {
            if (!on) return;
            long now = System.nanoTime();
            credit_t = Math.max(credit_t, now - 20_000_000L) + (long) (n * 1e9 / rate);
            wait = credit_t - now;
            if (wait > 0) limited = true;
        }
        if (wait > 0) Thread.sleep(wait / 1_000_000, (int) (wait % 1_000_000));
    }

    public synchronized String state() {
        return String.format(java.util.Locale.ROOT, "%s %.0f KB/s base %.0f ms", on ? "on" : "off", rate / 1024, base == Long.MAX_VALUE ? -1.0 : base / 1e6);
    }
}
