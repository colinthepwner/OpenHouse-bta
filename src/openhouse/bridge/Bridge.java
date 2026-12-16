package openhouse.bridge;

import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.zip.DataFormatException;
import java.util.zip.Deflater;
import java.util.zip.Inflater;

public final class Bridge {
    public static final int P7 = 29444, P8 = 32769;

    public static String name(int proto) { return openhouse.Bta.nameOf(proto); }
    static boolean known(int proto) { int f = openhouse.Bta.fam(proto); return f == 7 || f == 8 || f == 72; }
    static boolean is8(int proto) { return openhouse.Bta.fam(proto) == 8; }
    static boolean old_text(int proto) { openhouse.Bta.V v = openhouse.Bta.byProto(proto); return v != null && v.old_text; }

    static boolean relabel_only(int a, int b) {
        return openhouse.Bta.fam(a) == openhouse.Bta.fam(b) && old_text(a) == old_text(b) && openhouse.Bta.old(a) == openhouse.Bta.old(b) && !openhouse.Bta.gap(a, b);
    }

    public static int probe(String host, int port, int timeout) {
        try (Socket s = new Socket()) {
            s.connect(new InetSocketAddress(host, port), timeout);
            s.setSoTimeout(timeout);
            DataOutputStream o = new DataOutputStream(s.getOutputStream());
            o.writeByte(254);
            o.writeByte(1);
            o.writeByte(250);
            utf16(o, "BTAPingHost");
            o.writeShort(7 + 2 * "127.0.0.1".length());
            o.writeByte(0);
            utf16(o, "127.0.0.1");
            o.writeInt(port);
            o.flush();
            DataInputStream in = new DataInputStream(new BufferedInputStream(s.getInputStream()));
            int first = in.read();

            if (first < 0) return BetaLayer.BETA;
            if (first != 255) return 0;
            String t = rd_utf16(in, 1024);

            if (!t.startsWith("§1")) return BetaLayer.BETA;
            String[] f = t.split("\0");
            return f.length > 1 ? Integer.parseInt(f[1].trim()) : 0;
        } catch (Exception e) {
            return 0;
        }
    }

    public static final class HostInfo {
        public String[] msg_keys, msg_text;
        public final Map<String, String> titles = new HashMap<>();

        public final Map<Integer, String> bkind = new HashMap<>(), ikind = new HashMap<>();
        public final Map<Integer, Integer> brgb = new HashMap<>(), blight = new HashMap<>();
        public final Map<Integer, Float> bheight = new HashMap<>();
        public final Map<Integer, String> bface = new HashMap<>();
        public final Map<Integer, String> names = new HashMap<>();
        public final Map<Integer, String> keys = new HashMap<>();
        public final Map<String, Integer> by_key = new HashMap<>();
        public final Map<Integer, String> worlds = new HashMap<>();
        public final Map<Integer, String> biomes = new HashMap<>();
        public final Map<String, String> ekind = new HashMap<>();
        public final Map<String, float[]> esize = new HashMap<>();

        void key(int id, String k) { if (k == null || k.isEmpty()) return; keys.put(id, k); by_key.putIfAbsent(k, id); }

        public static HostInfo parse(java.util.List<String> lines) {
            HostInfo h = new HostInfo();
            java.util.List<String> keys = new java.util.ArrayList<>(), text = new java.util.ArrayList<>();
            for (String l : lines) {
                String[] f = l.split("\t", -1);
                try {
                    if (f[0].equals("B") && f.length >= 7) {
                        int id = Integer.parseInt(f[1]);
                        h.key(id, f[2]);
                        h.bkind.put(id, f[3]);
                        h.brgb.put(id, Integer.parseInt(f[4], 16));
                        h.blight.put(id, Integer.parseInt(f[5]));
                        h.bheight.put(id, Float.parseFloat(f[6]));
                        if (f.length > 7) h.names.put(id, f[7]);
                        if (f.length > 8 && f[8].length() == 16) h.bface.put(id, f[8]);
                    } else if (f[0].equals("I") && f.length >= 4) {
                        h.ikind.put(Integer.parseInt(f[1]), f[3]);
                        h.key(Integer.parseInt(f[1]), f[2]);
                        if (f.length > 4) h.names.put(Integer.parseInt(f[1]), f[4]);
                    } else if (f[0].equals("L") && f.length >= 3) {
                        h.titles.put(f[1], f[2]);
                    } else if (f[0].equals("E") && f.length >= 5) {
                        h.ekind.put(f[1], f[2]);
                        h.esize.put(f[1], new float[] { Float.parseFloat(f[3]), Float.parseFloat(f[4]) });
                    } else if (f[0].equals("G") && f.length >= 3) {
                        h.biomes.put(Integer.parseInt(f[1]), f[2]);
                    } else if (f[0].equals("W") && f.length >= 3) {
                        h.worlds.put(Integer.parseInt(f[1]), f[2]);
                    } else if (f[0].equals("M") && f.length >= 3) {
                        keys.add(f[1]); text.add(f[2]);
                    }
                } catch (RuntimeException ignored) { }
            }
            h.msg_keys = keys.toArray(new String[0]);
            h.msg_text = text.toArray(new String[0]);
            return h;
        }
    }

    final int srv;
    final HostInfo info;
    final java.util.function.Consumer<String> log;
    volatile int cli;
    volatile boolean xlate;
    final CountDownLatch decided = new CountDownLatch(1);
    volatile boolean ping_fix;
    volatile boolean relabel;

    boolean same() { return cli != 0 && openhouse.Bta.dfam(cli) == openhouse.Bta.dfam(srv); }

    volatile Thread up_thread;
    int receiver() { return Thread.currentThread() == up_thread ? srv : cli; }

    int fit(int id) {
        if (id <= 0) return id;
        int r = receiver();
        if (r == cli && cli_slots.get(id)) return id;
        if (r == cli && beta != null && BetaLayer.is_code(id)) return id;
        if (r == cli && beta != null && is_mod(id)) return beta.mod_code(id, stand_in(id)[0]);
        if (r == cli && beta != null && is_mod_item(id) && beta.has_item_art(id)) return beta.mod_code(id, item_stand_in(id));
        if (r == srv && beta != null && BetaLayer.is_code(id)) return beta.host_of(id);
        if (r == cli && !cli_has.isEmpty()) {
            if (cli_has.get(id)) return id;
            if (id >= 16384) return item_stand_in(id);

            int t = openhouse.Bta.fit(r, id);
            if (t != id && cli_has.get(t & 0xfffff)) return t;
            int s = stand_in(id)[0];

            if (!cli_has.get(s & 0xfffff)) { int s2 = openhouse.Bta.fit(r, s & 0xfffff); s = cli_has.get(s2) ? s2 : 1; }
            return s;
        }
        return openhouse.Bta.fit(r, id);
    }

    public volatile BetaLayer beta;

    public volatile String srv_label;
    String srv_name() { return srv_label != null ? srv_label : "BTA " + name(srv); }

    boolean is_mod(int id) {
        HostInfo h = info;
        if (h == null || id <= 0 || id >= 16384) return false;
        String k = h.keys.get(id);
        return k != null && !k.startsWith("minecraft:") && h.bkind.containsKey(id);
    }

    public Bridge(int server_proto, HostInfo info, java.util.function.Consumer<String> log) {
        this.srv = server_proto;
        this.info = info;
        this.log = log;

        boolean host8 = is8(server_proto);
        String[] hs = host8 ? BIOMES_8 : BIOMES_7;
        if (info != null && !info.biomes.isEmpty()) {
            int top = 0;
            for (int k : info.biomes.keySet()) top = Math.max(top, k);
            hs = new String[top + 1];
            for (Map.Entry<Integer, String> e : info.biomes.entrySet()) if (e.getKey() >= 0) hs[e.getKey()] = e.getValue();
        }
        String[] cs = host8 ? BIOMES_7 : BIOMES_8;
        bio_down = biome_map(hs, cs, host8);
        bio_up = biome_map(cs, hs, !host8);
        bio_none = (byte) index(hs, "overworld.plains");
    }

    static final String[] BIOMES_7 = {"nether.nether","overworld.birch_forest","overworld.boreal_forest","overworld.caatinga","overworld.caatinga.plains","overworld.desert","overworld.forest","overworld.glacier","overworld.grasslands","overworld.hell","overworld.meadow","overworld.outback","overworld.outback.grassy","overworld.plains","overworld.rainforest","overworld.retro","overworld.seasonal_forest","overworld.shrubland","overworld.swampland","overworld.swampland.muddy","overworld.taiga","overworld.tundra","paradise.paradise"};
    static final String[] BIOMES_8 = {"drift.drift","nether.crag","nether.crystal_forest","nether.crystal_plains","nether.legacy.hell","nether.old_world","nether.old_world.desert","nether.shelf","nether.sulfur_pools","nether.volcanic_islands","overworld.birch_forest","overworld.boreal_forest","overworld.caatinga","overworld.caatinga.plains","overworld.desert","overworld.forest","overworld.glacier","overworld.grasslands","overworld.hell","overworld.legacy.desert","overworld.legacy.forest","overworld.legacy.plains","overworld.legacy.rainforest","overworld.legacy.savanna","overworld.legacy.seasonal_forest","overworld.legacy.shrubland","overworld.legacy.swampland","overworld.legacy.taiga","overworld.legacy.tundra","overworld.meadow","overworld.outback","overworld.outback.grassy","overworld.plains","overworld.rainforest","overworld.retro","overworld.seasonal_forest","overworld.shrubland","overworld.swampland","overworld.swampland.muddy","overworld.taiga","overworld.tundra"};
    final byte[] bio_down, bio_up;
    final byte bio_none;

    static int index(String[] a, String k) {
        for (int i = 0; i < a.length; i++) if (k.equals(a[i])) return i;
        return -1;
    }

    static byte[] biome_map(String[] src, String[] dst, boolean from8) {
        byte[] m = new byte[256];
        int plains = Math.max(0, index(dst, "overworld.plains"));
        for (int i = 0; i < 256; i++) {
            String k = i < src.length ? src[i] : null;
            int to = -1;
            if (k != null) {
                to = index(dst, k);
                if (to < 0 && from8) {
                    if (k.startsWith("overworld.legacy.")) to = index(dst, k.equals("overworld.legacy.savanna") ? "overworld.plains" : "overworld." + k.substring(17));
                    else if (k.startsWith("nether.")) to = index(dst, "nether.nether");
                    else if (k.startsWith("drift.")) to = index(dst, "paradise.paradise");
                } else if (to < 0) {
                    if (k.equals("nether.nether")) to = index(dst, "nether.legacy.hell");
                    else if (k.equals("paradise.paradise")) to = index(dst, "drift.drift");
                }
            }
            m[i] = (byte) (to < 0 ? plains : to);
        }
        return m;
    }

    public boolean bridging() { return xlate; }

    static final boolean DEBUG = System.getenv("OPENHOUSE_DEBUG") != null;
    void dbg(String m) { if (DEBUG) log.accept("bridge: " + m); }

    static final boolean COUNT = System.getenv("OPENHOUSE_BRIDGE_COUNT") != null;
    final long[] cnt_dn = new long[256], cnt_up = new long[256];
    final Map<String, long[]> cnt_ch = new java.util.concurrent.ConcurrentHashMap<>();
    volatile long cnt_at;
    void counted(int id, boolean up) {
        if (!COUNT) return;
        (up ? cnt_up : cnt_dn)[id & 255]++;
        long now = System.currentTimeMillis();
        if (cnt_at == 0) cnt_at = now;
        if (now - cnt_at < 15000) return;
        synchronized (cnt_dn) {
            if (now - cnt_at < 15000) return;
            cnt_at = now;
            StringBuilder b = new StringBuilder("bridge count: down");
            for (int i = 0; i < 256; i++) if (cnt_dn[i] > 0) { b.append(' ').append(i).append('x').append(cnt_dn[i]); cnt_dn[i] = 0; }
            b.append(" | up");
            for (int i = 0; i < 256; i++) if (cnt_up[i] > 0) { b.append(' ').append(i).append('x').append(cnt_up[i]); cnt_up[i] = 0; }
            for (Map.Entry<String, long[]> e : cnt_ch.entrySet()) b.append(" | ").append(e.getKey()).append(' ').append(e.getValue()[0]).append("x ").append(e.getValue()[1]).append('b');
            cnt_ch.clear();
            log.accept(b.toString());
        }
    }
    void counted_ch(boolean up, String ch, int len, boolean dropped) {
        if (!COUNT) return;
        long[] c = cnt_ch.computeIfAbsent((up ? "up " : "down ") + ch + (dropped ? " DROPPED" : ""), k -> new long[2]);
        c[0]++; c[1] += Math.max(0, len);
    }

    private final Object cli_lock = new Object(), srv_lock = new Object();
    private volatile OutputStream to_cli, to_srv;

    public void up(InputStream raw, OutputStream out) throws IOException {
        to_srv = out;
        up_thread = Thread.currentThread();
        DataInputStream in = new DataInputStream(new BufferedInputStream(raw, 16384));
        try {
            if (known(srv)) sniff(in, out);
        } finally {
            if (decided.getCount() > 0) decided.countDown();
        }
        if (!xlate) { copy(in, out, srv_lock); return; }
        Pk p = new Pk(in, is8(cli), is8(srv), true);
        p.text(old_text(cli), old_text(srv));
        p.dia(openhouse.Bta.old(cli), openhouse.Bta.old(srv));
        try {
            while (true) {
                int id = in.read();
                if (id < 0) return;
                p.begin(id);
                counted(id, true);
                c2s(p, id);
                p.flush_to(out, srv_lock, in.available() == 0);
            }
        } catch (IOException e) {

            if (!(e instanceof EOFException) && !(e instanceof java.net.SocketException)) tell_player(e);
            throw e;
        }
    }

    void tell_player(Exception e) {
        try {
            log.accept("bridge failed (" + name(cli) + " player, " + name(srv) + " server): " + e.getMessage());
            ByteArrayOutputStream b = new ByteArrayOutputStream();
            DataOutputStream w = new DataOutputStream(b);
            w.writeByte(255);
            String why = "OpenHouse couldn't translate between BTA " + name(cli) + " and " + name(srv) + ". Tell the host: " + e.getMessage();
            utf16(w, why.length() > 250 ? why.substring(0, 250) : why);
            inject_cli(b);
        } catch (Exception ignored) { }
    }

