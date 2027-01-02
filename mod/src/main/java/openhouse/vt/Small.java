package openhouse.vt;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;

public final class Small {
    private Small() { }

    public static final class No extends IOException {
        public final int code;
        No(int code) { super("HTTP " + code); this.code = code; }
    }
    public static final class Big extends IOException { Big() { super("too big"); } }
    public static final class Moved extends IOException { Moved(String s) { super("the file changed size (" + s + ")"); } }
    private static final class Crawl extends IOException { Crawl() { super("the connection is too slow right now"); } }

    static final int LOOK = 3000, CALM = 15000, CRAWL = 50, GOES = 5;
    static final int[] WAIT = { 3000, 4000, 5000, 6000, 10000 };

    private static final class Got {
        final ByteArrayOutputStream b = new ByteArrayOutputStream(); String tag; int slow;
        long from = -1, to, len; String[] where; java.util.function.LongConsumer on;
    }

    public static byte[] get(String url, int cap, String agent, int max_ms) throws IOException { return run(url, cap, agent, max_ms, max_ms * 4L, new Got()); }

    public static byte[] range(String url, long from, long to, long len, String agent, int max_ms, String[] where, java.util.function.LongConsumer on) throws IOException {
        Got g = new Got();
        g.from = from; g.to = to; g.len = len; g.where = where; g.on = on;

        return run(url, Integer.MAX_VALUE, agent, max_ms, Math.max(max_ms * 4L, (to - from) / 8), g);
    }

    private static byte[] run(String url, int cap, String agent, int max_ms, long all_ms, Got g) throws IOException {
        long t0 = System.nanoTime();
        for (int dry = 0; ; ) {
            int was = g.b.size();
            try {
                if (pull(url, cap, agent, g, WAIT[dry], g.slow < GOES ? LOOK : CALM)) return g.b.toByteArray();
                if ((System.nanoTime() - t0) / 1_000_000 > all_ms) throw new Crawl();
                dry = 0; g.slow++;
            }
            catch (No | Big | Moved | Crawl e) { throw e; }
            catch (IOException e) {
                dry = g.b.size() > was ? 0 : dry + 1;
                if (dry >= WAIT.length || (System.nanoTime() - t0) / 1_000_000 > (dry == 0 ? all_ms : max_ms)) throw e;
            }
        }
    }

    private static boolean pull(String url, int cap, String agent, Got g, int wait, int look) throws IOException {

        boolean part = g.from >= 0;
        if (!part && g.tag == null) g.b.reset();
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        boolean done = false;
        try {
            c.setConnectTimeout(wait);
            c.setReadTimeout(wait);
            c.setRequestProperty("User-Agent", agent);
            if (part) c.setRequestProperty("Range", "bytes=" + (g.from + g.b.size()) + "-" + (g.to - 1));
            else if (g.b.size() > 0) { c.setRequestProperty("Range", "bytes=" + g.b.size() + "-"); c.setRequestProperty("If-Range", g.tag); }
            int code = c.getResponseCode();
            if (code != 206 && (part || code != 200)) throw new No(code);
            String cr = c.getHeaderField("Content-Range");
            if (part && g.len >= 0 && (cr == null || !cr.endsWith("/" + g.len))) throw new Moved(cr);
            if (g.where != null) g.where[0] = c.getURL().toString();
            if (code == 200) g.b.reset();
            String tag = c.getHeaderField("ETag");
            g.tag = tag != null && tag.startsWith("\"") && "bytes".equalsIgnoreCase(c.getHeaderField("Accept-Ranges")) ? tag : code == 206 ? g.tag : null;
            long len = c.getContentLengthLong(), here = 0, mark = 0, t0 = System.nanoTime(), at = t0;
            try (InputStream in = c.getInputStream()) {
                byte[] buf = new byte[16384];
                for (int n; (n = in.read(buf)) > 0; ) {
                    if (g.b.size() + n > cap) throw new Big();
                    g.b.write(buf, 0, n);
                    here += n;
                    if (g.on != null) g.on.accept(n);
                    long now = System.nanoTime();
                    if (here > 200_000 && here > CRAWL * 2L * (now - t0) / 1_000_000) g.slow = 0;
                    if (!part && g.tag == null || now - at < look * 1_000_000L) continue;
                    if (here - mark < (long) CRAWL * look && here < len) return false;
                    mark = here; at = now;
                }
            }
            Parts.whole(c, here);
            return done = true;
        } finally { if (!done) c.disconnect(); }
    }
}