    private void sniff(DataInputStream in, OutputStream out) throws IOException {
        try {
            sniff_(in, out);
        } catch (EOFException e) {
            throw e;
        } catch (IOException | RuntimeException e) {
            if (xlate) throw e;
            dbg("start didn't parse (" + e + "), copying as it is");
            in.reset();
        }
    }

    private void sniff_(DataInputStream in, OutputStream out) throws IOException {
        ByteArrayOutputStream b = new ByteArrayOutputStream();
        DataOutputStream w = new DataOutputStream(b);
        while (true) {
            in.mark(70000);
            int id = in.read();
            dbg("player's first packets: " + id);
            if (id < 0) return;
            if (id == 2) {
                w.writeByte(2);
                utf8(w, rd_utf8(in, 16));
                send(out, srv_lock, b, true);
                continue;
            }
            if (id == 254) {
                int payload = in.readUnsignedByte(), ident = in.readUnsignedByte();
                String what = rd_utf16(in, 255);
                in.readUnsignedShort();
                int pv = in.readUnsignedByte();
                String host = rd_utf16(in, 255);
                int port = in.readInt();

                int them = 0;
                for (openhouse.Bta.V v : openhouse.Bta.ALL) if ((v.proto & 255) == pv && known(v.proto)) { them = v.proto; break; }
                if (them != 0 && them != srv) { cli = them; ping_fix = true; }
                w.writeByte(254); w.writeByte(payload); w.writeByte(ident); utf16(w, what);
                w.writeShort(7 + 2 * host.length()); w.writeByte(pv); utf16(w, host); w.writeInt(port);
                send(out, srv_lock, b, true);
                return;
            }

            if (id == 250) {
                w.writeByte(250);
                utf8(w, rd_utf8(in, 128));
                int len = in.readInt();
                if (len < 0 || len >= 32768) throw new IOException("a " + len + " byte payload");
                byte[] d = new byte[len];
                in.readFully(d);
                w.writeInt(len);
                w.write(d);
                send(out, srv_lock, b, true);
                continue;
            }
            if (id == 1) {
                int proto = in.readInt();
                dbg("login says " + proto);
                if (proto == srv || !known(proto)) { in.reset(); return; }
                cli = proto;
                Pk p = new Pk(in, is8(cli), is8(srv), true);
                p.text(old_text(cli), old_text(srv));
                p.dia(openhouse.Bta.old(cli), openhouse.Bta.old(srv));
                p.begin(1);
                p.o.writeInt(srv);
                login_rest(p);
                if (relabel_only(cli, srv)) {

                    relabel = true;
                    log.accept("a BTA " + name(proto) + " player on this " + srv_name() + " server (same packets, protocol swapped)");
                    p.flush_to(out, srv_lock, true);
                    return;
                }
                xlate = true;
                log.accept("bridging a BTA " + name(proto) + " player to this " + srv_name() + " server");

                if (srv_oh) send(out, srv_lock, bridged_note(), false);
                p.flush_to(out, srv_lock, true);
                return;
            }
            in.reset();
            return;
        }
    }

    public void down(InputStream raw, OutputStream out) throws IOException {
        to_cli = out;
        DataInputStream in = new DataInputStream(new BufferedInputStream(raw, 65536));
        if (known(srv)) {
            try {
                pre_login(in, out);
            } catch (EOFException e) {
                return;
            } catch (IOException | RuntimeException e) {

                dbg("server's start didn't parse (" + e + ")");
                in.reset();
                try { decided.await(); } catch (InterruptedException ie) { throw new IOException(ie); }
            }
        }
        if (!xlate) { copy(in, out, cli_lock); return; }
        Pk p = new Pk(in, is8(srv), is8(cli), false);
        p.text(old_text(srv), old_text(cli));
        p.dia(openhouse.Bta.old(srv), openhouse.Bta.old(cli));
        try {
            while (true) {
                int id = in.read();
                if (id < 0) return;
                if (id == 1) send(out, cli_lock, bridged_note(), false);
                p.begin(id);
                counted(id, false);
                s2c(p, id);
                p.flush_to(out, cli_lock, in.available() == 0);
            }
        } catch (IOException e) {

            if (!(e instanceof EOFException) && !(e instanceof java.net.SocketException)) tell_player(e);
            throw e;
        }
    }

    private void pre_login(DataInputStream in, OutputStream out) throws IOException {
        {
            while (decided.getCount() > 0 || ping_fix) {
                in.mark(70000);
                int id = in.read();
                dbg("server's first packets: " + id);
                if (id < 0) return;
                if (id == 2) {
                    ByteArrayOutputStream b = new ByteArrayOutputStream();
                    DataOutputStream w = new DataOutputStream(b);
                    w.writeByte(2);
                    utf8(w, rd_utf8(in, 32767));
                    send(out, cli_lock, b, true);
                    continue;
                }

                if (id == 250 || id == 0) {
                    if (id == 250) srv_oh = true;
                    ByteArrayOutputStream b = new ByteArrayOutputStream();
                    DataOutputStream w = new DataOutputStream(b);
                    w.writeByte(id);
                    String ch = "";
                    if (id == 250) {
                        utf8(w, ch = rd_utf8(in, 128));
                        int len = in.readInt();

                        if (len < 0 || len >= 32768) {
                            if (len > 0 && len < 1 << 24) in.readFully(new byte[len]);
                            if (BIG_SAID.add(ch)) log.accept("bridge: dropped a " + len + " byte " + ch + " payload before the login (too long for the other end)");
                            continue;
                        }
                        w.writeInt(len);
                        if (len > 0) { byte[] d = new byte[len]; in.readFully(d); w.write(d); }
                        dbg("server's early channel " + ch + " (" + len + ")");
                    }

                    if (ch.length() > 20 && decided.getCount() > 0) { held.add(b.toByteArray()); continue; }
                    send(out, cli_lock, b, true);
                    continue;
                }
                if (id == 255) {
                    String why = rd_utf16(in, 32767);
                    if (ping_fix && why.startsWith("§1\0")) {
                        String[] f = why.split("\0", -1);
                        if (f.length > 2) { f[1] = String.valueOf(cli); why = String.join("\0", f); }
                    }
                    ByteArrayOutputStream b = new ByteArrayOutputStream();
                    DataOutputStream w = new DataOutputStream(b);
                    w.writeByte(255);
                    utf16(w, why);
                    send(out, cli_lock, b, true);
                    continue;
                }
                in.reset();
                try { decided.await(); } catch (InterruptedException e) { throw new IOException(e); }
                break;
            }
        }
        for (byte[] h : held) {
            if (short_ch()) { dbg("dropped an early payload this player can't read"); continue; }
            ByteArrayOutputStream b = new ByteArrayOutputStream();
            b.write(h);
            send(out, cli_lock, b, true);
        }
        held.clear();
    }

    final java.util.List<byte[]> held = new java.util.ArrayList<>();
    boolean short_ch() { openhouse.Bta.V v = cli == 0 ? null : openhouse.Bta.byProto(cli); return v != null && v.fam == 72; }

    static void copy(InputStream in, OutputStream out, Object lock) throws IOException {
        byte[] buf = new byte[16384];
        int n;
        long fat = 0;
        while ((n = in.read(buf)) > 0) {
            synchronized (lock) {
                out.write(buf, 0, n);
                if (in.available() == 0 || due(fat)) { out.flush(); fat = System.nanoTime(); }
            }
        }
    }

    static boolean due(long fat) { return System.nanoTime() - fat > 250_000_000L; }

    static void send(OutputStream out, Object lock, ByteArrayOutputStream b, boolean flush) throws IOException {
        synchronized (lock) {
            b.writeTo(out);
            if (flush) out.flush();
        }
        b.reset();
    }

    void inject_cli(ByteArrayOutputStream b) throws IOException { OutputStream o = to_cli; if (o != null) send(o, cli_lock, b, true); }
    void inject_srv(ByteArrayOutputStream b) throws IOException { OutputStream o = to_srv; if (o != null) send(o, srv_lock, b, true); }

    volatile int my_eid = -1;
    final Map<Integer, String> ent_names = new HashMap<>();
    final Map<Integer, Integer> state_id = new HashMap<>();
    final Map<Integer, Integer> made_state = new HashMap<>();
    volatile short action_cnt = 1;
    final Set<Integer> dropped_ents = new HashSet<>();
    final Map<Integer, String> ent_type = new java.util.concurrent.ConcurrentHashMap<>();
    volatile byte[] carried;

    final class Pk {
        final DataInputStream in;
        final boolean a8, b8, c2s;
        final ByteArrayOutputStream buf = new ByteArrayOutputStream(1024);
        final DataOutputStream o = new DataOutputStream(buf);
        int mark;

        Pk(DataInputStream in, boolean a8, boolean b8, boolean c2s) { this.in = in; this.a8 = a8; this.b8 = b8; this.c2s = c2s; }

        boolean a_old, b_old;
        void text(boolean a, boolean b) { a_old = a; b_old = b; }

        int ao, bo;
        void dia(int a, int b) { ao = a; bo = b; }

        String t16(int max, int old_max) throws IOException {
            String s = a_old ? rd_utf8(in, Math.max(max, old_max)) : rd_utf16(in, Math.max(max, old_max));
            if (bo != 0) s = cut_utf8(s, old_max);
            if (b_old) utf8(o, s); else utf16(o, s);
            return s;
        }
        String t16(int max) throws IOException {
            String s = a_old ? rd_utf8(in, max) : rd_utf16(in, max);
            if (b_old) utf8(o, s); else utf16(o, s);
            return s;
        }

        void begin(int id) throws IOException { mark = buf.size(); o.writeByte(id); }

        void drop() { byte[] keep = java.util.Arrays.copyOf(buf.toByteArray(), mark); buf.reset(); buf.write(keep, 0, keep.length); }
        long fat;
        void flush_to(OutputStream out, Object lock, boolean flush) throws IOException {
            flush |= due(fat);
            if (flush) fat = System.nanoTime();
            if (buf.size() == 0) { if (flush) synchronized (lock) { out.flush(); } return; }
            send(out, lock, buf, flush);
        }

        void reid(int id) { byte[] b = buf.toByteArray(); b[mark] = (byte) id; buf.reset(); buf.write(b, 0, b.length); }

        int i8() throws IOException { int v = in.readByte(); o.writeByte(v); return v; }
        int u8() throws IOException { int v = in.readUnsignedByte(); o.writeByte(v); return v; }
        int i16() throws IOException { int v = in.readShort(); o.writeShort(v); return v; }
        int i32() throws IOException { int v = in.readInt(); o.writeInt(v); return v; }
        long i64() throws IOException { long v = in.readLong(); o.writeLong(v); return v; }
        float f32() throws IOException { float v = in.readFloat(); o.writeFloat(v); return v; }
        double f64() throws IOException { double v = in.readDouble(); o.writeDouble(v); return v; }
        void n(int count) throws IOException { byte[] b = new byte[count]; in.readFully(b); o.write(b); }
        String s8(int max) throws IOException { String s = rd_utf8(in, max); utf8(o, s); return s; }
        String s16(int max) throws IOException { String s = rd_utf16(in, max); utf16(o, s); return s; }
        String jutf() throws IOException { String s = in.readUTF(); o.writeUTF(s); return s; }
        void uuid() throws IOException { i64(); i64(); }

        byte[] rd_nbt() throws IOException { int n = in.readUnsignedShort(); if (n == 0) return null; byte[] b = new byte[n]; in.readFully(b); return b; }
        void wr_nbt(byte[] b) throws IOException { if (b == null) { o.writeShort(0); return; } o.writeShort(b.length); o.write(b); }
        void nbt() throws IOException { wr_nbt(rd_nbt()); }
    }

    void c2s(Pk p, int id) throws IOException {
        DataInputStream in = p.in;
        DataOutputStream o = p.o;
        if ((p.ao | p.bo) != 0 && old72(p, id)) return;
        switch (id) {
            case 0: break;
            case 1: in.readInt(); o.writeInt(srv); login_rest(p); break;
            case 2: p.s8(16); break;
            case 3: chat(p); break;
            case 7: p.i32(); p.i32(); p.i8(); break;
            case 9: respawn(p); break;
            case 10: p.u8(); break;
            case 11: p.f64(); p.f64(); p.f64(); p.u8(); break;
            case 12: p.f32(); p.f32(); p.u8(); break;
            case 13: p.f64(); p.f64(); p.f64(); p.f32(); p.f32(); p.u8(); break;
            case 14: p.u8(); p.i32(); p.u8(); p.i32(); p.u8(); p.f64(); p.f64(); break;
            case 15: {
                p.i32(); p.u8(); p.i32(); p.u8(); p.f64(); p.f64(); p.i8();
                if (!stack_plain(p)) p.drop();
                break;
            }
            case 16: p.i16(); break;
            case 18: p.i32(); p.i8(); break;
            case 19: p.i8(); break;
            case 26: vehicle(p); break;
            case 27: held(p); break;
            case 35: {
                if (p.a8 && p.b8) p.i32(); else if (p.a8) in.readInt(); else if (p.b8) o.writeInt(my_eid);
                p.t16(256); p.i8();
                break;
            }
            case 36: {
                if (p.a8 && p.b8) { p.i32(); p.i16(); break; }
                in.readInt(); in.readShort();
                p.drop();
                break;
            }
            case 101: p.i8(); break;
            case 102: click(p); break;
            case 106: p.i8(); p.i16(); p.u8(); if (p.b8) p.drop(); break;
            case 107: {
                in.readByte(); in.readInt(); in.readUTF();
                p.drop();
                break;
            }
            case 108: p.i8(); break;
            case 121: p.jutf(); p.jutf(); p.i32(); break;
            case 130: p.i32(); p.i16(); p.i32(); for (int i = 0; i < 4; i++) p.t16(15); p.i32(); p.i32(); break;
            case 132: p.i32(); p.i16(); p.i32(); p.i16(); break;
            case 133: p.u8(); break;
            case 137: p.i32(); p.jutf(); break;
            case 139: p.i32(); break;
            case 250: payload(p); break;
            case WRAP: wrapped(p); break;
            case 255: p.s16(255); break;
            default: throw new IOException("bridge: a BTA " + name(cli) + " player sent packet " + id + ", which has no " + name(srv) + " form");
        }
    }

    void s2c(Pk p, int id) throws IOException {
        DataInputStream in = p.in;
        DataOutputStream o = p.o;
        if ((p.ao | p.bo) != 0 && old72(p, id)) return;
        switch (id) {
            case 0: break;
            case 1: my_eid = p.i32(); login_rest(p); break;
            case 2: p.s8(32767); break;
            case 3: chat(p); break;
            case 4: p.i64(); break;
            case 5: p.i32(); p.i16(); item_split(p, true); break;
            case 6: p.i32(); p.i32(); p.i32(); break;
            case 8: p.i16(); break;
            case 9: respawn(p); break;
            case 10: p.u8(); break;
            case 11: p.f64(); eye_y(p); p.f64(); p.u8(); break;
            case 12: p.f32(); p.f32(); p.u8(); break;
            case 13: p.f64(); eye_y(p); p.f64(); p.f32(); p.f32(); p.u8(); break;
            case 16: p.i16(); break;
            case 17: p.i32(); p.i8(); p.i32(); p.i32(); p.i32(); break;
            case 18: p.i32(); p.i8(); break;
            case 20: add_player(p); break;
            case 21: {
                p.i32();
                int iid = in.readShort(), cnt = in.readByte(), dmg = in.readShort();
                byte[] tag = p.rd_nbt();
                Object[] it = item(iid, dmg, tag, !p.b8);
                o.writeShort((Integer) it[0]); o.writeByte(cnt); o.writeShort((Integer) it[1]); p.wr_nbt((byte[]) it[2]);
                p.i32(); p.i32(); p.i32(); p.i8(); p.i8(); p.i8();
                break;
            }
            case 22: p.i32(); p.i32(); break;
            case 23: add_entity(p); break;
            case 24: add_mob(p); break;
            case 25: p.i32(); p.s8(32767); p.i32(); p.i32(); p.i32(); p.i32(); p.i32(); p.i32(); break;
            case 26: vehicle(p); break;
            case 27: held(p); break;
            case 28: if (skip_ent(p, 6)) break; p.i16(); p.i16(); p.i16(); break;
            case 29: { int e = p.i32(); ent_type.remove(e); if (dropped_ents.remove(e)) p.drop(); break; }
            case 30: if (skip_ent(p, 0)) break; break;
            case 31: if (skip_ent(p, 3)) break; p.n(3); break;
            case 32: if (skip_ent(p, 2)) break; p.n(2); break;
            case 33: if (skip_ent(p, 5)) break; p.n(5); break;
            case 34: if (skip_ent(p, 14)) break; p.i32(); p.i32(); p.i32(); p.u8(); p.u8(); break;
            case 35: {
                int e = p.a8 ? in.readInt() : my_eid;
                if (p.b8) o.writeInt(e);
                p.t16(256); p.i8();

                if (!p.b8 && e != my_eid) p.drop();
                break;
            }
            case 36:
                if (p.a8 && p.b8) { p.i32(); p.i16(); break; }
                if (!p.a8 && !p.b8) { fling(p); break; }
                if (p.a8) { in.readInt(); in.readShort(); p.drop(); break; }
                p.reid(37); fling(p); break;
            case 37: if (!(p.a8 && p.b8)) p.reid(36); fling(p); break;
            case 38: if (skip_ent(p, 5)) break; p.i8(); p.f32(); break;
            case 39: {
                p.i32();
                if (p.u8() != 0) { p.i32(); p.i32(); p.i32(); } else p.i32();
                break;
            }
            case 40: { int e = p.i32(); boolean gone = dropped_ents.contains(e); cut_own = stood.contains(e); try { ent_data(p, ent_type.get(e)); } finally { cut_own = false; } if (gone) p.drop(); break; }
            case 41: p.i32(); gamemode(p); break;
            case 42: if (skip_ent_nbt(p)) break; p.wr_nbt(tag_fix(p.rd_nbt(), !p.b8)); break;
            case 50: p.i32(); p.i32(); p.u8(); break;
            case 51: region(p); break;
            case 52: {
                p.i32(); p.i32();
                int n = p.i16() & 0xffff;
                p.n(n * 4);
                int[] ids = new int[n];
                for (int i = 0; i < n; i++) ids[i] = in.readShort() & 0xffff;
                byte[] meta = new byte[n];
                in.readFully(meta);
                for (int i = 0; i < n; i++) {
                    int[] r = blk_meta(ids[i], meta[i] & 255, !p.b8);
                    o.writeShort(r[0]);
                    meta[i] = (byte) r[1];
                }
                o.write(meta);
                break;
            }
            case 53: {
                p.i32(); p.i16(); p.i32();
                int b = in.readShort() & 0xffff, m = in.readUnsignedByte();
                int[] r = blk_meta(b, m, !p.b8);
                o.writeShort(r[0]); o.writeByte(r[1]);
                break;
            }
            case 54: p.i32(); p.i16(); p.i32(); p.i8(); p.i8(); break;
            case 60: {
                p.f64(); p.f64(); p.f64(); p.f32();
                int n = p.i32();
                p.n(n * 3);
                p.u8();
                break;
            }
            case 61: {
                int ev = p.i32(); p.i32(); p.i32(); p.i32();
                int data = in.readInt();
                if (ev == 2001 && data > 0) data = blk(data & 0x3fff, !p.b8) | data & ~0x3fff;
                o.writeInt(data);
                break;
            }
            case 62: p.i16(); p.i8(); p.f32(); p.f32(); p.f32(); p.f32(); p.f32(); break;
            case 63: particle(p); break;
            case 70: message70(p); break;
            case 71: p.i32(); p.i8(); p.i32(); p.i32(); p.i32(); break;
            case 72: {
                String nm = p.s8(16); p.t16(256, 32);
                if (p.ao == 0) { long a = in.readLong(), b = in.readLong(); if (p.bo == 0) { o.writeLong(a); o.writeLong(b); } }
                else if (p.bo == 0) { long[] u = offline_uuid(nm); o.writeLong(u[0]); o.writeLong(u[1]); }
                p.i32(); p.i8(); p.u8(); p.u8();
                break;
            }
            case 73: {
                p.i32();
                int wid = in.readInt(), nx = in.readInt();

                if (p.bo != 0) { if (wid < 0 || wid > 8) wid = 0; if (nx > 8) nx = -1; }
                o.writeInt(wid); o.writeInt(nx);
                p.i64(); p.f32(); p.f32();
                break;
            }
            case 74: p.nbt(); break;
            case 75: in.readUTF(); in.readLong(); p.drop(); break;
            case 100: {
                p.i8(); p.i8();

                String t = p.in.readUTF();
                if (p.bo != 0 && info != null) t = info.titles.getOrDefault(t, t);
                p.o.writeUTF(t);
                p.i8();
                break;
            }
            case 101: p.i8(); break;
            case 103: set_slot(p); break;
            case 104: set_content(p); break;
            case 105: p.i8(); p.i16(); p.i16(); break;
            case 106: {
                int w = in.readByte(), act = in.readShort(), ok = in.readUnsignedByte();
                p.drop();

                if (!p.a8 && ok == 0) {
                    ByteArrayOutputStream b = new ByteArrayOutputStream();
                    DataOutputStream w2 = new DataOutputStream(b);
                    w2.writeByte(106); w2.writeByte(w); w2.writeShort(act); w2.writeByte(1);
                    inject_srv(b);
                }
                break;
            }
            case 108: p.i8(); break;
            case 120: p.jutf(); break;
            case 122: cmd_tree(p); break;
            case 131: map_data(p); break;
            case 132: p.i32(); p.i16(); p.i32(); p.i16(); break;
            case 136: p.s8(392); break;
            case 138: { int n = p.i32(); for (int i = 0; i < n; i++) { p.t16(256); p.t16(256); } break; }
            case 140: p.wr_nbt(tag_fix(p.rd_nbt(), !p.b8)); break;
            case 142: p.i8(); p.i32(); p.i16(); p.i32(); break;
            case 143: p.u8(); break;
            case 200: p.s8(Integer.MAX_VALUE); p.i8(); break;
            case 201: sync_ids(p); break;
            case 250: payload(p); break;
            case WRAP: wrapped(p); break;
            case 253: { int n = in.readInt(); skip(in, n); p.drop(); break; }
            case 255: p.s16(32767); break;
            default: throw new IOException("bridge: the BTA " + name(srv) + " server sent packet " + id + ", which has no " + name(cli) + " form");
        }
    }

    void cmd_tree(Pk p) throws IOException {
        int n = p.i32();
        if (n < 0 || n > 65536) throw new IOException("bridge: command tree with " + n + " nodes");
        for (int i = 0; i < n; i++) {
            int fl = p.i8(), kids = p.i32();
            if (kids < 0 || kids > n) throw new IOException("bridge: command node with " + kids + " children");
            for (int k = 0; k < kids; k++) p.i32();
            if ((fl & 8) != 0) p.i32();
            int t = fl & 3;
            if (t == 1) p.jutf();
            else if (t == 2) { p.jutf(); p.jutf(); int len = p.in.readUnsignedShort(); p.o.writeShort(len); p.n(len); p.i8(); }
        }
        if (!openhouse.Bta.has_cmd_tree(cli)) p.drop();
    }

    volatile String cli_name = "";
    volatile long[] cli_uuid;
    void login_rest(Pk p) throws IOException {
        DataInputStream in = p.in;
        DataOutputStream o = p.o;
        String nm = p.s8(16);
        if (p.c2s && !nm.isEmpty()) cli_name = nm;
        if (p.ao == 0) {
            long a = in.readLong(), b = in.readLong();
            if (p.c2s) cli_uuid = new long[] { a, b };
            if (p.bo == 0) { o.writeLong(a); o.writeLong(b); }
        } else if (p.bo == 0) {
            long[] u = p.c2s || cli_uuid == null ? offline_uuid(cli_name) : cli_uuid;
            o.writeLong(u[0]); o.writeLong(u[1]);
        }
        p.s8(392); p.i64();
        int dim = p.a8 ? in.readInt() : in.readByte();
        int wt = p.a8 ? in.readInt() : in.readByte();
        if (p.b8) { o.writeInt(dim); o.writeInt(world(p, wt)); }
        else { o.writeByte(dim); o.writeByte(world(p, wt)); }
        p.i8();
    }

    static long[] offline_uuid(String name) {
        java.util.UUID u = java.util.UUID.nameUUIDFromBytes(("OfflinePlayer:" + name).getBytes(StandardCharsets.UTF_8));
        return new long[] { u.getMostSignificantBits(), u.getLeastSignificantBits() };
    }

    void respawn(Pk p) throws IOException {
        int dim = p.a8 ? p.in.readInt() : p.in.readByte();
        int wt = p.a8 ? p.in.readInt() : p.in.readByte();
        if (p.b8) { p.o.writeInt(dim); p.o.writeInt(world(p, wt)); }
        else { p.o.writeByte(dim); p.o.writeByte(world(p, wt)); }
    }

    static final String[] W72 = java.util.Arrays.stream(W7_()).filter(k -> !k.endsWith("skyblock")).toArray(String[]::new);
    static String[] W7_() { String[] b = Tables.WORLD_7.clone(); java.util.Arrays.sort(b); return b; }
    int world(Pk p, int id) {
        if ((p.ao | p.bo) == 0 || p.ao == p.bo) return world(id, p.a8);
        String[] src = p.a8 ? W8 : p.ao != 0 ? W72 : W7, dst = p.b8 ? W8 : p.bo != 0 ? W72 : W7;
        if (id < 0 || id >= src.length) return id;
        String k = src[id];
        if (k.equals("drift.default")) k = "paradise.default";
        else if (k.equals("paradise.default") && p.b8) k = "drift.default";
        else if (k.equals("nether.beta_173") || k.equals("nether.skyblock") && p.bo != 0) k = "nether.default";
        else if (k.equals("overworld.beta_173")) k = "overworld.retro";
        for (int i = 0; i < dst.length; i++) if (dst[i].equals(k)) return i;
        for (int i = 0; i < dst.length; i++) if (dst[i].equals("overworld.default")) return i;
        return 0;
    }

    static final String[] W7 = sorted(Tables.WORLD_7), W8 = sorted(Tables.WORLD_8);
    static String[] sorted(String[] a) { String[] b = a.clone(); java.util.Arrays.sort(b); return b; }

    int world(int id, boolean from8) {
        if (same()) return id;
        String[] src = from8 ? W8 : W7, dst = from8 ? W7 : W8;
        String k = info != null ? info.worlds.get(id) : null;
        if (k == null) {
            if (id < 0 || id >= src.length) return id;
            k = src[id];
        }
        if (k.equals("drift.default")) k = "paradise.default";
        else if (k.equals("paradise.default")) k = "drift.default";
        else if (k.equals("nether.beta_173")) k = "nether.default";
        else if (k.equals("overworld.beta_173")) k = "overworld.retro";
        for (int i = 0; i < dst.length; i++) if (dst[i].equals(k)) return i;
        for (int i = 0; i < dst.length; i++) if (dst[i].equals("overworld.default")) return i;
        return 0;
    }

    void chat(Pk p) throws IOException {
        DataInputStream in = p.in;
        DataOutputStream o = p.o;
        int type;
        boolean enc;
        String msg;
        if (p.a8) {
            type = in.readByte();
            enc = in.readBoolean();
            if ((type & 0x80) != 0) in.readShort();
            type &= 127;
            msg = rd_utf8(in, 1024);
        } else {
            type = p.ao == 71 ? 0 : in.readByte();
            msg = p.a_old ? rd_utf8(in, 1024) : rd_utf16(in, 1024);
            enc = in.readBoolean();
        }
        if (BetaLayer.TRACE && p.c2s) log.accept("bridge chat type " + type + " enc " + enc + " len " + msg.length() + (enc ? "" : " " + (msg.length() > 24 ? msg.substring(0, 24) : msg)));
        if (p.b8) {
            o.writeByte(type);
            o.writeBoolean(enc);
            utf8(o, cut_utf8(msg, 1024));
        } else {
            if (p.a8 && !enc) msg = old_fmt(msg);
            if (p.bo != 71) o.writeByte(type);
            if (p.b_old) utf8(o, cut_utf8(msg, 1024)); else utf16(o, msg.length() > 1024 ? msg.substring(0, 1024) : msg);
            o.writeBoolean(enc);
        }
    }

    static String old_fmt(String s) {
        if (s == null || s.indexOf('\u00a7') < 0) return s;
        StringBuilder b = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '\u00a7' && i + 1 < s.length()) {
                char k = s.charAt(i + 1);
                if (k == '+' || k == 'p') { i++; continue; }
                if (k == '-') { b.append('\u00a7').append('r'); i++; continue; }
            }
            b.append(c);
        }
        return b.toString();
    }

    void message70(Pk p) throws IOException {
        DataInputStream in = p.in;
        if (!p.a8) {
            int state = in.readByte();
            p.drop();
            if (state == 0) plain_chat(p, "Your home bed was missing or obstructed");
            return;
        }
        int key = in.readShort();
        int type = in.readByte();
        if ((type & 0x80) != 0) in.readShort();
        int argc = Math.min(in.readUnsignedByte(), 4);
        int[] lens = new int[argc];
        for (int i = 0; i < argc; i++) lens[i] = in.readUnsignedByte();
        String[] args = new String[argc];
        for (int i = 0; i < argc; i++) { byte[] b = new byte[lens[i]]; in.readFully(b); args[i] = new String(b, StandardCharsets.UTF_8); }
        p.drop();
        HostInfo h = info;
        if (h == null || h.msg_text == null || key < 0 || key >= h.msg_text.length) return;
        String text = h.msg_text[key];
        try { text = String.format(text, (Object[]) args); } catch (Exception ignored) { }
        plain_chat(p, text);
    }

    void plain_chat(Pk p, String text) throws IOException {
        DataOutputStream o = p.o;
        p.begin(3);
        if (p.b8) { o.writeByte(0); o.writeBoolean(false); utf8(o, cut_utf8(text, 1024)); }
        else {
            text = old_fmt(text);
            if (p.bo != 71) o.writeByte(0);
            if (p.b_old) utf8(o, cut_utf8(text, 1024)); else utf16(o, text.length() > 1024 ? text.substring(0, 1024) : text);
            o.writeBoolean(false);
        }
    }

    void gamemode(Pk p) throws IOException {
        int gm;
        if (p.a8) {
            String k = rd_utf16(p.in, 256);
            gm = 0;
            for (int i = 0; i < GAMEMODES.length; i++) if (GAMEMODES[i].equals(k)) gm = i;
        } else gm = p.in.readByte();
        if (p.b8) utf16(p.o, GAMEMODES[gm >= 0 && gm < GAMEMODES.length ? gm : 0]);
        else p.o.writeByte(gm);
    }
    static final String[] GAMEMODES = { "minecraft:gamemode/survival", "minecraft:gamemode/creative", "minecraft:gamemode/hardcore",
            "minecraft:gamemode/adventure", "minecraft:gamemode/spectator" };

    void add_player(Pk p) throws IOException {
        DataInputStream in = p.in;
        DataOutputStream o = p.o;
        p.i32();
        String nm = p.s8(16);
        if (p.ao == 0) { long a = in.readLong(), b = in.readLong(); if (p.bo == 0) { o.writeLong(a); o.writeLong(b); } }
        else if (p.bo == 0) { long[] u = offline_uuid(nm); o.writeLong(u[0]); o.writeLong(u[1]); }
        p.i32(); p.i32(); p.i32(); p.i8(); p.i8();
        int cur = in.readShort();
        o.writeShort(cur > 0 ? (Integer) item(cur, 0, null, !p.b8)[0] : cur);
        p.t16(256, 32); p.i8();
        if (p.ao != 0) {

            if (p.bo == 0) { if (p.b8) { o.writeShort(0); utf16(o, GAMEMODES[0]); } else o.writeByte(0); o.writeByte(0); }
            return;
        }
        if (p.a8 && p.b8) p.i16();
        else if (p.a8) in.readShort();
        else if (p.b8) o.writeShort(0);
        if (p.bo != 0) {
            if (p.a8) rd_utf16(in, 256); else in.readByte();
            if (in.readUnsignedByte() == 1) p.rd_nbt();
            return;
        }
        gamemode(p);
        if (p.u8() == 1) p.nbt();
    }

    static final Map<Integer, String> VEH = new HashMap<>();
    static {
        String[] v = { "1", "arrow", "2", "cannonball", "3", "egg", "4", "fireball", "5", "pebble", "6", "snowball",
                "10", "boat", "11", "minecart", "20", "falling_block", "21", "primed_tnt", "30", "bobber" };
        for (int i = 0; i < v.length; i += 2) VEH.put(Integer.parseInt(v[i]), "minecraft:" + v[i + 1]);
    }

    void add_entity(Pk p) throws IOException {
        if ((p.ao | p.bo) != 0) { add_entity_old(p); return; }
        DataInputStream in = p.in;
        DataOutputStream o = p.o;
        int eid = p.i32();
        int type = in.readShort();
        String name = VEH.get(type);
        if (name != null) ent_type.put(eid, name);
        boolean drop = !p.b8 && !same() && name == null;
        o.writeShort(type);
        p.i32(); p.i32(); p.i32(); p.f32(); p.f32();
        ent_data(p, name);

        int opt = p.u8();
        if ((opt & 4) != 0) { p.i16(); p.i16(); p.i16(); }
        if ((opt & 1) != 0) p.i32();
        if ((opt & 2) != 0) p.i32();
        if ((opt & 8) != 0) {
            byte[] tag = p.rd_nbt();
            if (tag != null && "minecraft:falling_block".equals(name) && !p.b8) {
                Map<String, Object> m = Nbt.unzip(tag);
                if (m != null && m.get("Tile") instanceof Short) {
                    int[] r = blk_meta(((Short) m.get("Tile")) & 0xffff, Nbt.num(m.get("TileData"), 0), true);
                    m.put("Tile", (short) r[0]);
                    m.put("TileData", (short) r[1]);
                    m.remove("TileEntity");
                    tag = Nbt.zip(m);
                }
            }
            p.wr_nbt(tag);
        }
        if (drop && !same()) { dropped_ents.add(eid); p.drop(); }
    }

    void add_mob(Pk p) throws IOException {
        DataInputStream in = p.in;
        int eid = p.i32();
        int type = in.readShort();
        String name = ent_names.get(type);
        boolean drop = false;
        String as = name;
        boolean stand = false;
        if (!p.b8 && !same() && name != null && !ENTS_7.contains(name) && !cli_ents.contains(name)) {
            String s = mob_stand_in(name);
            Integer n = s == null || !ENTS_7.contains(s) ? null : id_of(s);
            if (n != null) { type = n; as = s; stand = true; } else drop = true;
        }

        if (p.bo != 0 && p.ao == 0) {
            Integer n = name == null ? null : LEGACY_NUM.get(name);
            if (n == null && name != null) n = cli_ent_num.get(name);
            if (n == null && name != null) { String s = mob_stand_in(name); n = s == null ? null : LEGACY_NUM.get(s); if (n != null) { as = s; stand = true; } }
            if (n != null) { type = n; drop = false; } else drop = true;
        }
        if (as != null) ent_type.put(eid, as);
        if (stand) stood.add(eid);
        p.o.writeShort(type);
        p.i32(); p.i32(); p.i32(); p.i8(); p.i8();
        cut_own = stand;
        try { ent_data(p, as); } finally { cut_own = false; }
        p.t16(256, 32); p.i8();
        if (drop && (!same() || p.bo != 0)) { dropped_ents.add(eid); p.drop(); }
    }

    final java.util.Set<Integer> stood = java.util.concurrent.ConcurrentHashMap.newKeySet();
    int trace_moves;
    boolean cut_own;
    String mob_stand_in(String name) {
        String k = info == null ? null : info.ekind.get(name);
        if (k == null) return null;
        float[] sz = info.esize.getOrDefault(name, new float[] { 0.6f, 1.8f });
        float w = sz[0], h = sz[1];
        switch (k) {
            case "water": return "minecraft:squid";
            case "flying": return w >= 2 ? "minecraft:ghast" : "minecraft:chicken";
            case "monster":
                if (w > h || h < 1.0f) return "minecraft:spider";
                return h < 1.75f ? "minecraft:creeper" : "minecraft:zombie";
            default:
                if (h < 0.9f && w < 0.9f) return "minecraft:chicken";
                return w >= 1.1f || h >= 1.4f ? "minecraft:cow" : "minecraft:pig";
        }
    }

    Integer id_of(String name) {
        for (Map.Entry<Integer, String> e : ent_names.entrySet()) if (e.getValue().equals(name)) return e.getKey();
        return null;
    }

    boolean skip_ent(Pk p, int rest) throws IOException {
        int e = p.i32();
        if (!dropped_ents.contains(e)) return false;
        skip(p.in, rest);
        p.drop();
        return true;
    }
    boolean skip_ent_nbt(Pk p) throws IOException {
        int e = p.i32();
        if (!dropped_ents.contains(e)) return false;
        p.rd_nbt();
        p.drop();
        return true;
    }

    static final String[][] DATA_CLASH = { { "minecraft:wolf", "19" } };
    static boolean clash(String ent, int slot) {
        if (ent == null) return false;
        for (String[] c : DATA_CLASH) if (c[0].equals(ent) && Integer.parseInt(c[1]) == slot) return true;
        return false;
    }

    void ent_data(Pk p, String ent) throws IOException {
        if ((p.ao | p.bo) != 0) { ent_data_old(p, ent); return; }
        DataInputStream in = p.in;
        DataOutputStream o = p.o;
        while (true) {
            int id = in.readUnsignedByte();
            int at = p.buf.size();
            o.writeByte(id);
            if (id == 255) return;
            int type = p.u8();
            int flags = p.i8();
            if ((flags & 1) == 0) ent_value(p, type);
            if (!same() && (clash(ent, id) || cut_own && id >= 16)) {

                byte[] all = p.buf.toByteArray();
                p.buf.reset();
                p.buf.write(all, 0, at);
            }
        }
    }

    void ent_value(Pk p, int type) throws IOException {
        DataInputStream in = p.in;
        DataOutputStream o = p.o;
        switch (type) {
            case 0: p.i8(); break;
            case 1: p.i16(); break;
            case 2: p.i32(); break;
            case 3: p.f32(); break;
            case 4: p.s8(1024); break;
            case 5: {
                int iid = in.readShort(), cnt = in.readByte(), dmg = in.readShort();
                byte[] tag = p.rd_nbt();
                Object[] it = item(iid, dmg, tag, !p.b8);
                o.writeShort((Integer) it[0]); o.writeByte(cnt); o.writeShort((Integer) it[1]); p.wr_nbt((byte[]) it[2]);
                break;
            }
            case 6: p.i32(); p.i32(); p.i32(); break;
            case 7: p.uuid(); break;
            default: throw new IOException("bridge: entity data type " + type);
        }
    }

    void fling(Pk p) throws IOException { p.i32(); p.f32(); p.f32(); p.f32(); p.f32(); p.u8(); }

    void vehicle(Pk p) throws IOException {
        DataInputStream in = p.in;
        DataOutputStream o = p.o;
        p.i32();
        double xd, yd = 0, zd;
        float rot, fall = 0;
        if (p.a8) { xd = in.readDouble(); yd = in.readDouble(); zd = in.readDouble(); rot = in.readFloat(); fall = in.readFloat(); }
        else { xd = in.readFloat(); zd = in.readFloat(); rot = in.readFloat(); }
        if (p.b8) { o.writeDouble(xd); o.writeDouble(yd); o.writeDouble(zd); o.writeFloat(rot); o.writeFloat(fall); }
        else { o.writeFloat((float) xd); o.writeFloat((float) zd); o.writeFloat(rot); }
    }

    void held(Pk p) throws IOException { p.i32(); if (p.u8() == 1) p.wr_nbt(tag_fix(p.rd_nbt(), !p.b8)); }

    byte[] tag_fix(byte[] gz, boolean to7) {
        if (same()) return gz;
        if (gz == null) return null;
        Map<String, Object> m = Nbt.unzip(gz);
        if (m == null) return gz;
        boolean[] changed = { false };
        walk(m, to7, changed, 0);
        return changed[0] ? Nbt.zip(m) : gz;
    }

    @SuppressWarnings("unchecked")
    void walk(Object o, boolean to7, boolean[] changed, int depth) {
        if (depth > 32) return;
        if (o instanceof Map) {
            Map<String, Object> m = (Map<String, Object>) o;
            Object id = m.get("id");
            if (id instanceof Short && (m.containsKey("Count") || m.containsKey("Damage"))) {
                int iid = (Short) id, dmg = Nbt.num(m.get("Damage"), 0);
                Object[] it = item(iid, dmg, null, to7);
                if ((Integer) it[0] != iid || (Integer) it[1] != dmg) {
                    m.put("id", (short) (int) (Integer) it[0]);
                    m.put("Damage", (short) (int) (Integer) it[1]);
                    changed[0] = true;
                }
            }
            if (m.get("Block") instanceof Integer) {
                int b = (Integer) m.get("Block"), to = blk(b, to7);
                if (to != b) { m.put("Block", to); changed[0] = true; }
            }
            if (to7 && m.get("EntityId") instanceof String) {
                String e = (String) m.get("EntityId");
                if (!e.equals("none") && !ENTS_7.contains(e) && !ENTS_7.contains("minecraft:" + e.toLowerCase(java.util.Locale.ROOT))) {
                    m.put("EntityId", "none");
                    changed[0] = true;
                }
            }
            for (Object v : m.values()) walk(v, to7, changed, depth + 1);
        } else if (o instanceof List) {
            for (Object v : (List<Object>) o) walk(v, to7, changed, depth + 1);
        }
    }

    void particle(Pk p) throws IOException {
        DataInputStream in = p.in;
        DataOutputStream o = p.o;
        String key = p.jutf();
        p.f64(); p.f64(); p.f64(); p.f64(); p.f64(); p.f64();
        int data = p.a8 ? in.readInt() : 0;
        if (p.b8) o.writeInt(data);
        p.f64();
        if (p.u8() != 0) { p.i8(); p.f32(); p.f32(); p.f32(); p.f32(); p.f32(); p.f32(); }
        if (!p.b8 && !PARTICLES_7.contains(key)) p.drop();
        else if (key.equals("block") || key.equals("item")) p.drop();
    }

    void map_data(Pk p) throws IOException {
        p.i16(); p.i16(); p.i8();
        int n = p.i8();
        for (int i = 0; i < n; i++) { p.i8(); p.i8(); p.i32(); p.i32(); p.i32(); p.n(9); }
        int len = p.u8();
        p.n(len);
    }

    void sync_ids(Pk p) throws IOException {
        DataInputStream in = p.in;
        DataOutputStream o = p.o;
        if ((p.ao | p.bo) != 0) {
            int dest = p.ao != 0 ? 0 : in.readUnsignedByte();
            int n = in.readInt();
            Map<Integer, String> m = new java.util.LinkedHashMap<>();
            for (int i = 0; i < n; i++) { int id = in.readUnsignedShort(); m.put(id, rd_utf8(in, p.ao != 0 ? 64 : 128)); }
            if (dest == 1) ent_names.putAll(m);
            if (p.bo != 0) {

                if (dest != 0) { p.drop(); return; }
                o.writeInt(m.size());
                for (Map.Entry<Integer, String> e : m.entrySet()) { o.writeShort(e.getKey()); utf8(o, cut_utf8(e.getValue(), 64)); }
                return;
            }
            o.writeByte(dest);
            o.writeInt(m.size());
            for (Map.Entry<Integer, String> e : m.entrySet()) { o.writeShort(e.getKey()); utf8(o, e.getValue()); }
            return;
        }
        int dest = in.readUnsignedByte();
        int n = in.readInt();
        Map<Integer, String> m = new java.util.LinkedHashMap<>();
        for (int i = 0; i < n; i++) { int id = in.readUnsignedShort(); m.put(id, rd_utf8(in, 128)); }
        if (dest == 1) ent_names.putAll(m);

        if (dest == 1 && !p.b8) m.values().removeIf(v -> !ENTS_7_NS.contains(v) && (!cli_pack || v.startsWith("minecraft:")));
        o.writeByte(dest);
        o.writeInt(m.size());
        for (Map.Entry<Integer, String> e : m.entrySet()) { o.writeShort(e.getKey()); utf8(o, e.getValue()); }
    }

    public static final int WRAP = 247;

    public static final String BRIDGED = "OH|bridged";

    volatile boolean srv_oh;
    static ByteArrayOutputStream bridged_note() throws IOException {
        ByteArrayOutputStream b = new ByteArrayOutputStream();
        DataOutputStream w = new DataOutputStream(b);
        w.writeByte(250); utf8(w, BRIDGED); w.writeInt(0);
        return b;
    }

    void wrapped(Pk p) throws IOException {
        p.u8();
        int len = p.i32();
        if (len < 0 || len > 1 << 24) throw new IOException("bridge: mod packet of " + len + " bytes");
        p.n(len);
    }

    void payload(Pk p) throws IOException {
        DataInputStream in = p.in;
        String ch = p.s8(128);
        int len = p.i32();
        boolean fits = len >= 0 && len < 32768 && !(!p.c2s && ch.length() > 20 && short_ch());
        counted_ch(p.c2s, ch, len, !fits && !HAVE.equals(ch) && !SLOTS.equals(ch));
        if (p.c2s && HAVE.equals(ch) && len > 0 && len < 1 << 20) {
            byte[] b = new byte[len];
            in.readFully(b);
            have(b);
            p.drop();
            return;
        }
        if (p.c2s && SLOTS.equals(ch) && len > 0 && len < 1 << 20) {
            byte[] b = new byte[len];
            in.readFully(b);
            slots(b);
            p.drop();
            return;
        }
        if (!p.c2s && ch.length() > 20 && short_ch()) {
            if (len > 0 && len < 1 << 24) in.readFully(new byte[len]);
            p.drop();
            return;
        }
        if (len > 0 && len < 32768) { p.n(len); return; }

        if (len > 0 && len < 1 << 24) in.readFully(new byte[len]);
        if (len != 0 && BIG_SAID.add(ch)) log.accept("bridge: dropped a " + len + " byte " + ch + " payload (too long for the other end)");
        p.drop();
    }
    static final java.util.Set<String> BIG_SAID = java.util.concurrent.ConcurrentHashMap.newKeySet();

    public static final String HAVE = "OH|have";
    final java.util.BitSet cli_has = new java.util.BitSet();
    final Map<Integer, String> cli_key = new java.util.concurrent.ConcurrentHashMap<>();
    final Map<String, Integer> cli_id = new java.util.concurrent.ConcurrentHashMap<>();

    final java.util.Set<String> cli_ents = java.util.concurrent.ConcurrentHashMap.newKeySet();

    final Map<String, Integer> cli_ent_num = new java.util.concurrent.ConcurrentHashMap<>();

    int by_key(int id) {
        if (cli_id.isEmpty() || info == null || info.by_key.isEmpty()) return -1;
        if (receiver() == cli) { String k = info.keys.get(id); Integer c = k == null ? null : cli_id.get(k); return c == null ? -1 : c; }
        String k = cli_key.get(id);
        Integer h = k == null ? null : info.by_key.get(k);
        return h == null ? -1 : h;
    }

    void have(byte[] b) {
        try (DataInputStream d = new DataInputStream(new java.io.ByteArrayInputStream(b))) {
            int n = d.readInt();
            int[] ids = new int[Math.min(n, 65536)];
            for (int i = 0; i < ids.length; i++) cli_has.set(ids[i] = d.readUnsignedShort());

            if (d.available() >= 4) {
                byte[] z = new byte[d.readInt()];
                d.readFully(z);
                try (DataInputStream k = new DataInputStream(new java.util.zip.GZIPInputStream(new java.io.ByteArrayInputStream(z)))) {
                    for (int i = 0; i < ids.length; i++) { String key = k.readUTF(); if (!key.isEmpty()) { cli_key.put(ids[i], key); cli_id.putIfAbsent(key, ids[i]); } }
                } catch (IOException ignored) { }
            }

            if (d.available() >= 4) {
                byte[] z = new byte[d.readInt()];
                d.readFully(z);
                try (DataInputStream k = new DataInputStream(new java.util.zip.GZIPInputStream(new java.io.ByteArrayInputStream(z)))) {
                    for (int i = k.readInt(); i > 0; i--) {
                        String e = k.readUTF();
                        int t = e.indexOf('\t');
                        if (t > 0) { try { cli_ent_num.put(e.substring(0, t), Integer.parseInt(e.substring(t + 1))); } catch (NumberFormatException ignored) { } e = e.substring(0, t); }
                        cli_ents.add(e);
                    }
                } catch (IOException ignored) { }
            }
        } catch (IOException ignored) { }

        java.util.Arrays.fill(bmap7, 0);
        java.util.Arrays.fill(bmap8, 0);
        int same = 0;
        for (Map.Entry<String, Integer> e : cli_id.entrySet()) if (info != null && info.by_key.containsKey(e.getKey())) same++;
        log.accept("bridge: the player has " + cli_has.cardinality() + " block / item ids of their own, " + cli_key.size() + " with keys (" + same + " the host's)");
    }

    public static final String SLOTS = "OH|bslots";
    final java.util.BitSet cli_slots = new java.util.BitSet();
    void slots(byte[] b) {
        try (DataInputStream d = new DataInputStream(new java.io.ByteArrayInputStream(b))) {
            int n = Math.min(d.readInt(), 65536);
            for (int i = 0; i < n; i++) cli_slots.set(d.readUnsignedShort());
        } catch (IOException ignored) { }
        java.util.Arrays.fill(bmap7, 0);
        java.util.Arrays.fill(bmap8, 0);
        log.accept("bridge: Beta player, " + cli_slots.cardinality() + " host blocks go down as they are (slot blocks)");
    }

    static final double EYES = 1.62F;
    void eye_y(Pk p) throws IOException {
        double y = p.in.readDouble();
        p.o.writeDouble(p.a8 == p.b8 ? y : p.a8 ? y + EYES : y - EYES);
    }

    public volatile boolean cli_pack;

    boolean cli(int id) { return cli_has.get(id) || cli_pack && !short_ch() && host_has(id); }

    boolean host_has(int id) { return info != null && (info.bkind.containsKey(id) || info.ikind.containsKey(id)); }

    boolean to_player(boolean to7) { return to7 == is8(srv); }

    void set_slot(Pk p) throws IOException {
        DataInputStream in = p.in;
        DataOutputStream o = p.o;
        int w = p.i8();
        if (p.a8 && p.b8) p.i32();
        else {
            if (p.a8) state_id.put(w, in.readInt());
            if (p.b8) o.writeInt(next_state(w));
        }
        int slot = p.i16();
        int before = p.buf.size();
        stack_nbt(p);
        if (!p.a8 && w == -1 && slot == -1) carried = java.util.Arrays.copyOfRange(p.buf.toByteArray(), before, p.buf.size());
    }

    void set_content(Pk p) throws IOException {
        DataInputStream in = p.in;
        DataOutputStream o = p.o;
        int w = p.i8();
        byte[] carried_now = null;
        if (p.a8 && p.b8) { p.i32(); stack_nbt(p); }
        else if (p.a8) {
            state_id.put(w, in.readInt());

            int before = p.buf.size();
            stack_nbt(p);
            byte[] all = p.buf.toByteArray();
            carried_now = java.util.Arrays.copyOfRange(all, before, all.length);
            p.buf.reset();
            p.buf.write(all, 0, before);
        }
        if (p.b8 && !p.a8) {
            o.writeInt(next_state(w));
            byte[] c = carried;
            if (c != null) o.write(c); else o.writeShort(-1);
        }
        int n = p.i16();
        for (int i = 0; i < n; i++) stack71(p);
        if (carried_now != null && !p.b8) {
            p.begin(103);
            o.writeByte(-1); o.writeShort(-1); o.write(carried_now);
        }
    }

    int next_state(int w) {
        synchronized (made_state) {
            int s = made_state.containsKey(w) ? made_state.get(w) + 1 : 1;
            made_state.put(w, s);
            return s;
        }
    }

    void click(Pk p) throws IOException {
        DataInputStream in = p.in;
        DataOutputStream o = p.o;
        int w = p.i8();
        int act = p.i8();
        int argc = in.readByte();
        int[] args = new int[Math.max(0, argc)];
        for (int i = 0; i < args.length; i++) args[i] = p.a8 ? in.readInt() : in.read();

        if (!p.a8 && p.b8 && (act == 13 || act == 14) && args.length >= 2) {
            in.mark(16);
            in.readShort();
            int iid = in.readShort();
            int dmg = 0;
            if (iid >= 0) { in.readByte(); dmg = in.readShort(); }
            in.reset();
            if (iid >= 0) {
                Object[] it = item(iid, dmg, null, false);
                if (it != null) args = new int[] { args[0], args[1], (Integer) it[0], (Integer) it[1] };
            }
        }
        o.writeByte(args.length);
        for (int a : args) { if (p.b8) o.writeInt(a); else o.write(a); }
        if (p.a8 && p.b8) {

            p.i32();
            int ch = p.i16();
            for (int i = 0; i < ch; i++) { p.i16(); stack_nbt(p); }
            stack_nbt(p);
            return;
        }
        if (!p.a8 && !p.b8) {
            p.i16();
            int iid = p.i16();
            if (iid >= 0) { p.i8(); p.i16(); }
            return;
        }
        if (p.a8) {

            in.readInt();
            int changed = in.readShort();
            boolean bad = false;
            Pk q = new Pk(in, true, false, true);
            for (int i = 0; i < changed; i++) { in.readShort(); if (!stack_nbt(q)) bad = true; }
            int iid = in.readShort();
            int cnt = 0, dmg = 0;
            byte[] tag = null;
            if (iid >= 0) { cnt = in.readByte(); dmg = in.readShort(); tag = q.rd_nbt(); }
            o.writeShort(action_cnt++);
            if (iid >= 0 && unknown_up(iid)) bad = true;
            Object[] it = iid >= 0 ? item(iid, dmg, tag, true) : null;
            if (it == null) o.writeShort(-1);
            else { o.writeShort((Integer) it[0]); o.writeByte(cnt); o.writeShort((Integer) it[1]); }
            if (bad) p.drop();
        } else {

            int ack = in.readShort();
            int iid = in.readShort();
            if (iid >= 0) { in.readByte(); in.readShort(); }
            Integer st = state_id.get(w);
            o.writeInt(st == null ? 0 : st);
            o.writeShort(0);
            o.writeShort(-1);
            ByteArrayOutputStream b = new ByteArrayOutputStream();
            DataOutputStream w2 = new DataOutputStream(b);
            w2.writeByte(106); w2.writeByte(w); w2.writeShort(ack); w2.writeByte(1);
            inject_cli(b);
        }
    }

    static final int[] B87 = new int[16384], B87_KEEP = new int[16384];
    static final Map<Integer, Integer> I87 = new HashMap<>();
    static final java.util.BitSet HAS_B7 = bits(Tables.BLOCKS_7), HAS_I7 = bits(Tables.ITEMS_7), HAS_B8 = bits(Tables.BLOCKS_8), HAS_I8 = bits(Tables.ITEMS_8);
    static {
        java.util.Arrays.fill(B87, -1);
        for (int[] r : Tables.BLOCK_8_TO_7) { B87[r[0]] = r[1]; B87_KEEP[r[0]] = r[2]; }
        for (int[] r : Tables.ITEM_8_TO_7) I87.put(r[0], r[1]);
    }
    static java.util.BitSet bits(int[] ids) { java.util.BitSet b = new java.util.BitSet(); for (int i : ids) b.set(i); return b; }

    final int[] bmap7 = new int[16384], bmap8 = new int[16384];

    int bmap(int id, boolean to7) {
        int[] m = to7 ? bmap7 : bmap8;
        int v = m[id];
        if (v != 0) return v;
        boolean has = (to7 ? HAS_B7 : HAS_B8).get(id) || id == 0 || to_player(to7) && (cli(id) || cli_slots.get(id)) || !to_player(to7) && host_has(id);
        int to = id, keep = 1;
        if (!has) {
            if (to7 && B87[id] >= 0) { to = B87[id]; keep = B87_KEEP[id]; }
            else { int[] r = stand_in(id); to = r[0]; keep = r[1]; }

            if (beta != null && to_player(to7) && is_mod(id)) { to = beta.mod_code(id, to); keep = 1; }
        }
        v = to << 1 | keep;
        m[id] = v;
        if (!has) dbg("block " + id + " -> " + to + (keep != 0 ? " (keeps its data)" : ""));
        return v;
    }

    int[] stand_in(int id) {
        HostInfo h = info;
        String kind = h == null ? null : h.bkind.get(id);
        if (kind == null) return new int[] { 1, 0 };
        if (kind.equals("furnace") && h.blight.getOrDefault(id, 0) > 0) return new int[] { 661, 1 };
        if (kind.equals("cube") || kind.equals("other")) {
            if (h.blight.getOrDefault(id, 0) > 0) kind = "lit";
            else if (kind.equals("other")) {
                float ht = h.bheight.getOrDefault(id, 1f);
                if (ht < 0.3f) return new int[] { kind_to("layer")[0], 0 };
                if (ht < 0.7f) return new int[] { kind_to("slab")[0], 0 };
            }
        }
        int[] k = kind_to(kind);
        if (k != null) return k;
        int rgb = h.brgb.getOrDefault(id, 0x808080);
        int[] best = Tables.PALETTE[0];
        long bd = Long.MAX_VALUE;
        for (int[] c : Tables.PALETTE) {
            long dr = (rgb >> 16 & 255) - (c[2] >> 16 & 255), dg = (rgb >> 8 & 255) - (c[2] >> 8 & 255), db = (rgb & 255) - (c[2] & 255);
            long d = 3 * dr * dr + 4 * dg * dg + 2 * db * db;
            if (d < bd) { bd = d; best = c; }
        }

        return new int[] { best[0] | best[1] << 20, 0 };
    }
    static int[] kind_to(String kind) {
        for (int i = 0; i < Tables.KINDS.length; i++) if (Tables.KINDS[i].equals(kind)) return Tables.KIND_TO[i];
        return null;
    }

    int[] blk_meta(int id, int meta, boolean to7) {

        if (!to7 && beta != null && BetaLayer.is_code(id & 0xffff)) return new int[] { beta.host_of(id & 0xffff), meta };
        int k = by_key(id & 0xffff);
        if (k > 0) return new int[] { k, meta };
        int[] r = blk_meta0(id, meta, to7);
        int f = fit(r[0]);
        return f == r[0] ? r : new int[] { f & 0xfffff, f >>> 20 };
    }

    int[] blk_meta0(int id, int meta, boolean to7) {
        id &= 0xffff;
        if (same()) { int f = fit(id); return f == id ? new int[] { id, meta } : new int[] { f & 0xfffff, f >>> 20 }; }
        if (id >= 16384) return new int[] { 1, 0 };
        int v = bmap(id, to7);
        int to = v >>> 1;
        if ((to >>> 20) != 0) return new int[] { to & 0xfffff, to >>> 20 };
        return new int[] { to, (v & 1) != 0 ? meta : 0 };
    }
    int blk(int id, boolean to7) { return blk_meta(id, 0, to7)[0]; }

    static final int BUCKET7 = 16453, BUCKET7_WATER = 16454, BUCKET7_LAVA = 16455, BUCKET7_MILK = 16463, BUCKET7_CREAM = 16516;
    static final int BUCKET8_IRON = 16562, BUCKET8_STEEL = 16563;

    Object[] item(int id, int meta, byte[] tag, boolean to7) {
        int k = by_key(id);
        if (k > 0) return new Object[] { k, meta, tag };
        Object[] r = item0(id, meta, tag, to7);
        int f = fit((Integer) r[0]);
        return f == (Integer) r[0] ? r : new Object[] { f & 0xfffff, f >>> 20, r[2] };
    }

    boolean is_mod_item(int id) {
        HostInfo h = info;
        if (h == null || id < 16384) return false;
        String k = h.keys.get(id);
        if (k == null || k.startsWith("minecraft:")) return false;

        String kind = h.ikind.get(id);
        return "item".equals(kind) || "food".equals(kind);
    }

    Object[] item0(int id, int meta, byte[] tag, boolean to7) {
        if (to7 && beta != null && to_player(true) && is_mod_item(id) && beta.has_item_art(id)) return new Object[] { beta.mod_code(id, item_stand_in(id)), meta, tag };
        if (same()) { int f = fit(id); return f == id ? new Object[] { id, meta, tag } : new Object[] { f & 0xfffff, f >>> 20, tag }; }
        if (id < 16384) {
            int[] r = blk_meta(id, meta, to7);
            return new Object[] { r[0], r[1], r[0] != id ? named(tag, id) : tag };
        }
        if (to7) {
            if (id == BUCKET8_IRON || id == BUCKET8_STEEL) {
                Map<String, Object> m = tag == null ? null : Nbt.unzip(tag);
                Object st = m == null ? null : m.get("State");
                String s = st instanceof String ? (String) st : "";
                int b = s.endsWith(":water") ? BUCKET7_WATER : s.endsWith(":lava") ? BUCKET7_LAVA : s.endsWith(":milk") ? BUCKET7_MILK
                        : s.endsWith(":icecream") ? BUCKET7_CREAM : BUCKET7;
                return new Object[] { b, 0, Nbt.EMPTY };
            }
            Integer m = I87.get(id);
            if (m != null) return new Object[] { m, 0, m != id ? named(tag, id) : tag };
            if (HAS_I7.get(id) || to_player(true) && cli(id) || !to_player(true) && host_has(id)) return new Object[] { id, meta, tag };
            return new Object[] { item_stand_in(id), 0, named(tag, id) };
        }

        String st = id == BUCKET7_WATER ? "minecraft:water" : id == BUCKET7_LAVA ? "minecraft:lava" : id == BUCKET7_MILK ? "minecraft:milk"
                : id == BUCKET7_CREAM ? "minecraft:icecream" : id == BUCKET7 ? "" : null;
        if (st != null) {
            Map<String, Object> m = tag == null ? null : Nbt.unzip(tag);
            if (m == null) m = new java.util.LinkedHashMap<>();
            if (!st.isEmpty()) m.put("State", st);
            return new Object[] { BUCKET8_IRON, 0, Nbt.zip(m) };
        }
        if (HAS_I8.get(id) || to_player(false) && cli(id) || !to_player(false) && host_has(id)) return new Object[] { id, meta, tag };
        return new Object[] { item_stand_in(id), 0, named(tag, id) };
    }

    byte[] named(byte[] tag, int id) {
        HostInfo h = info;
        String n = h == null ? null : h.names.get(id);
        if (n == null || n.isEmpty()) return tag;
        Map<String, Object> m = tag == null ? null : Nbt.unzip(tag);
        if (m == null) m = new java.util.LinkedHashMap<>();
        if (Boolean.TRUE.equals(m.get("overrideName")) || Byte.valueOf((byte) 1).equals(m.get("overrideName"))) return tag;
        m.put("overrideName", (byte) 1);
        m.put("name", n);
        return Nbt.zip(m);
    }

    int item_stand_in(int id) {
        HostInfo h = info;
        String k = h == null ? null : h.ikind.get(id);
        if (k == null) k = "item";
        for (int i = 0; i < Tables.ITEM_KINDS.length; i++) if (Tables.ITEM_KINDS[i].equals(k)) return Tables.ITEM_KIND_TO[i];
        return Tables.ITEM_KIND_TO[Tables.ITEM_KIND_TO.length - 1];
    }

    boolean stack_nbt(Pk p) throws IOException {
        DataInputStream in = p.in;
        DataOutputStream o = p.o;
        int id = in.readShort();
        if (id < 0) { o.writeShort(-1); return true; }
        int cnt = in.readByte(), dmg = in.readShort();
        byte[] tag = p.rd_nbt();
        Object[] it = item(id, dmg, tag, !p.b8);
        o.writeShort((Integer) it[0]); o.writeByte(cnt); o.writeShort((Integer) it[1]); p.wr_nbt((byte[]) it[2]);
        return !(p.c2s && unknown_up(id));
    }
    boolean stack_plain(Pk p) throws IOException {
        DataInputStream in = p.in;
        DataOutputStream o = p.o;
        int id = in.readShort();
        if (id < 0) { o.writeShort(-1); return true; }
        int cnt = in.readByte(), dmg = in.readShort();
        Object[] it = item(id, dmg, null, !p.b8);
        o.writeShort((Integer) it[0]); o.writeByte(cnt); o.writeShort((Integer) it[1]);
        return !(p.c2s && unknown_up(id));
    }

    void item_split(Pk p, boolean nbt) throws IOException {
        DataInputStream in = p.in;
        DataOutputStream o = p.o;
        int id = in.readShort(), meta = in.readShort();
        byte[] tag = nbt ? p.rd_nbt() : null;
        if (id < 0) { o.writeShort(id); o.writeShort(meta); if (nbt) p.wr_nbt(tag); return; }
        Object[] it = item(id, meta, tag, !p.b8);
        o.writeShort((Integer) it[0]); o.writeShort((Integer) it[1]);
        if (nbt) p.wr_nbt((byte[]) it[2]);
    }

    boolean unknown_up(int id) {
        if (!known(srv) || same()) return false;

        if (info != null && (info.bkind.containsKey(id) || info.ikind.containsKey(id))) return false;
        boolean to7 = !is8(srv);
        if (id < 16384) return id != 0 && !(to7 ? HAS_B7 : HAS_B8).get(id);
        if (!to7) return false;
        return !HAS_I7.get(id) && id != BUCKET8_IRON;
    }

    void region(Pk p) throws IOException {
        DataInputStream in = p.in;
        DataOutputStream o = p.o;
        int x = p.i32(), y = p.i16(), z = p.i32();
        int xs = p.u8() + 1, ys = p.u8() + 1, zs = p.u8() + 1;
        int len = in.readInt();
        byte[] def = new byte[len];
        in.readFully(def);
        if (same()) {
            if (!openhouse.Bta.gap(cli, srv) && old_bio() == null) { o.writeInt(len); o.write(def); return; }

            byte[] raw = new byte[xs * ys * zs * 8];
            int got;
            Inflater inf = new Inflater();
            try { inf.setInput(def); got = inf.inflate(raw); }
            catch (DataFormatException e) { throw new IOException("bridge: bad chunk data"); }
            finally { inf.end(); }
            swap_ids(raw, x, y, z, xs, ys, zs, is8(srv));
            Deflater d = new Deflater(-1);
            byte[] out = new byte[Math.max(raw.length, 1024)];
            int n;
            try { d.setInput(raw, 0, got); d.finish(); n = d.deflate(out); } finally { d.end(); }
            o.writeInt(n);
            o.write(out, 0, n);
            return;
        }
        byte[] src = new byte[xs * ys * zs * 8];
        Inflater inf = new Inflater();
        try { inf.setInput(def); inf.inflate(src); }
        catch (DataFormatException e) { throw new IOException("bridge: bad chunk data"); }
        finally { inf.end(); }
        byte[] dst = new byte[xs * ys * zs * 8 + 8192];
        int[] at = { 0, 0 };
        int minCX = Math.floorDiv(x, 16), minCZ = Math.floorDiv(z, 16), maxCX = Math.floorDiv(x + xs - 1, 16), maxCZ = Math.floorDiv(z + zs - 1, 16);
        int minY = Math.max(0, y), maxY = Math.min(256, y + ys);
        for (int cx = minCX; cx <= maxCX; cx++) {
            int minX = Math.max(0, x - cx * 16), maxX = Math.min(16, x + xs - cx * 16);
            for (int cz = minCZ; cz <= maxCZ; cz++) {
                int minZ = Math.max(0, z - cz * 16), maxZ = Math.min(16, z + zs - cz * 16);
                int minS = minY / 16, maxS = (int) Math.ceil(maxY / 16.0);
                for (int s = minS; s <= maxS; s++) {
                    if (s < 0 || s >= 16) continue;
                    int y0 = Math.max(0, minY - s * 16), y1 = Math.min(16, maxY - s * 16);
                    dst = section(src, dst, at, minX, y0, minZ, maxX, y1, maxZ, p.a8, p.b8);
                }
                int cols = (maxX - minX) * (maxZ - minZ) * 3;
                dst = room(dst, at[1] + cols);
                System.arraycopy(src, at[0], dst, at[1], cols);
                at[0] += cols; at[1] += cols;
            }
        }
        Deflater d = new Deflater(-1);
        byte[] out = new byte[Math.max(xs * ys * zs * 8, at[1] + 1024)];
        int n;
        try {

            d.setInput(dst, 0, Math.min(at[1], xs * ys * zs * 8));
            d.finish();
            n = d.deflate(out);
        } finally { d.end(); }
        o.writeInt(n);
        o.write(out, 0, n);
    }

    void swap_ids(byte[] src, int x, int y, int z, int xs, int ys, int zs, boolean f8) {
        byte[] bio = old_bio();
        int si = 0;
        int minCX = Math.floorDiv(x, 16), minCZ = Math.floorDiv(z, 16), maxCX = Math.floorDiv(x + xs - 1, 16), maxCZ = Math.floorDiv(z + zs - 1, 16);
        int minY = Math.max(0, y), maxY = Math.min(256, y + ys);
        for (int cx = minCX; cx <= maxCX; cx++) {
            int minX = Math.max(0, x - cx * 16), maxX = Math.min(16, x + xs - cx * 16);
            for (int cz = minCZ; cz <= maxCZ; cz++) {
                int minZ = Math.max(0, z - cz * 16), maxZ = Math.min(16, z + zs - cz * 16);
                int minS = minY / 16, maxS = (int) Math.ceil(maxY / 16.0);
                for (int s = minS; s <= maxS; s++) {
                    if (s < 0 || s >= 16) continue;
                    int y0 = Math.max(0, minY - s * 16), y1 = Math.min(16, maxY - s * 16);
                    int sx = maxX - minX, sy = Math.max(0, y1 - y0), sz = maxZ - minZ;
                    int n = sx * sy * sz;
                    boolean full = n == 4096;
                    int rows = sy * sz;
                    int brows = full ? 2 * 16 : Math.max(0, (y1 >> 3) - (y0 >> 3)) * sz;
                    int bl = full ? 512 : brows * sx;
                    int nib = full ? 2048 : rows * (sx / 2);
                    int f = src[si++];
                    int ids = si;
                    if (f != 0) si += 2 * n;
                    int df = src[si++];
                    int data = si;
                    if (df != 0) si += n;
                    if (f != 0) for (int i = 0; i < n; i++) {
                        int id = (src[ids + 2 * i] & 255) << 8 | src[ids + 2 * i + 1] & 255;
                        if (id == 0 || id >= 16384) continue;
                        int kk = by_key(id);
                        if (kk > 0) { if (kk != id) { src[ids + 2 * i] = (byte) (kk >> 8); src[ids + 2 * i + 1] = (byte) kk; } continue; }
                        int to = fit(id);
                        if (to == id) continue;
                        int tid = to & 0xfffff;
                        src[ids + 2 * i] = (byte) (tid >> 8); src[ids + 2 * i + 1] = (byte) tid;
                        if (df != 0) src[data + i] = (byte) (to >>> 20);
                    }
                    if (f8) { int lf = src[si++]; if (lf != 0) si += n; si++; si += bl; }
                    else {
                        int sf = src[si++]; if (sf != 0) si += nib; int bf = src[si++]; if (bf != 0) si += nib;
                        int bfl = src[si++];
                        if (bfl != 0) { if (bio != null) for (int i = 0; i < bl; i++) src[si + i] = bio[src[si + i] & 255]; si += bl; }
                    }
                }
                si += (maxX - minX) * (maxZ - minZ) * 3;
            }
        }
    }

    static byte[] room(byte[] b, int need) { return need <= b.length ? b : java.util.Arrays.copyOf(b, Math.max(need, b.length * 2)); }

    byte[] section(byte[] src, byte[] dst, int[] at, int minX, int minY, int minZ, int maxX, int maxY, int maxZ, boolean a8, boolean b8) {

        int xs = maxX - minX, ys = Math.max(0, maxY - minY), zs = maxZ - minZ;
        int n = xs * ys * zs;
        boolean full = n == 4096;
        int rows = ys * zs;
        int brows = full ? 2 * 16 : Math.max(0, (maxY >> 3) - (minY >> 3)) * zs;
        int bl = full ? 512 : brows * xs;
        dst = room(dst, at[1] + n * 4 + 1024);
        int si = at[0], di = at[1];

        int f = src[si++]; dst[di++] = (byte) f;
        if (f != 0) {
            for (int i = 0; i < n; i++) {
                int id = blk((src[si] & 255) << 8 | src[si + 1] & 255, !b8);
                dst[di] = (byte) (id >> 8); dst[di + 1] = (byte) id;
                si += 2; di += 2;
            }
        }

        int df = src[si++]; dst[di++] = (byte) df;
        int data_at = di;
        if (df != 0) { System.arraycopy(src, si, dst, di, n); si += n; di += n; }
        if (f != 0) {

            if (df != 0) for (int i = 0; i < n; i++) {
                int orig = id_at(src, at[0] + 1 + i * 2) & 0x3fff;
                if (orig == 0) continue;
                int v = bmap(orig, true);
                if ((v & 1) == 0) dst[data_at + i] = (byte) ((v >>> 1) >>> 20);
            }
        }

        int nib = full ? 2048 : rows * (xs / 2);
        if (a8 == b8) throw new IllegalStateException();
        if (a8) {

            int lf = src[si++];
            if (lf == 0) { dst[di++] = 0; dst[di++] = 0; }
            else {
                byte[] sky = new byte[nib], blk = new byte[nib];
                nibbles(src, si, sky, blk, minX, xs, rows, full);
                si += n;
                dst[di++] = 1; System.arraycopy(sky, 0, dst, di, nib); di += nib;
                dst[di++] = 1; System.arraycopy(blk, 0, dst, di, nib); di += nib;
            }

            si++;
            dst[di++] = 1;
            byte[] bm = is8(srv) ? bio_down : bio_up;
            byte[] o71 = old71_bio(false);
            for (int i = 0; i < bl; i++) { int v = bm[src[si + i] & 255] & 255; dst[di + i] = o71 == null ? (byte) v : o71[v]; }
            si += bl; di += bl;
        } else {
            int sf = src[si++];
            int sky_at = si; if (sf != 0) si += nib;
            int bf = src[si++];
            int blk_at = si; if (bf != 0) si += nib;
            if (sf == 0 && bf == 0) dst[di++] = 0;
            else {
                dst[di++] = 1;
                bytes_of(src, sf != 0 ? sky_at : -1, bf != 0 ? blk_at : -1, dst, di, minX, xs, rows, full);
                di += n;
            }
            int bfl = src[si++];
            dst[di++] = 1;
            byte[] bm = is8(srv) ? bio_up : bio_down;
            byte[] i71 = old71_bio(true);
            if (bfl != 0) { for (int i = 0; i < bl; i++) dst[di + i] = bm[i71 == null ? src[si + i] & 255 : i71[src[si + i] & 255] & 255]; si += bl; }
            else java.util.Arrays.fill(dst, di, di + bl, is8(srv) ? bio_none : bm[index(BIOMES_7, "overworld.plains")]);
            di += bl;
        }
        at[0] = si; at[1] = di;
        return dst;
    }

    static int id_at(byte[] b, int i) { return (b[i] & 255) << 8 | b[i + 1] & 255; }

    byte[] old71_bio(boolean from_srv) {
        int who = from_srv ? srv : cli;
        if (openhouse.Bta.old(who) != 71) return null;
        return from_srv ? biome_map(openhouse.Bta.BIOMES_71, BIOMES_7, false) : biome_map(BIOMES_7, openhouse.Bta.BIOMES_71, false);
    }

    static void nibbles(byte[] src, int si, byte[] sky, byte[] blk, int minX, int xs, int rows, boolean full) {
        if (full) {
            for (int i = 0; i < 4096; i += 2) {
                int a = src[si + i] & 255, b = src[si + i + 1] & 255;
                sky[i >> 1] = (byte) (a >> 4 | (b >> 4) << 4);
                blk[i >> 1] = (byte) (a & 15 | (b & 15) << 4);
            }
            return;
        }
        int x0 = minX & ~1, per = xs / 2;
        for (int r = 0; r < rows; r++) {
            for (int j = 0; j < per; j++) {
                int lo = x0 + 2 * j, hi = lo + 1;
                int a = lo >= minX && lo - minX < xs ? src[si + r * xs + lo - minX] & 255 : 0;
                int b = hi >= minX && hi - minX < xs ? src[si + r * xs + hi - minX] & 255 : 0;
                sky[r * per + j] = (byte) (a >> 4 | (b >> 4) << 4);
                blk[r * per + j] = (byte) (a & 15 | (b & 15) << 4);
            }
        }
    }

    static void bytes_of(byte[] src, int sky, int blk, byte[] dst, int di, int minX, int xs, int rows, boolean full) {
        if (full) {
            for (int i = 0; i < 4096; i++) {
                int s = sky < 0 ? 0 : (src[sky + (i >> 1)] >> ((i & 1) * 4)) & 15;
                int b = blk < 0 ? 0 : (src[blk + (i >> 1)] >> ((i & 1) * 4)) & 15;
                dst[di + i] = (byte) (s << 4 | b);
            }
            return;
        }
        int x0 = minX & ~1, per = xs / 2;
        for (int r = 0; r < rows; r++) {
            for (int k = 0; k < xs; k++) {
                int x = minX + k, pos = x - x0;
                int s = 0, b = 0;
                if (pos / 2 < per) {
                    if (sky >= 0) s = (src[sky + r * per + pos / 2] >> ((pos & 1) * 4)) & 15;
                    if (blk >= 0) b = (src[blk + r * per + pos / 2] >> ((pos & 1) * 4)) & 15;
                }
                dst[di + r * xs + k] = (byte) (s << 4 | b);
            }
        }
    }

    boolean old72(Pk p, int id) throws IOException {
        DataInputStream in = p.in;
        DataOutputStream o = p.o;
        switch (id) {
            case 1: {
                if (p.c2s) return false;
                my_eid = p.i32();
                login_rest(p);

                if (p.ao != 0 && p.bo == 0) {
                    ent_names.putAll(LEGACY_NS);
                    p.begin(201);
                    o.writeByte(1);
                    o.writeInt(LEGACY_NS.size());
                    for (Map.Entry<Integer, String> e : LEGACY_NS.entrySet()) { o.writeShort(e.getKey()); utf8(o, e.getValue()); }
                }
                return true;
            }
            case 11: case 13: {

                p.f64();
                double y = in.readDouble();

                if (!p.c2s && p.a8 != p.b8) y = p.a8 ? y + EYES : y - EYES;

                double lift = !p.c2s && p.bo != 0 ? 1.0E-3 : 0;
                y += lift;
                o.writeDouble(y);
                double st = p.ao != 0 ? in.readDouble() + lift : p.c2s ? y + EYES : y - 1.625;
                if (p.bo != 0) o.writeDouble(st);
                if (BetaLayer.TRACE && (!p.c2s || trace_moves > 0)) {
                    if (!p.c2s) trace_moves = 6; else trace_moves--;
                    log.accept("bridge move @" + (System.currentTimeMillis() % 1000000) + " " + (p.c2s ? "up" : "down") + " " + id + " y " + String.format(java.util.Locale.ROOT, "%.3f", y) + " stance " + String.format(java.util.Locale.ROOT, "%.3f", st));
                }
                p.f64();
                if (id == 13) { p.f32(); p.f32(); }
                p.u8();
                return true;
            }
            case 14: {
                if (!p.c2s) return false;
                p.u8(); p.i32(); p.u8(); p.i32(); p.u8();
                double hx = 0.5, hy = 0.5;
                if (p.ao != 71) { hx = in.readDouble(); hy = in.readDouble(); }
                if (p.bo != 71) { o.writeDouble(hx); o.writeDouble(hy); }
                return true;
            }
            case 15: {
                if (!p.c2s) return false;
                if (BetaLayer.TRACE) log.accept("bridge use @" + (System.currentTimeMillis() % 1000000));
                p.i32(); p.u8(); p.i32();
                int dir = in.readUnsignedByte();
                double xp = 0.5, yp;
                if (p.ao == 71) yp = in.readDouble(); else { xp = in.readDouble(); yp = in.readDouble(); }

                int type = p.ao != 0 ? (dir < 6 ? 0 : 1) : in.readByte();
                if (p.bo != 0 && type == 1) dir = 6;
                o.writeByte(dir);
                if (p.bo == 71) o.writeDouble(yp); else { o.writeDouble(xp); o.writeDouble(yp); }
                if (p.bo == 0) o.writeByte(type);
                if (!stack_plain(p)) p.drop();
                return true;
            }
            case 19: {
                if (!p.c2s) return false;
                if (p.ao != 0) in.readInt();
                if (p.bo != 0) o.writeInt(my_eid);
                p.i8();
                return true;
            }
            case 25: {
                if (p.c2s) return false;
                p.i32(); p.s8(32767); p.i32(); p.i32(); p.i32(); p.i32();
                int item = 0, meta = 0;
                if (p.ao != 71) { item = in.readInt(); meta = in.readInt(); }
                if (p.bo != 71) { o.writeInt(item != 0 || p.ao != 71 ? item : PAINTING_ITEM); o.writeInt(meta); }
                return true;
            }
            case 27: {

                if (p.ao != 0 && p.bo != 0) { if (p.c2s) { p.f32(); p.f32(); p.f32(); p.f32(); p.u8(); p.u8(); } else return false; return true; }
                if (p.ao != 0) { in.readFloat(); in.readFloat(); in.readFloat(); in.readFloat(); in.readBoolean(); in.readBoolean(); }
                else { in.readInt(); if (in.readUnsignedByte() == 1) p.rd_nbt(); }
                p.drop();
                return true;
            }
            case 35: {

                int e = p.a8 || p.ao != 0 ? in.readInt() : my_eid;
                if (p.b8 || p.bo != 0) o.writeInt(e);
                p.t16(256, 32); p.i8();
                if (!p.c2s && !p.b8 && p.bo == 0 && e != my_eid) p.drop();
                return true;
            }
            case 36: case 37: {
                if (p.c2s || p.bo == 0) return false;

                if (p.a8 && id == 36) { in.readInt(); in.readShort(); p.drop(); return true; }
                int e = in.readInt();
                float xd = in.readFloat(), yd = in.readFloat(), zd = in.readFloat();
                in.readFloat(); in.readUnsignedByte();
                p.reid(28);
                o.writeInt(e); o.writeShort(vel(xd)); o.writeShort(vel(yd)); o.writeShort(vel(zd));
                if (dropped_ents.contains(e)) p.drop();
                return true;
            }
            case 41: {
                if (p.c2s || p.ao == p.bo || p.ao != 71 && p.bo != 71) return false;
                int e = p.ao == 71 ? my_eid : in.readInt();
                int gm;
                if (p.a8) { String k = rd_utf16(in, 256); gm = 0; for (int i = 0; i < GAMEMODES.length; i++) if (GAMEMODES[i].equals(k)) gm = i; }
                else gm = in.readByte();
                if (p.bo == 71) { if (e != my_eid) { p.drop(); return true; } o.writeByte(gm); return true; }
                o.writeInt(e);
                if (p.b8) utf16(o, GAMEMODES[gm >= 0 && gm < GAMEMODES.length ? gm : 0]); else o.writeByte(gm);
                return true;
            }
            case 108: {

                if (p.c2s || p.bo == 0) return false;
                in.readByte();
                p.drop();
                return true;
            }
            case 120: case 121: {

                if (p.bo == 0) return false;
                if (id == 120) in.readUTF(); else { in.readUTF(); in.readUTF(); in.readInt(); }
                p.drop();
                return true;
            }
            case 131: {
                if (p.c2s) return false;
                p.i16(); p.i16();
                int scale = p.ao != 0 ? 0 : in.readByte();
                if (p.bo == 0) o.writeByte(scale);
                int n = p.i8();
                for (int i = 0; i < n; i++) { p.i8(); p.i8(); p.i32(); p.i32(); p.i32(); p.n(9); }
                int len = p.u8();
                p.n(len);
                return true;
            }
            case 132: {
                p.i32(); p.i16(); p.i32();

                String ns;
                if (p.ao != 0) ns = KEY_NS.get(rd_utf8(in, 16));
                else ns = ent_names.get((int) in.readShort());
                if (p.bo != 0) utf8(o, ns == null ? "Pig" : NS_KEY.getOrDefault(ns, "Pig"));
                else { Integer n = ns == null ? null : p.ao != 0 ? LEGACY_NUM.get(ns) : id_of(ns); o.writeShort(n == null ? 0 : n); }
                return true;
            }
            case 200: {

                if (p.ao == p.bo && p.ao == 0) return false;

                if (p.ao != 0 && p.bo != 0) { p.i32(); p.i8(); return true; }
                if (p.ao != 0) in.readInt(); else rd_utf8(in, 1024);
                in.readByte();
                p.drop();
                return true;
            }
            default: return false;
        }
    }

    static int vel(float v) { return (int) (Math.max(-3.9, Math.min(3.9, v)) * 8000); }
    static final int PAINTING_ITEM = 16449;

    static final String[] ENTS_72 = {
        "1", "Item", "minecraft:item", "8", "Lightning", "minecraft:lightning", "9", "Painting", "minecraft:painting",
        "10", "Arrow", "minecraft:arrow", "11", "Snowball", "minecraft:snowball", "12", "Fireball", "minecraft:fireball",
        "20", "PrimedTnt", "minecraft:primed_tnt", "21", "FallingSand", "minecraft:falling_block", "40", "Minecart", "minecraft:minecart",
        "41", "Boat", "minecraft:boat", "42", "ArmouredZombie", "minecraft:zombie_armored", "43", "ArrowGolden", "minecraft:arrow_golden",
        "44", "Cannonball", "minecraft:cannonball", "45", "ArrowPurple", "minecraft:arrow_purple", "46", "Pebble", "minecraft:pebble",
        "47", "FireflyCluster", "minecraft:firefly_cluster", "49", "Monster", "minecraft:human", "50", "Creeper", "minecraft:creeper",
        "51", "Skeleton", "minecraft:skeleton", "52", "Spider", "minecraft:spider", "53", "Giant", "minecraft:giant",
        "54", "Zombie", "minecraft:zombie", "55", "Slime", "minecraft:slime", "56", "Ghast", "minecraft:ghast",
        "57", "PigZombie", "minecraft:zombie_pigman", "58", "Snowman", "minecraft:snowman", "59", "Scorpion", "minecraft:scorpion",
        "90", "Pig", "minecraft:pig", "91", "Sheep", "minecraft:sheep", "92", "Cow", "minecraft:cow", "93", "Chicken", "minecraft:chicken",
        "94", "Squid", "minecraft:squid", "95", "Wolf", "minecraft:wolf" };
    static final Map<Integer, String> LEGACY_NS = new java.util.LinkedHashMap<>();
    static final Map<String, Integer> LEGACY_NUM = new HashMap<>();
    static final Map<String, String> KEY_NS = new HashMap<>(), NS_KEY = new HashMap<>();
    static {
        for (int i = 0; i < ENTS_72.length; i += 3) {
            int n = Integer.parseInt(ENTS_72[i]);
            LEGACY_NS.put(n, ENTS_72[i + 2]); LEGACY_NUM.put(ENTS_72[i + 2], n);
            KEY_NS.put(ENTS_72[i + 1], ENTS_72[i + 2]); NS_KEY.put(ENTS_72[i + 2], ENTS_72[i + 1]);
        }
        KEY_NS.put("MobMonster", "minecraft:human");
    }

    static final int SAND = 250, GRAVEL = 251, MUD = 225;
    static int[] from71(int t) {
        switch (t) {
            case 10: return new int[] { 11, 0 }; case 11: return new int[] { 11, 1 }; case 12: return new int[] { 11, 2 };
            case 1: return new int[] { 10, -1 }; case 90: return new int[] { 30, -1 }; case 60: return new int[] { 1, 0 };
            case 72: return new int[] { 2, -1 }; case 61: return new int[] { 6, -1 }; case 63: return new int[] { 4, -1 };
            case 62: return new int[] { 3, -1 }; case 64: return new int[] { 5, -1 }; case 50: return new int[] { 21, -1 };
            case 70: return new int[] { 20, SAND }; case 71: return new int[] { 20, GRAVEL }; case 73: return new int[] { 20, MUD };
            default: return null;
        }
    }
    static int to71(int type, int meta) {
        switch (type) {
            case 11: return meta == 1 ? 11 : meta == 2 ? 12 : 10;
            case 10: return 1; case 30: return 90; case 1: return 60; case 2: return 72; case 6: return 61; case 4: return 63;
            case 3: return 62; case 5: return 64; case 21: return 50;
            case 20: return meta == GRAVEL ? 71 : meta == MUD ? 73 : 70;
            default: return -1;
        }
    }

    void add_entity_old(Pk p) throws IOException {
        DataInputStream in = p.in;
        DataOutputStream o = p.o;
        int eid = in.readInt();
        int type, meta = -1, owner = -1;
        short[] v = null;
        byte[] tag = null;
        int x, y, z;
        float pitch, yaw;
        if (p.ao == 71) {
            int t = in.readByte();
            x = in.readInt(); y = in.readInt(); z = in.readInt(); pitch = in.readFloat(); yaw = in.readFloat();
            owner = in.readInt();
            if (owner > 0) v = new short[] { in.readShort(), in.readShort(), in.readShort() };
            else owner = -1;
            int[] tm = from71(t);
            int at = t == 60 ? in.readInt() : 0;
            type = tm == null ? -1 : tm[0];
            meta = tm == null ? -1 : t == 60 ? at : tm[1];
        } else {
            type = in.readShort();
            x = in.readInt(); y = in.readInt(); z = in.readInt(); pitch = in.readFloat(); yaw = in.readFloat();
            if (p.ao == 0) {

                Pk q = new Pk(in, p.a8, p.a8, p.c2s);
                ent_data(q, VEH.get(type));
            }
            int opt = in.readUnsignedByte();
            if ((opt & 4) != 0) v = new short[] { in.readShort(), in.readShort(), in.readShort() };
            if ((opt & 1) != 0) owner = in.readInt();
            if ((opt & 2) != 0) meta = in.readInt();
            if (p.ao == 0 && (opt & 8) != 0) tag = p.rd_nbt();
        }
        String name = VEH.get(type);
        if (name != null) ent_type.put(eid, name);

        if ("minecraft:falling_block".equals(name)) {
            if (p.ao == 0 && p.bo != 0) {
                Map<String, Object> m = tag == null ? null : Nbt.unzip(tag);
                int b = m != null && m.get("Tile") instanceof Short ? (Short) m.get("Tile") & 0xffff : SAND;
                meta = blk_meta(b, 0, true)[0];
                tag = null;
            } else if (p.ao != 0 && p.bo == 0) {
                Map<String, Object> m = new java.util.LinkedHashMap<>();
                int[] r = blk_meta(meta > 0 ? meta : SAND, 0, !p.b8);
                m.put("Tile", (short) r[0]);
                m.put("TileData", (short) r[1]);
                tag = Nbt.zip(m);
                meta = -1;
            } else if (meta > 0) meta = blk_meta(meta, 0, true)[0];
        }
        if (name == null) { dropped_ents.add(eid); p.drop(); return; }
        if (p.bo == 71) {
            int t = to71(type, meta);
            if (t < 0) { dropped_ents.add(eid); p.drop(); return; }
            o.writeInt(eid);
            o.writeByte(t);
            o.writeInt(x); o.writeInt(y); o.writeInt(z); o.writeFloat(pitch); o.writeFloat(yaw);
            int ow = owner > 0 ? owner : v != null ? eid : 0;
            o.writeInt(ow);
            if (ow > 0) { short[] w = v == null ? new short[3] : v; o.writeShort(w[0]); o.writeShort(w[1]); o.writeShort(w[2]); }
            if (t == 60) o.writeInt(Math.max(0, meta));
            return;
        }
        o.writeInt(eid);
        o.writeShort(type);
        o.writeInt(x); o.writeInt(y); o.writeInt(z); o.writeFloat(pitch); o.writeFloat(yaw);
        if (p.bo == 0) o.writeByte(255);
        int opt = (v != null ? 4 : 0) | (owner >= 0 ? 1 : 0) | (meta >= 0 ? 2 : 0) | (p.bo == 0 && tag != null ? 8 : 0);
        o.writeByte(opt);
        if (v != null) { o.writeShort(v[0]); o.writeShort(v[1]); o.writeShort(v[2]); }
        if (owner >= 0) o.writeInt(owner);
        if (meta >= 0) o.writeInt(meta);
        if ((opt & 8) != 0) p.wr_nbt(tag);
    }

    void ent_data_old(Pk p, String ent) throws IOException {
        DataInputStream in = p.in;
        DataOutputStream o = p.o;
        while (true) {
            int id, type;
            boolean nul = false;
            if (p.ao != 0) {
                int b = in.readUnsignedByte();
                if (b == 127) break;
                type = b >> 5 & 7; id = b & 31;
            } else {
                id = in.readUnsignedByte();
                if (id == 255) break;
                type = in.readUnsignedByte();
                nul = (in.readByte() & 1) != 0;
            }
            boolean keep = !nul && (p.bo == 0 || type <= 6 && id <= 31) && !(cut_own && id >= 16);
            if (keep) {
                if (p.bo != 0) o.writeByte(type << 5 | id);
                else { o.writeByte(id); o.writeByte(type); o.writeByte(0); }
            }
            if (nul) continue;
            switch (type) {
                case 0: { int b = in.readByte(); if (keep) o.writeByte(b); break; }
                case 1: { int b = in.readShort(); if (keep) o.writeShort(b); break; }
                case 2: { int b = in.readInt(); if (keep) o.writeInt(b); break; }
                case 3: { float b = in.readFloat(); if (keep) o.writeFloat(b); break; }
                case 4: { String t = rd_utf8(in, p.ao != 0 ? 64 : 1024); if (keep) utf8(o, p.bo != 0 ? cut_utf8(t, 64) : t); break; }
                case 5: {
                    int iid = in.readShort(), cnt = in.readByte(), dmg = in.readShort();
                    byte[] tag = p.ao == 0 ? p.rd_nbt() : null;
                    if (!keep) break;
                    if (iid < 0) { o.writeShort(-1); o.writeByte(cnt); o.writeShort(dmg); if (p.bo == 0) p.wr_nbt(null); break; }
                    Object[] it = item(iid, dmg, tag, !p.b8);
                    o.writeShort((Integer) it[0]); o.writeByte(cnt); o.writeShort((Integer) it[1]);
                    if (p.bo == 0) p.wr_nbt((byte[]) it[2]);
                    break;
                }
                case 6: { int a = in.readInt(), b = in.readInt(), c = in.readInt(); if (keep) { o.writeInt(a); o.writeInt(b); o.writeInt(c); } break; }
                case 7: { long a = in.readLong(), b = in.readLong(); if (keep) { o.writeLong(a); o.writeLong(b); } break; }
                default: throw new IOException("bridge: entity data type " + type);
            }
        }
        o.writeByte(p.bo != 0 ? 127 : 255);
    }

    boolean stack71(Pk p) throws IOException {
        if (p.ao != 71 && p.bo != 71) return stack_nbt(p);
        DataInputStream in = p.in;
        DataOutputStream o = p.o;
        int id = in.readShort();
        if (id < 0) { o.writeShort(-1); return true; }
        int cnt = in.readByte(), dmg = in.readShort();
        byte[] tag = p.ao == 71 ? null : p.rd_nbt();
        Object[] it = item(id, dmg, tag, !p.b8);
        o.writeShort((Integer) it[0]); o.writeByte(cnt); o.writeShort((Integer) it[1]);
        if (p.bo != 71) p.wr_nbt((byte[]) it[2]);
        return true;
    }

    private volatile byte[] old_bio_m;
    private volatile boolean old_bio_done;
    byte[] old_bio() {
        if (old_bio_done) return old_bio_m;
        String[] a = openhouse.Bta.biomes(srv), b = openhouse.Bta.biomes(cli);
        byte[] m = null;
        if (a != null || b != null) {
            String[] sa = a != null ? a : is8(srv) ? BIOMES_8 : BIOMES_7, sb = b != null ? b : is8(cli) ? BIOMES_8 : BIOMES_7;
            m = biome_map(sa, sb, is8(srv));
        }
        old_bio_m = m;
        old_bio_done = cli != 0;
        return m;
    }

    static final Set<String> ENTS_7 = new HashSet<>(), ENTS_7_NS = ENTS_7;
    static final Set<String> PARTICLES_7 = new HashSet<>(java.util.Arrays.asList(
            "arrowtrail", "block", "blueflame", "bubble", "dripLava", "dripWater", "explode", "fallingleaf", "fireflyBlue",
            "fireflyGreen", "fireflyOrange", "fireflyRed", "flame", "footstep", "heart", "item", "largesmoke", "lava", "note",
            "portal", "puffrgb", "reddust", "slimechunk", "smoke", "snowshovel", "soulflame", "splash"));
    static {
        for (String e : ("item painting lightning falling_block minecart boat primed_tnt pebble egg arrow arrow_golden "
                + "arrow_purple snowball fireball cannonball human zombie zombie_armored zombie_pigman creeper skeleton spider "
                + "giant slime ghast snowman scorpion pig sheep cow chicken squid wolf firefly_cluster").split(" "))
            ENTS_7.add("minecraft:" + e);
    }

    static String rd_utf8(DataInputStream in, int max) throws IOException {
        int n = in.readShort();
        if (n < 0 || n > max) throw new IOException("bridge: string length " + n);
        byte[] b = new byte[n];
        in.readFully(b);
        return new String(b, StandardCharsets.UTF_8);
    }
    static void utf8(DataOutputStream o, String s) throws IOException {
        byte[] b = s.getBytes(StandardCharsets.UTF_8);
        o.writeShort(b.length);
        o.write(b);
    }
    static String rd_utf16(DataInputStream in, int max) throws IOException {
        int n = in.readShort();
        if (n < 0 || n > max) throw new IOException("bridge: string length " + n);
        byte[] b = new byte[n * 2];
        in.readFully(b);
        return new String(b, StandardCharsets.UTF_16BE);
    }
    static void utf16(DataOutputStream o, String s) throws IOException {
        o.writeShort(s.length());
        o.write(s.getBytes(StandardCharsets.UTF_16BE));
    }

    static String cut_utf8(String s, int max) {
        if (s.getBytes(StandardCharsets.UTF_8).length <= max) return s;
        int n = s.length();
        while (n > 0 && s.substring(0, n).getBytes(StandardCharsets.UTF_8).length > max) n--;
        return s.substring(0, n);
    }
    static void skip(DataInputStream in, int n) throws IOException {
        while (n > 0) {
            int k = in.skipBytes(n);
            if (k <= 0) { if (in.read() < 0) throw new EOFException(); k = 1; }
            n -= k;
        }
    }
}
