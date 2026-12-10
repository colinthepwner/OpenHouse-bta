package openhouse.bridge;

import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.zip.DataFormatException;
import java.util.zip.Deflater;
import java.util.zip.Inflater;

public final class BetaLayer {
    public static final int BETA = 14;
    public static final int P71 = 28928;

    public static boolean is_beta_handshake(InputStream in) throws IOException {
        in.mark(8);
        try {
            if (in.read() != 2) return false;
            int a = in.read(), b = in.read();
            if (a < 0 || b < 0 || (a << 8 | b) == 0) return false;
            return in.read() == 0;
        } finally { in.reset(); }
    }

    final java.util.function.Consumer<String> log;
    String name = "";
    java.security.KeyPair keys;
    public BetaLayer(java.util.function.Consumer<String> log) { this.log = log; }

    static final boolean TRACE = "1".equals(System.getenv("OPENHOUSE_BRIDGE_TRACE"));

    public volatile java.util.function.Consumer<String> tell = s -> { };

    void cant(String kind, String what) {
        if (!said.add("tell:" + kind)) return;
        String n = name == null || name.isEmpty() ? "A Beta player" : name;
        tell.accept(n + " is on Beta 1.7.3, which " + what);
    }

    public InputStream from_beta(InputStream beta, boolean c2s) throws IOException {
        Pipe p = new Pipe(1 << 20);
        start(beta, p.out, true, c2s);
        return p.in;
    }
    public OutputStream to_beta(OutputStream beta, boolean c2s) throws IOException {
        Pipe p = new Pipe(1 << 20);
        start(p.in, beta, false, c2s);
        return p.out;
    }

    void start(InputStream in, OutputStream out, boolean from_beta, boolean c2s) {
        Thread t = new Thread(() -> {
            try {
                new Run(new DataInputStream(new java.io.BufferedInputStream(in, 16384)), out, from_beta, c2s).run();
            } catch (EOFException | java.net.SocketException e) {

            } catch (Exception e) {
                StackTraceElement[] st = e.getStackTrace();
                log.accept("Beta bridge stopped: " + e + (st.length > 0 ? " at " + st[0] + (st.length > 1 ? " < " + st[1] : "") : ""));
            } finally {
                try { out.close(); } catch (IOException ignored) { }
                try { in.close(); } catch (IOException ignored) { }
            }
        }, "openhouse beta " + (from_beta ? "from" : "to") + (c2s ? " up" : " down"));
        t.setDaemon(true);
        t.start();
    }

    final class Run {
        final DataInputStream in;
        final OutputStream raw;
        final boolean fb, c2s;
        int pos_logged;
        long fat;
        final ByteArrayOutputStream buf = new ByteArrayOutputStream(4096);
        final DataOutputStream o = new DataOutputStream(buf);

        final boolean slots, unslot;
        final java.util.Set<String> sent = new java.util.HashSet<>();
        Run(DataInputStream in, OutputStream raw, boolean fb, boolean c2s) { this.in = in; this.raw = raw; this.fb = fb; this.c2s = c2s; slots = !fb && !c2s; unslot = fb && c2s; }

        void run() throws IOException {
            while (true) {
                int id = in.read();
                if (id < 0) return;
                buf.reset();
                boolean keep = packet(id);

                if (!fb && (c2s ? SERVER_NEVER : CLIENT_NEVER).contains(id)) keep = false;

                if (keep && buf.size() > 0) { if (slots) tell(); buf.writeTo(raw); }
                if (in.available() == 0 || Bridge.due(fat)) { raw.flush(); fat = System.nanoTime(); }
            }
        }

        int dy() { return fb ? D : -D; }
        int yi() throws IOException { int v = in.readInt() + dy(); o.writeInt(v); return v; }
        int yp() throws IOException { int v = in.readInt() + dy() * 32; o.writeInt(v); return v; }
        void yd() throws IOException { o.writeDouble(in.readDouble() + dy()); }

        int i8() throws IOException { int v = in.readByte(); o.writeByte(v); return v; }
        int i16() throws IOException { int v = in.readShort(); o.writeShort(v); return v; }
        int i32() throws IOException { int v = in.readInt(); o.writeInt(v); return v; }
        void i64() throws IOException { o.writeLong(in.readLong()); }
        void f32() throws IOException { o.writeFloat(in.readFloat()); }
        void f64() throws IOException { o.writeDouble(in.readDouble()); }
        void n(int c) throws IOException { byte[] b = new byte[c]; in.readFully(b); o.write(b); }
        String rd_str(int max) throws IOException { return fb ? rd16(in, max) : rd8(in, max); }
        void wr_str(String s) throws IOException { if (fb) wr8(o, s); else wr16(o, s); }
        String str(int max) throws IOException { String s = rd_str(max); wr_str(fb ? s : cut(s, max)); return s; }

        void nbt_drop() throws IOException { int n = in.readUnsignedShort(); if (n > 0 && n < 32768) skip(n); }
        void skip(int n) throws IOException { in.readFully(new byte[n]); }

        boolean packet(int id) throws IOException {

            if (!fb) switch (id) {
                case 26: skip(16); return false;
                case 35: rd8(in, 32); in.readByte(); return false;
                case 41: in.read(); if (!fb && !c2s) cant("mode", "has no game modes but survival: they stay as they are"); return false;
                case 42: in.readInt(); nbt_drop(); return false;
                case 62: skip(2 + 1 + 4 * 5); return false;
                case 63: in.readUTF(); skip(8 * 7); if (in.readBoolean()) skip(1 + 4 * 6); return false;
                case 72: rd8(in, 16); rd8(in, 32); skip(4 + 1 + 1 + 1); return false;
                case 73: skip(4 + 4 + 4 + 8 + 4 + 4); return false;
                case 74: nbt_drop(); return false;
                case 75: in.readUTF(); in.readLong(); return false;
                case 107: return false;
                case 108: in.readByte(); return false;
                case 132: skip(4 + 2 + 4); rd8(in, 16); return false;
                case 133: case 143: in.readBoolean(); if (!fb && !c2s) cant("page" + id, id == 133 ? "has no guidebook" : "has no photo mode"); return false;
                case 136: aes_from(rd8(in, 344)); return false;
                case 137: rd8(in, 64); return false;
                case 138: { int c = in.readInt(); for (int i = 0; i < c; i++) { rd8(in, 1024); rd8(in, 1024); } return false; }
                case 139: in.readInt(); return false;
                case 140: nbt_drop(); return false;
                case 142: skip(1 + 4 + 2 + 4); if (!fb && !c2s) cant("flag", "can't paint flags: the flag window won't open for them"); return false;
                case 201: { int c = in.readInt(); for (int i = 0; i < c; i++) { in.readShort(); rd8(in, 64); } return false; }
            }
            o.writeByte(id);
            switch (id) {
                case 0: return true;
                case 1: login(); if (unslot) extras(); return true;
                case 2: str(64); return true;
                case 3: chat(); return true;
                case 4: i64(); return true;
                case 5: { i32(); i16(); item_id_dmg(); if (!fb) nbt_drop(); else o.writeShort(0); return true; }
                case 6: i32(); yi(); i32(); return true;
                case 7: i32(); i32(); i8(); return true;
                case 8: i16(); return true;
                case 9: { int dim = i8(); if (fb) o.writeByte(wtype(dim)); else in.readByte(); return true; }
                case 10: i8(); return true;
                case 11: f64(); yd(); yd(); f64(); i8(); return true;
                case 12: f32(); f32(); i8(); return true;
                case 13: {
                    if (System.getenv("OPENHOUSE_BETADEBUG") != null && pos_logged++ < 6) {

                        in.mark(32); double px = in.readDouble(), a = in.readDouble(), b = in.readDouble(); in.reset();
                        System.out.println("[openhouse] Beta bridge 13 " + (fb ? "up" : "down") + ": x " + px + " y " + a + " stance " + b + " (D " + dy() + ")");
                    }
                    f64(); yd(); yd(); f64(); f32(); f32(); i8(); return true;
                }
                case 14: {

                    int st = in.readByte();
                    if (!fb && st == 5) st = 4;
                    o.writeByte(st);
                    if (st == 4 || st == 5) { i32(); i8(); i32(); i8(); return true; }
                    i32();
                    int y = in.read() + dy();
                    if (!fb && (y < 0 || y >= 128)) { skip(5); return false; }
                    o.writeByte(y); i32(); i8(); return true;
                }
                case 15: {
                    i32();
                    int y = in.read();
                    int pz = in.readInt();
                    int dir = in.read();

                    o.writeByte(dir == 255 ? y : y + dy()); o.writeInt(pz); o.writeByte(dir);
                    if (fb) o.writeDouble(0.5); else in.readDouble();

                    if (!fb && dir != 255) {
                        int iid = in.readShort();
                        if (iid < 0) { o.writeShort(iid); return true; }
                        int cnt = in.readByte(), dmg = in.readShort();
                        int[] it = ito(iid, dmg);
                        if (it[0] == 17) it[1] = it[1] & 3 | (dir < 2 ? 0 : dir < 4 ? 1 : 2) << 2;
                        o.writeShort(it[0]); o.writeByte(cnt); o.writeShort(it[1]);
                        return true;
                    }
                    stack(false); return true;
                }
                case 16: i16(); return true;
                case 17: { i32(); i8(); i32(); int y = (fb ? in.readByte() : in.readInt()) + dy(); if (fb) o.writeInt(y); else o.writeByte(y); i32(); return true; }
                case 18: case 19: i32(); i8(); return true;
                case 20: {
                    i32();
                    String nm = rd_str(16);
                    ByteArrayOutputStream rest = new ByteArrayOutputStream();
                    DataOutputStream r = new DataOutputStream(rest);
                    r.writeInt(in.readInt()); r.writeInt(in.readInt() + dy() * 32); r.writeInt(in.readInt()); r.writeByte(in.readByte()); r.writeByte(in.readByte());
                    int item = in.readShort();
                    if (fb) { wr_str(nm); o.write(rest.toByteArray()); o.writeShort(item < 0 ? item : item_to(item, 0)[0]); wr8(o, ""); o.writeByte(0); return true; }
                    String nick = rd8(in, 32); in.readByte();

                    wr16(o, cut(nick.isEmpty() ? nm : nick, 16));
                    o.write(rest.toByteArray());
                    o.writeShort(item <= 0 ? item : ito(item, 0)[0]);
                    return true;
                }
                case 21: {
                    i32(); item_id_dmg_count();
                    if (!fb) nbt_drop(); else o.writeShort(0);
                    i32(); yp(); i32(); i8(); i8(); i8(); return true;
                }
                case 22: i32(); i32(); return true;
                case 23: return vehicle();
                case 24: return mob();
                case 25: i32(); str(13); i32(); yi(); i32(); i32(); return true;
                case 27: f32(); f32(); f32(); f32(); i8(); i8(); return true;
                case 28: i32(); i16(); i16(); i16(); return true;
                case 29: case 30: i32(); return true;
                case 31: i32(); i8(); i8(); i8(); return true;
                case 32: i32(); i8(); i8(); return true;
                case 33: i32(); i8(); i8(); i8(); i8(); i8(); return true;
                case 34: i32(); i32(); yp(); i32(); i8(); i8(); return true;
                case 38: i32(); i8(); if (fb) o.writeFloat(0); else in.readFloat(); return true;
                case 39: {
                    int pass = in.readInt();
                    o.writeInt(pass);
                    if (fb) { o.writeByte(0); o.writeInt(in.readInt()); return true; }
                    if (in.readByte() != 0) { skip(12); return false; }
                    o.writeInt(in.readInt());
                    return true;
                }
                case 40: i32(); meta(); return true;
                case 50: i32(); i32(); i8(); return true;
                case 51: return chunk();
                case 52: multi(); return true;
                case 53: {
                    i32();
                    int y = (fb ? in.read() : in.readShort()) + dy();
                    if (fb) o.writeShort(y); else o.writeByte(y);
                    i32();
                    int t = fb ? in.read() : in.readShort(), m = in.read();
                    if (!fb && (y < 0 || y >= 128)) return false;
                    int[] b = fb ? blk_from(t, m) : bto(t, m);
                    if (fb) o.writeShort(b[0]); else o.writeByte(b[0]);
                    o.writeByte(b[1]);
                    return true;
                }
                case 54: { i32(); int y = in.readShort() + dy(); o.writeShort(y); i32(); i8(); i8(); return fb || (y >= 0 && y < 128); }
                case 60: {
                    f64(); yd(); f64(); f32();
                    int c = i32();
                    n(c * 3);
                    if (fb) o.writeBoolean(true); else in.readBoolean();
                    return true;
                }
                case 61: {
                    int sfx = i32(); i32();
                    int y = (fb ? in.readByte() : in.readInt()) + dy();
                    if (fb) o.writeInt(y); else o.writeByte(y);
                    i32();
                    int data = in.readInt();
                    if (!fb && (y < 0 || y >= 128)) return false;

                    if (sfx == 2001) data = fb ? blk_from(data & 255, 0)[0] : bto(data & 0x3fff, 0)[0];
                    o.writeInt(data);
                    return true;
                }
                case 70: i8(); return true;
                case 71: i32(); i8(); i32(); yp(); i32(); return true;
                case 100: { int wid = in.readByte(); o.writeByte(wid); if (TRACE) log.accept("Beta bridge open window " + wid); int t = in.readByte(); o.writeByte(!fb && (t < 0 || t > 3) ? 0 : t); o.writeUTF(in.readUTF()); i8(); return true; }
                case 101: i8(); return true;
                case 102: return click();
                case 103: { i8(); i16(); stack(true); return true; }
                case 104: { i8(); int c = i16(); for (int i = 0; i < c; i++) stack(false); return true; }
                case 105: i8(); i16(); i16(); return true;
                case 106: i8(); i16(); i8(); return true;
                case 130: {
                    i32();
                    o.writeShort(in.readShort() + dy());
                    i32();
                    for (int i = 0; i < 4; i++) str(15);
                    if (fb) { o.writeInt(0); o.writeInt(0); } else { in.readInt(); in.readInt(); }
                    return true;
                }
                case 131: {

                    if (fb) { in.readShort(); in.readShort(); skip(in.readUnsignedByte()); return false; }
                    in.readShort(); in.readShort();
                    int w = in.readByte();
                    for (int i = 0; i < w; i++) skip(15);
                    skip(in.readByte() & 255);
                    return false;
                }
                case 200: i32(); i8(); return fb;
                case 250: return payload();
                case 247: {

                    int inner = in.read(), len = in.readInt();
                    byte[] d = new byte[Math.max(0, len)];
                    in.readFully(d);
                    if (inner != 250) { o.writeByte(inner); o.writeInt(d.length); o.write(d); return true; }
                    buf.reset();
                    o.writeByte(250);

                    Run r2 = new Run(new DataInputStream(new java.io.ByteArrayInputStream(d)), raw, fb, c2s);
                    r2.buf.reset();
                    r2.o.writeByte(250);
                    boolean ok = r2.payload();
                    buf.reset();
                    if (ok) r2.buf.writeTo(buf);
                    return ok;
                }
                case 254: return false;
                case 255: { String s = rd16(in, 32767); wr16(o, fb ? s : cut(s, 100)); return true; }
                default: throw new IOException("Beta bridge: packet " + id + " from " + (fb ? "Beta" : "7.1") + " isn't known");
            }
        }

        void login() throws IOException {
            int first = in.readInt();

            o.writeInt(c2s ? (fb ? P71 : BETA) : first);
            String nm = rd_str(16);
            if (c2s && !nm.isEmpty()) name = nm;
            wr_str(nm);
            if (!fb) { String k = rd8(in, 392); if (c2s) cli_pub = k; }
            else wr8(o, public_key());
            o.writeLong(in.readLong());
            int dim = in.readByte();
            o.writeByte(dim);
            if (!fb) { in.readByte(); in.readByte(); }

            else { o.writeByte(wtype(dim)); o.writeByte(1); }
            if (fb && !c2s) chat_key();
        }

        void chat_key() throws IOException {
            String pub = cli_pub;
            if (pub == null) return;
            try {
                javax.crypto.KeyGenerator g = javax.crypto.KeyGenerator.getInstance("AES");
                g.init(128);
                javax.crypto.SecretKey k = g.generateKey();
                java.security.PublicKey pk = java.security.KeyFactory.getInstance("RSA").generatePublic(new java.security.spec.X509EncodedKeySpec(java.util.Base64.getDecoder().decode(pub)));
                javax.crypto.Cipher c = javax.crypto.Cipher.getInstance("RSA");
                c.init(javax.crypto.Cipher.ENCRYPT_MODE, pk);

                String sealed = java.util.Base64.getEncoder().encodeToString(c.doFinal(java.util.Base64.getEncoder().encodeToString(k.getEncoded()).getBytes(StandardCharsets.UTF_8)));
                aes = k;
                o.writeByte(136); wr8(o, sealed);
            } catch (Exception e) { log.accept("Beta bridge: couldn't make a chat key (" + e + ")"); }
        }

        void chat() throws IOException {
            String s = rd_str(fb ? 119 : 1024);
            if (fb) { wr8(o, s); o.writeBoolean(false); return; }
            if (in.readBoolean()) s = aes_dec(s);
            s = colours(s);
            buf.reset();
            while (s.length() > 119) {
                int cut = s.lastIndexOf(' ', 119);
                if (cut < 40) cut = 119;
                if (s.charAt(cut - 1) == '§') cut--;
                o.writeByte(3); wr16(o, s.substring(0, cut));
                s = s.substring(cut).trim();
            }
            o.writeByte(3); wr16(o, s);
        }

        void stack(boolean tag) throws IOException {
            int id = in.readShort();
            if (id < 0) { o.writeShort(id); return; }
            int cnt = in.readByte(), dmg = in.readShort();
            int[] it = fb ? ifrom(id, dmg) : ito(id, dmg);
            o.writeShort(it[0]); o.writeByte(cnt); o.writeShort(it[1]);
            if (tag) { if (fb) o.writeShort(0); else nbt_drop(); }
        }
        void item_id_dmg() throws IOException {
            int id = in.readShort(), dmg = in.readShort();
            if (id < 0) { o.writeShort(id); o.writeShort(dmg); return; }
            int[] it = fb ? ifrom(id, dmg) : ito(id, dmg);
            o.writeShort(it[0]); o.writeShort(it[1]);
        }
        void item_id_dmg_count() throws IOException {
            int id = in.readShort(), cnt = in.readByte(), dmg = in.readShort();
            int[] it = fb ? ifrom(id, dmg) : ito(id, dmg);
            o.writeShort(it[0]); o.writeByte(cnt); o.writeShort(it[1]);
        }

        int[] bto(int id, int meta) {
            if (is_code(id)) {
                int s = slots ? mslot(id) : -1;
                if (s > 0) return new int[] { s, meta & 15 };
                int b = back_of(id);
                if ((b & 0xfffff) >= 16384) return item_to(b & 0xfffff, meta);
                return blk_to(b & 0xfffff, b >>> 20);
            }
            if (slots && id > 0 && id < SLOT_KEY.length && SLOT_KEY[id] != null) {
                int s = slot_of[id];
                if (s == 0) s = slot(id);
                if (s > 0) return new int[] { s, meta & 15 };

                int f = EXTRA_BACK[id];
                if (f != 0) return blk_to(f >>> 1, (f & 1) != 0 ? meta : 0);
            }
            return blk_to(id, meta);
        }

        int[] ito(int id, int dmg) {
            if (id >= 16384) return item_to(id, dmg);
            int[] b = bto(id, dmg);
            return new int[] { b[0] == 0 ? 1 : b[0], b[0] >= SLOT0 ? dmg : b[1] };
        }
        int[] ifrom(int id, int dmg) {
            if (unslot && id >= SLOT0 && id < 256) { int b = unslot(id); if (b > 0) return new int[] { b, dmg }; }
            return item_from(id, dmg);
        }

        void extras() throws IOException {
            ByteArrayOutputStream b = new ByteArrayOutputStream();
            DataOutputStream d = new DataOutputStream(b);
            d.writeInt(BetaKeys.EXTRA.length);
            for (int id : BetaKeys.EXTRA) d.writeShort(id);
            o.writeByte(250); wr8(o, Bridge.SLOTS); o.writeInt(b.size()); b.writeTo(o);
        }

        void tell() throws IOException {
            int[] now;
            synchronized (BetaLayer.this) {
                if (fresh.isEmpty()) return;
                now = new int[fresh.size()];
                for (int k = 0; k < now.length; k++) now[k] = fresh.get(k);
                fresh.clear();
            }
            ByteArrayOutputStream b = new ByteArrayOutputStream(4096);
            DataOutputStream d = new DataOutputStream(b);
            int n = 0;
            for (int k = 0; k <= now.length; k++) {
                if (n > 0 && (k == now.length || b.size() > 24000)) {
                    byte[] body = b.toByteArray();
                    body[0] = (byte) (n >> 8); body[1] = (byte) n;
                    ByteArrayOutputStream p = new ByteArrayOutputStream(body.length + 32);
                    DataOutputStream w = new DataOutputStream(p);
                    w.writeByte(250); wr16(w, BS); w.writeShort(body.length); w.write(body);
                    p.writeTo(raw);
                    b.reset(); n = 0;
                }
                if (k == now.length) break;
                if (n == 0) d.writeShort(0);
                int s = now[k], id = unslot(s);
                d.writeByte(s); d.writeUTF(is_code(id) ? mod_line(id) : SLOT_KEY[id]);
                n++;
            }
            for (int s : now) { int id = unslot(s); if (is_code(id)) art(id); }
        }

        void art(int code) throws IOException {
            String key = mod_key(code);
            if (key == null) return;
            byte[][] t = tex(key);
            Bridge.HostInfo h = info;
            String kind = h == null ? null : h.bkind.get(host_of(code));
            for (int f = 0; f < 3; f++) {
                if (t[f] == null || overlay(kind, t[f])) continue;
                ByteArrayOutputStream b = new ByteArrayOutputStream(t[f].length + 64);
                DataOutputStream d = new DataOutputStream(b);
                d.writeUTF("mod:" + key + "#" + FACES[f]);
                d.writeShort(t[f].length);
                d.write(t[f]);
                ByteArrayOutputStream p = new ByteArrayOutputStream(b.size() + 32);
                DataOutputStream w = new DataOutputStream(p);
                w.writeByte(250); wr16(w, BT); w.writeShort(b.size()); b.writeTo(w);
                p.writeTo(raw);
            }
            for (java.util.Map.Entry<String, byte[]> e : look(key, kind, h != null && h.bface.containsKey(host_of(code))).png.entrySet()) {
                if (!sent.add(e.getKey())) continue;
                ByteArrayOutputStream b = new ByteArrayOutputStream(e.getValue().length + 64);
                DataOutputStream d = new DataOutputStream(b);
                d.writeUTF("mod:" + e.getKey());
                d.writeShort(e.getValue().length);
                d.write(e.getValue());
                ByteArrayOutputStream p = new ByteArrayOutputStream(b.size() + 32);
                DataOutputStream w = new DataOutputStream(p);
                w.writeByte(250); wr16(w, BT); w.writeShort(b.size()); b.writeTo(w);
                p.writeTo(raw);
            }
        }

        boolean overlay(String kind, byte[] png) {
            if (kind != null && !SOLID_KINDS.contains(kind)) return false;
            try {
                java.awt.image.BufferedImage im = javax.imageio.ImageIO.read(new java.io.ByteArrayInputStream(png));
                if (im == null) return false;
                int clear = 0, n = im.getWidth() * im.getHeight();
                for (int y = 0; y < im.getHeight(); y++) for (int x = 0; x < im.getWidth(); x++) if ((im.getRGB(x, y) >>> 24) < 128) clear++;
                return clear * 100 > n * 85;
            } catch (Exception e) { return false; }
        }

        void meta() throws IOException {
            while (true) {
                int b = in.readByte();
                o.writeByte(b);
                if (b == 127) return;
                switch ((b & 0xE0) >> 5) {
                    case 0: i8(); break;
                    case 1: i16(); break;
                    case 2: i32(); break;
                    case 3: f32(); break;
                    case 4: str(64); break;
                    case 5: item_id_dmg_count(); break;
                    case 6: i32(); i32(); i32(); break;
                    default: throw new IOException("Beta bridge: entity data kind " + ((b & 0xE0) >> 5));
                }
            }
        }

        boolean vehicle() throws IOException {
            int eid = in.readInt(), type = in.readByte(), x = in.readInt(), y = in.readInt(), z = in.readInt();
            float pitch = 0, yaw = 0;
            if (!fb) { pitch = in.readFloat(); yaw = in.readFloat(); }
            int owner = in.readInt();
            short vx = 0, vy = 0, vz = 0;
            if (owner > 0) { vx = in.readShort(); vy = in.readShort(); vz = in.readShort(); }
            if (!fb && type == 60) in.readInt();

            if (!fb && !BETA_OBJECTS.contains(type)) return false;
            if (!fb) seen("object", type);
            o.writeInt(eid); o.writeByte(type); o.writeInt(x); o.writeInt(y + dy() * 32); o.writeInt(z);
            if (fb) { o.writeFloat(pitch); o.writeFloat(yaw); }
            o.writeInt(owner);
            if (owner > 0) { o.writeShort(vx); o.writeShort(vy); o.writeShort(vz); }
            if (fb && type == 60) o.writeInt(0);
            return true;
        }

        boolean mob() throws IOException {
            i32();
            int type = fb ? in.readByte() : in.readShort();
            if (!fb) {

                if (type == 42) type = 54; else if (type == 58) type = 91; else if (type == 59) type = 52;
                if (!(type >= 48 && type <= 57 || type >= 90 && type <= 95)) { skip_rest_mob(); return false; }
                o.writeByte(type);
                seen("mob", type);
            } else o.writeShort(type);
            i32(); yp(); i32(); i8(); i8();
            meta();
            if (fb) { wr8(o, ""); o.writeByte(0); } else { rd8(in, 32); in.readByte(); }
            return true;
        }
        void skip_rest_mob() throws IOException {
            in.readInt(); in.readInt(); in.readInt(); in.readByte(); in.readByte();
            meta();
            rd8(in, 32); in.readByte();
        }

        boolean click() throws IOException {
            int w = in.readByte();
            o.writeByte(w);
            if (fb) {
                int slot = in.readShort(), right = in.readByte(), act = in.readShort();
                boolean shift = in.readBoolean();
                if (TRACE) log.accept("Beta bridge click: window " + w + " slot " + slot + " button " + right + " shift " + shift + " action " + act);

                int a; int[] args;
                if (slot == -999) { a = right != 0 ? 2 : 3; args = new int[0]; }
                else if (shift) { a = 8; args = new int[] { slot }; }
                else { a = right != 0 ? 1 : 0; args = new int[] { slot }; }
                o.writeByte(a);
                o.writeByte(args.length);
                for (int v : args) o.write(v);
                o.writeShort(act);
                stack(false);
                return true;
            }
            int a = in.readByte(), argc = in.readByte();
            int[] args = new int[Math.max(0, argc)];
            for (int i = 0; i < args.length; i++) args[i] = in.read();
            int act = in.readShort();

            int slot, right = 0; boolean shift = false;
            switch (a) {
                case 0: slot = args.length > 0 ? args[0] : -999; break;
                case 1: slot = args.length > 0 ? args[0] : -999; right = 1; break;
                case 2: slot = -999; right = 1; break;
                case 3: slot = -999; break;
                case 8: slot = args.length > 0 ? args[0] : -999; shift = true; break;
                default: { buf.reset(); stack_skip(); return false; }
            }
            o.writeShort(slot); o.writeByte(right); o.writeShort(act); o.writeBoolean(shift);
            stack(false);
            return true;
        }
        void stack_skip() throws IOException { if (in.readShort() >= 0) { in.readByte(); in.readShort(); } }

        boolean payload() throws IOException {

            String ch = rd_str(20);
            int len = fb ? in.readShort() : in.readInt();
            if (len < 0 || len > 1 << 20) throw new IOException("Beta bridge: payload " + len + " long");
            byte[] d = new byte[len];
            in.readFully(d);
            if (!fb && len >= 32768) return false;

            if (fb && c2s && Bridge.HAVE.equals(ch)) return false;
            wr_str(ch);
            if (fb) o.writeInt(d.length); else o.writeShort(d.length);
            o.write(d);
            return true;
        }

        boolean chunk() throws IOException {
            int x = in.readInt(), y = in.readShort(), z = in.readInt();
            int sx = in.read() + 1, sy = in.read() + 1, sz = in.read() + 1;
            byte[] zipped = new byte[in.readInt()];
            in.readFully(zipped);
            int minX = x & 15, minY = y, minZ = z & 15, maxX = minX + sx, maxY = minY + sy, maxZ = minZ + sz;

            int n = sx * sy * sz;
            int[] ids = new int[n];
            byte[] meta = new byte[n], sky = new byte[n], bl = new byte[n];
            java.util.Arrays.fill(sky, (byte) 15);
            byte[] raw_ = inflate(zipped, fb ? (n * 5) / 2 : n * 4 + 16 * 5 + sx * sz * 3 + 4096);
            if (fb) read_beta(raw_, ids, meta, sky, bl, sx, sy, sz);
            else read_71(raw_, ids, meta, sky, bl, minX, minY, minZ, maxX, maxY, maxZ);
            if (fb) for (int i = 0; i < n; i++) {
                int[] b = blk_from(ids[i], meta[i] & 15);
                ids[i] = b[0]; meta[i] = (byte) b[1];
            }

            int oy;
            if (!fb) {
                int lo = Math.max(minY, D), hi = Math.min(maxY, D + 128);
                if (hi <= lo) return false;
                int sy2 = hi - lo, n2 = sx * sy2 * sz;
                int[] ids2 = new int[n2];
                byte[] m2 = new byte[n2], s2 = new byte[n2], b2 = new byte[n2];
                for (int cx = 0; cx < sx; cx++) for (int cz = 0; cz < sz; cz++) for (int cy = 0; cy < sy2; cy++) {
                    int a = at(cx, lo - minY + cy, cz, sy, sz), b = at(cx, cy, cz, sy2, sz);
                    if (lo + cy == D) { ids2[b] = 7; m2[b] = 0; }
                    else { int[] r = bto(ids[a], meta[a] & 255); ids2[b] = r[0]; m2[b] = (byte) r[1]; }
                    s2[b] = sky[a]; b2[b] = bl[a];
                }
                ids = ids2; meta = m2; sky = s2; bl = b2; sy = sy2; oy = lo - D;
            } else oy = y + D;
            byte[] out = fb ? write_71(ids, meta, sky, bl, minX, minY + D, minZ, maxX, maxY + D, maxZ) : write_beta(ids, meta, sky, bl, sx, sy, sz);
            byte[] z2 = deflate(out);
            o.writeInt(x); o.writeShort(oy); o.writeInt(z);
            o.writeByte(sx - 1); o.writeByte(sy - 1); o.writeByte(sz - 1);
            o.writeInt(z2.length); o.write(z2);
            return true;
        }

        int at(int x, int y, int z, int sy, int sz) { return (x * sz + z) * sy + y; }

        void read_beta(byte[] d, int[] ids, byte[] meta, byte[] sky, byte[] bl, int sx, int sy, int sz) {
            int n = sx * sy * sz, k = 0;
            for (int i = 0; i < n; i++) ids[i] = d[k++] & 255;
            for (int i = 0; i < n; i += 2) { meta[i] = (byte) (d[k] & 15); if (i + 1 < n) meta[i + 1] = (byte) ((d[k] >> 4) & 15); k++; }
            for (int i = 0; i < n; i += 2) { bl[i] = (byte) (d[k] & 15); if (i + 1 < n) bl[i + 1] = (byte) ((d[k] >> 4) & 15); k++; }
            for (int i = 0; i < n; i += 2) { sky[i] = (byte) (d[k] & 15); if (i + 1 < n) sky[i + 1] = (byte) ((d[k] >> 4) & 15); k++; }
        }
        byte[] write_beta(int[] ids, byte[] meta, byte[] sky, byte[] bl, int sx, int sy, int sz) {
            int n = sx * sy * sz;
            byte[] d = new byte[n + 3 * ((n + 1) / 2)];
            int k = 0;
            for (int i = 0; i < n; i++) d[k++] = (byte) ids[i];
            for (byte[] a : new byte[][] { meta, bl, sky })
                for (int i = 0; i < n; i += 2) d[k++] = (byte) ((a[i] & 15) | (i + 1 < n ? (a[i + 1] & 15) << 4 : 0));
            return d;
        }

        void read_71(byte[] d, int[] ids, byte[] meta, byte[] sky, byte[] bl, int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
            int sx = maxX - minX, sy = maxY - minY, sz = maxZ - minZ, k = 0;
            for (int s = minY / 16; s <= (int) Math.ceil(maxY / 16.0); s++) {
                if (s < 0 || s >= 16) continue;
                int a = Math.max(0, minY - s * 16), b = Math.min(16, maxY - s * 16);
                if (d[k++] == 1) for (int cy = a; cy < b; cy++) for (int cz = minZ; cz < maxZ; cz++) for (int cx = minX; cx < maxX; cx++) {
                    ids[at(cx - minX, s * 16 + cy - minY, cz - minZ, sy, sz)] = ((d[k] & 255) << 8 | (d[k + 1] & 255)); k += 2;
                }
                if (d[k++] == 1) for (int cy = a; cy < b; cy++) for (int cz = minZ; cz < maxZ; cz++) for (int cx = minX; cx < maxX; cx++)
                    meta[at(cx - minX, s * 16 + cy - minY, cz - minZ, sy, sz)] = d[k++];
                for (byte[] arr : new byte[][] { sky, bl }) {
                    if (d[k++] != 1) continue;

                    for (int cy = a; cy < b; cy++) for (int cz = minZ; cz < maxZ; cz++) for (int cx = minX; cx + 1 < maxX; cx += 2) {
                        int v = d[k++];
                        arr[at(cx - minX, s * 16 + cy - minY, cz - minZ, sy, sz)] = (byte) (v & 15);
                        arr[at(cx + 1 - minX, s * 16 + cy - minY, cz - minZ, sy, sz)] = (byte) ((v >> 4) & 15);
                    }
                }
                if (d[k++] == 1) k += Math.max(0, (b >> 3) - (a >> 3)) * sz * sx;
            }
        }
        byte[] write_71(int[] ids, byte[] meta, byte[] sky, byte[] bl, int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
            int sx = maxX - minX, sy = maxY - minY, sz = maxZ - minZ;
            ByteArrayOutputStream b = new ByteArrayOutputStream(sx * sy * sz * 5 + 256);
            for (int s = minY / 16; s <= (int) Math.ceil(maxY / 16.0); s++) {
                if (s < 0 || s >= 16) continue;
                int lo = Math.max(0, minY - s * 16), hi = Math.min(16, maxY - s * 16);
                b.write(1);
                for (int cy = lo; cy < hi; cy++) for (int cz = minZ; cz < maxZ; cz++) for (int cx = minX; cx < maxX; cx++) {
                    int v = ids[at(cx - minX, s * 16 + cy - minY, cz - minZ, sy, sz)];
                    b.write(v >> 8); b.write(v);
                }
                b.write(1);
                for (int cy = lo; cy < hi; cy++) for (int cz = minZ; cz < maxZ; cz++) for (int cx = minX; cx < maxX; cx++)
                    b.write(meta[at(cx - minX, s * 16 + cy - minY, cz - minZ, sy, sz)]);
                for (byte[] arr : new byte[][] { sky, bl }) {
                    b.write(1);
                    for (int cy = lo; cy < hi; cy++) for (int cz = minZ; cz < maxZ; cz++) for (int cx = minX; cx + 1 < maxX; cx += 2)
                        b.write((arr[at(cx - minX, s * 16 + cy - minY, cz - minZ, sy, sz)] & 15) | (arr[at(cx + 1 - minX, s * 16 + cy - minY, cz - minZ, sy, sz)] & 15) << 4);
                }
                b.write(0);
            }

            for (int i = 0; i < 3 * sx * sz; i++) b.write(128);
            return b.toByteArray();
        }

        void multi() throws IOException {
            int cx = in.readInt(), cz = in.readInt(), c = in.readShort() & 0xFFFF;
            int[] pos = new int[c], ids = new int[c], meta = new int[c];
            for (int i = 0; i < c; i++) pos[i] = fb ? in.readShort() : in.readInt();
            for (int i = 0; i < c; i++) ids[i] = fb ? in.read() : in.readShort();
            for (int i = 0; i < c; i++) meta[i] = in.read();

            if (!fb) {
                int k = 0;
                for (int i = 0; i < c; i++) { int y = (pos[i] >> 8 & 0xFFFF) - D; if (y >= 0 && y < 128) { pos[k] = pos[i]; ids[k] = ids[i]; meta[k] = meta[i]; k++; } }
                c = k;
            }
            o.writeInt(cx); o.writeInt(cz); o.writeShort(c);
            for (int i = 0; i < c; i++) {

                int p = pos[i], x, y, z;
                if (fb) { x = p >> 12 & 15; z = p >> 8 & 15; y = (p & 255) + D; o.writeInt(x | z << 4 | y << 8); }
                else { x = p & 15; z = p >> 4 & 15; y = (p >> 8 & 0xFFFF) - D; o.writeShort(x << 12 | z << 8 | y); }
            }
            int[][] b = new int[c][];
            for (int i = 0; i < c; i++) b[i] = fb ? blk_from(ids[i], meta[i]) : bto(ids[i], meta[i]);
            for (int i = 0; i < c; i++) { if (fb) o.writeShort(b[i][0]); else o.writeByte(b[i][0]); }
            for (int i = 0; i < c; i++) o.writeByte(b[i][1]);
        }
    }

    final java.util.Set<String> said = java.util.Collections.synchronizedSet(new java.util.HashSet<>());
    void seen(String what, int type) { if (said.add(what + type)) log.accept("Beta bridge: passes " + what + " " + type); }

    static final int SLOT0 = 100;
    static final String BS = "OH|BS";
    final int[] slot_of = new int[BetaKeys.KEY.length];
    final int[] blk_of = new int[256];
    int next_slot = SLOT0;

    final java.util.List<Integer> fresh = new java.util.ArrayList<>();

    synchronized int slot(int id) {
        if (slot_of[id] != 0) return slot_of[id];
        if (next_slot > 255) { slot_of[id] = -1; if (said.add("full")) log.accept("Beta bridge: all " + (256 - SLOT0) + " block slots taken, stand-ins from here"); return -1; }
        int s = next_slot++;
        slot_of[id] = s; blk_of[s] = id;
        fresh.add(s);
        return s;
    }
    synchronized int unslot(int s) { return blk_of[s]; }

    public static final int MOD0 = 15000;
    static final String BT = "OH|BT";
    static final String[] FACES = { "side", "top", "bottom" };
    public volatile Bridge.HostInfo info;

    public static volatile java.util.function.Supplier<java.util.Collection<java.io.File>> JARS = java.util.Collections::emptyList;
    final java.util.Map<Integer, Integer> code_of = new java.util.HashMap<>(), mslot_of = new java.util.HashMap<>();
    final int[] host_of = new int[16384 - MOD0], back_of = new int[16384 - MOD0];

    static final java.util.Set<String> SOLID_KINDS = new java.util.HashSet<>(java.util.Arrays.asList("cube", "other", "box", "furnace", "dispenser", "workbench", "chest", "lit", "slab", "stairs"));
    public static boolean is_code(int id) { return id >= MOD0 && id < 16384; }

    public synchronized int mod_code(int host, int standin) {
        Integer c = code_of.get(host);
        if (c != null) return c;
        int n = code_of.size();
        if (n >= host_of.length) return standin & 0xfffff;
        code_of.put(host, MOD0 + n);
        host_of[n] = host;
        back_of[n] = standin;
        return MOD0 + n;
    }
    public synchronized int host_of(int code) { int n = code - MOD0; return n >= 0 && n < code_of.size() ? host_of[n] : 1; }
    synchronized int back_of(int code) { int n = code - MOD0; return n >= 0 && n < code_of.size() ? back_of[n] : 1; }
    synchronized int mslot(int code) {
        Integer s = mslot_of.get(code);
        if (s != null) return s;
        if (next_slot > 255) { mslot_of.put(code, -1); if (said.add("full")) log.accept("Beta bridge: all " + (256 - SLOT0) + " block slots taken, stand-ins from here"); return -1; }
        int t = next_slot++;
        mslot_of.put(code, t); blk_of[t] = code;
        fresh.add(t);
        return t;
    }

    public boolean has_item_art(int host_id) {
        Bridge.HostInfo h = info;
        String key = h == null ? null : h.keys.get(host_id);
        return key != null && tex(key)[0] != null;
    }
    String mod_key(int code) { Bridge.HostInfo h = info; return h == null ? null : h.keys.get(host_of(code)); }

    String mod_line(int code) {
        Bridge.HostInfo h = info;
        int id = host_of(code);
        String key = h == null ? null : h.keys.get(id);
        if (key == null) key = "openhouse:block/unknown_" + id;
        if (h == null) return "mod\t" + key + "\tcube\t808080\t0\t1\t";
        String nm = h.names.getOrDefault(id, "");

        if (id >= 16384) return "mod\t" + key + "\titem\t808080\t0\t1\t" + nm.replace('\t', ' ');
        return "mod\t" + key + "\t" + h.bkind.getOrDefault(id, "cube") + "\t" + Integer.toHexString(h.brgb.getOrDefault(id, 0x808080))
            + "\t" + h.blight.getOrDefault(id, 0) + "\t" + h.bheight.getOrDefault(id, 1f) + "\t" + nm.replace('\t', ' ')
            + "\t" + look(key, h.bkind.get(id), h.bface.containsKey(id)).line() + "\t" + h.bface.getOrDefault(id, "");
    }

    static final java.util.Map<String, byte[][]> TEX = new java.util.concurrent.ConcurrentHashMap<>();
    static byte[][] tex(String key) { return TEX.computeIfAbsent(key, BetaLayer::find_tex); }
    static byte[][] find_tex(String key) {
        byte[][] out = new byte[3][];
        int c = key.indexOf(':');
        if (c < 0) return out;
        String ns = key.substring(0, c), path = key.substring(c + 1);
        String name = path.startsWith("block/") ? path.substring(6) : path;
        String base = "assets/" + ns + "/";
        if (path.startsWith("item/")) return find_item_tex(base, path.substring(5));
        for (java.io.File j : JARS.get()) {
            try (java.util.zip.ZipFile z = new java.util.zip.ZipFile(j)) {
                if (z.stream().noneMatch(e -> e.getName().startsWith(base + "textures/"))) continue;
                String[] picks = from_model(z, base, ns, name);
                if (picks[0] == null) picks = by_name(z, base, name);
                for (int f = 0; f < 3; f++) if (picks[f] != null) out[f] = tile16(z, picks[f]);
                if (out[0] != null) return out;
            } catch (Exception ignored) { }
        }
        return out;
    }

    static byte[][] find_item_tex(String base, String name) {
        byte[][] out = new byte[3][];
        String dir = base + "textures/item/";
        for (java.io.File j : JARS.get()) {
            try (java.util.zip.ZipFile z = new java.util.zip.ZipFile(j)) {
                if (z.stream().noneMatch(e -> e.getName().startsWith(dir))) continue;
                String pick = first(z, dir, name, name.replace('.', '_'), name.replace('/', '_'));
                if (pick == null) {
                    java.util.List<String> all = new java.util.ArrayList<>();
                    for (java.util.Enumeration<? extends java.util.zip.ZipEntry> en = z.entries(); en.hasMoreElements(); ) {
                        String n = en.nextElement().getName();
                        if (n.startsWith(dir) && n.endsWith(".png")) all.add(n);
                    }
                    pick = best(all, dir, name, null);
                }
                if (pick == null) continue;
                out[0] = tile16(z, pick);
                out[1] = out[2] = out[0];
                if (out[0] != null) return out;
            } catch (Exception ignored) { }
        }
        return out;
    }

    static final class Look {
        final String[] face = { "", "", "", "" };
        final java.util.Map<String, byte[]> png = new java.util.LinkedHashMap<>();
        boolean any() { for (String f : face) if (!f.isEmpty()) return true; return false; }
        String line() { return any() ? String.join("|", face) : ""; }
    }
    static final java.util.Map<String, Look> LOOK = new java.util.concurrent.ConcurrentHashMap<>();

    static Look look(String key, String kind, boolean turns) { return LOOK.computeIfAbsent(key, k -> find_look(k, kind, turns)); }
    static Look find_look(String key, String kind, boolean turns) {
        Look l = new Look();
        int c = key.indexOf(':');
        if (c < 0 || kind != null && !SOLID_KINDS.contains(kind)) return l;
        String ns = key.substring(0, c), path = key.substring(c + 1);
        if (path.startsWith("item/")) return l;
        String name = path.startsWith("block/") ? path.substring(6) : path;
        String base = "assets/" + ns + "/";
        for (java.io.File j : JARS.get()) {
            try (java.util.zip.ZipFile z = new java.util.zip.ZipFile(j)) {
                if (z.stream().noneMatch(e -> e.getName().startsWith(base + "textures/"))) continue;
                if (look_model(z, ns, base + "models/block/" + name + ".json", null, l)) return l;
                String over = see_through_pick(z, base, name);
                if (over == null) { if (turns && look_front(z, ns, base, name, l)) return l; continue; }

                String om = model_using(z, base, over);
                if (om != null && look_model(z, ns, sibling(z, om), om, l)) return l;
                if (look_code(z, over, l)) return l;
                l.face[3] = tok(z, ns, id_of(over), l);
                return l;
            } catch (Exception ignored) { }
        }
        return l;
    }

    static boolean look_model(java.util.zip.ZipFile z, String ns, String entry, String over, Look l) {
        java.util.Map<String, Object> m = model(z, entry);
        if (m == null) return false;
        java.util.Map<String, String> tx = textures(m);
        String[] dir = new String[6];
        java.util.List<Object> els = model_elements(z, m);
        if (els != null) {
            for (Object e : els) {
                java.util.Map<String, Object> el = openhouse.Json.obj(e);
                if (el != null && cube(el)) faces(el, tx, dir);
            }
        } else {
            dir[1] = pick(tx, "up", "top", "end", "all", "side", "texture");
            dir[0] = pick(tx, "down", "bottom", "end", "all", "side", "texture");
            dir[2] = pick(tx, "north", "front", "side", "all", "texture", "particle");
            dir[3] = pick(tx, "south", "side", "all", "texture", "particle");
            dir[4] = pick(tx, "west", "side", "all", "texture", "particle");
            dir[5] = pick(tx, "east", "side", "all", "texture", "particle");
        }
        String side = dir[3] != null ? dir[3] : dir[5] != null ? dir[5] : dir[4] != null ? dir[4] : dir[2];
        if (side == null) return false;
        String front = dir[2] != null && !dir[2].equals(side) ? dir[2] : null;
        String[] lay = { "", "", "", "" };
        java.util.Map<String, Object> om = over == null ? null : model(z, over);
        if (om != null) {
            java.util.Map<String, String> otx = textures(om);
            java.util.List<Object> oels = model_elements(z, om);
            if (oels != null) for (Object e : oels) {
                java.util.Map<String, Object> el = openhouse.Json.obj(e);
                if (el == null || cube(el)) continue;
                String[] od = new String[6];
                faces(el, otx, od);
                for (int d = 0; d < 6; d++) if (od[d] != null) { int f = d == 0 ? 1 : d == 1 ? 0 : 3; lay[f] = od[d]; }
            }
        }
        String[] base = { dir[1] != null ? dir[1] : side, dir[0] != null ? dir[0] : dir[1] != null ? dir[1] : side, side, front != null ? front : !lay[3].isEmpty() ? side : null };
        for (int f = 0; f < 4; f++) {
            if (base[f] == null) continue;
            String b = tok(z, ns, base[f], l);
            if (b.isEmpty()) continue;
            String o = lay[f].isEmpty() ? "" : tok(z, ns, lay[f], l);
            l.face[f] = o.isEmpty() ? b : b + "+" + o;
        }
        return !l.face[2].isEmpty();
    }
    static java.util.Map<String, Object> model(java.util.zip.ZipFile z, String entry) {
        if (entry == null) return null;
        try {
            java.util.zip.ZipEntry e = z.getEntry(entry);
            if (e == null) return null;
            java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream();
            try (java.io.InputStream in = z.getInputStream(e)) { byte[] buf = new byte[8192]; for (int n; (n = in.read(buf)) > 0; ) bo.write(buf, 0, n); }
            return openhouse.Json.obj(openhouse.Json.parse(new String(bo.toByteArray(), StandardCharsets.UTF_8)));
        } catch (Exception ex) { return null; }
    }

    static java.util.Map<String, String> textures(java.util.Map<String, Object> m) {
        java.util.Map<String, String> t = new java.util.LinkedHashMap<>();
        java.util.Map<String, Object> o = openhouse.Json.obj(m.get("textures"));
        if (o != null) for (java.util.Map.Entry<String, Object> e : o.entrySet()) if (openhouse.Json.str(e.getValue()) != null) t.put(e.getKey(), (String) e.getValue());
        for (java.util.Map.Entry<String, String> e : t.entrySet()) {
            String v = e.getValue();
            for (int hop = 0; v != null && v.startsWith("#") && hop < 4; hop++) v = t.get(v.substring(1));
            e.setValue(v == null || v.startsWith("#") ? null : v);
        }
        return t;
    }
    static String pick(java.util.Map<String, String> t, String... ks) { for (String k : ks) if (t.get(k) != null) return t.get(k); return null; }

    @SuppressWarnings("unchecked")
    static java.util.List<Object> model_elements(java.util.zip.ZipFile z, java.util.Map<String, Object> m) {
        for (int hop = 0; m != null && hop < 4; hop++) {
            if (m.get("elements") instanceof java.util.List) return (java.util.List<Object>) m.get("elements");
            String p = openhouse.Json.str(m.get("parent"));
            if (p == null || p.startsWith("minecraft:")) return null;
            int c = p.indexOf(':');
            m = model(z, "assets/" + (c < 0 ? "minecraft" : p.substring(0, c)) + "/models/" + p.substring(c + 1) + ".json");
        }
        return null;
    }
    static boolean cube(java.util.Map<String, Object> el) {
        double[] f = vec(el.get("from")), t = vec(el.get("to"));
        return f != null && t != null && f[0] <= 0 && f[1] <= 0 && f[2] <= 0 && t[0] >= 16 && t[1] >= 16 && t[2] >= 16;
    }
    static double[] vec(Object o) {
        if (!(o instanceof java.util.List) || ((java.util.List<?>) o).size() < 3) return null;
        double[] v = new double[3];
        for (int i = 0; i < 3; i++) { Object x = ((java.util.List<?>) o).get(i); if (!(x instanceof Number)) return null; v[i] = ((Number) x).doubleValue(); }
        return v;
    }
    static final java.util.List<String> DIRS = java.util.Arrays.asList("down", "up", "north", "south", "west", "east");
    static void faces(java.util.Map<String, Object> el, java.util.Map<String, String> tx, String[] dir) {
        java.util.Map<String, Object> fs = openhouse.Json.obj(el.get("faces"));
        if (fs == null) return;
        for (java.util.Map.Entry<String, Object> e : fs.entrySet()) {
            int d = DIRS.indexOf(e.getKey());
            java.util.Map<String, Object> f = openhouse.Json.obj(e.getValue());
            String t = f == null ? null : openhouse.Json.str(f.get("texture"));
            if (d < 0 || t == null) continue;
            if (t.startsWith("#")) t = tx.get(t.substring(1));
            if (t != null) dir[d] = t;
        }
    }

    static String tok(java.util.zip.ZipFile z, String ns, String v, Look l) {
        if (v == null) return "";
        String e = tex_entry(v, ns);
        if (z.getEntry(e) != null) {
            String id = id_of(e);
            if (!l.png.containsKey(id)) { byte[] p = tile16(z, e); if (p == null) return ""; l.png.put(id, p); }
            return "mod:" + id;
        }
        int c = v.indexOf(':');
        if (c >= 0 && v.substring(0, c).equals("minecraft")) return v.contains("/") ? v : "minecraft:block/" + v.substring(c + 1);
        return "";
    }

    static String id_of(String entry) {
        String r = entry.substring("assets/".length(), entry.length() - 4);
        int s = r.indexOf('/');
        return r.substring(0, s) + ":" + r.substring(s + 1).replaceFirst("^textures/", "");
    }

    static boolean look_front(java.util.zip.ZipFile z, String ns, String base, String name, Look l) {
        String dir = base + "textures/block/";
        String front = first(z, dir, name + "_front", name + "_face", name.replace("_idle", "_front"), name.replace("_active", "_front_active"));
        if (front == null) {
            java.util.List<String> all = new java.util.ArrayList<>();
            for (java.util.Enumeration<? extends java.util.zip.ZipEntry> en = z.entries(); en.hasMoreElements(); ) {
                String n = en.nextElement().getName();
                if (n.startsWith(dir) && n.endsWith(".png")) all.add(n);
            }
            front = best(all, dir, name, "front");
        }
        String[] p = by_name(z, base, name);
        if (front == null || p[0] == null || front.equals(p[0])) return false;
        String[] f = { p[1], p[2], p[0], front };
        for (int i = 0; i < 4; i++) l.face[i] = tok(z, ns, id_of(f[i]), l);
        return !l.face[2].isEmpty() && !l.face[3].isEmpty();
    }

    static boolean see_through(byte[] png) {
        try {
            java.awt.image.BufferedImage im = javax.imageio.ImageIO.read(new java.io.ByteArrayInputStream(png));
            if (im == null) return false;
            int clear = 0, n = im.getWidth() * im.getHeight();
            for (int y = 0; y < im.getHeight(); y++) for (int x = 0; x < im.getWidth(); x++) if ((im.getRGB(x, y) >>> 24) < 128) clear++;
            return clear * 100 > n * 85;
        } catch (Exception e) { return false; }
    }

    static final java.util.Set<String> HALF = new java.util.HashSet<>(java.util.Arrays.asList("top", "bottom", "up", "down", "upper", "lower"));
    static String see_through_pick(java.util.zip.ZipFile z, String base, String name) {
        String[] p = by_name(z, base, name);
        if (p[0] == null) return null;
        byte[] png = tile16(z, p[0]);
        if (png == null || !see_through(png)) return null;
        String dir = base + "textures/block/", pick = p[0];
        int ps = 99;
        java.util.List<String> words = new java.util.ArrayList<>();
        for (String w : name.toLowerCase(java.util.Locale.ROOT).split("[_/]")) if (w.length() >= 3 && !PLAIN.contains(w)) words.add(w);
        for (java.util.Enumeration<? extends java.util.zip.ZipEntry> en = z.entries(); en.hasMoreElements(); ) {
            String n = en.nextElement().getName();
            if (!n.startsWith(dir) || !n.endsWith(".png")) continue;
            String stem = n.substring(dir.length(), n.length() - 4).toLowerCase(java.util.Locale.ROOT);
            if (words.stream().noneMatch(stem::contains)) continue;
            byte[] q = tile16(z, n);
            if (q == null || !see_through(q)) continue;
            int sc = 0;
            for (String w : stem.split("[_/]")) if (HALF.contains(w)) sc += 10;
            sc += stem.length() / 8;
            if (sc < ps) { ps = sc; pick = n; }
        }
        return pick;
    }

    static String model_using(java.util.zip.ZipFile z, String base, String entry) {
        String dir = base + "models/block/", best = null;
        for (java.util.Enumeration<? extends java.util.zip.ZipEntry> en = z.entries(); en.hasMoreElements(); ) {
            String n = en.nextElement().getName();
            if (!n.startsWith(dir) || !n.endsWith(".json") || best != null && n.length() >= best.length()) continue;
            java.util.Map<String, Object> m = model(z, n);
            if (m == null) continue;
            String ns = base.substring(7, base.length() - 1);
            for (String v : textures(m).values()) if (v != null && tex_entry(v, ns).equals(entry)) { best = n; break; }
        }
        return best;
    }

    static String sibling(java.util.zip.ZipFile z, String m) {
        String stem = m.substring(0, m.length() - 5);
        for (int u; (u = stem.lastIndexOf('_')) > stem.lastIndexOf('/'); ) {
            stem = stem.substring(0, u);
            if (z.getEntry(stem + ".json") != null) return stem + ".json";
        }
        return null;
    }

    static boolean look_code(java.util.zip.ZipFile z, String over, Look l) {
        String id = id_of(over);
        java.util.Map<String, java.util.List<String>> cls = new java.util.LinkedHashMap<>();
        for (java.util.Enumeration<? extends java.util.zip.ZipEntry> en = z.entries(); en.hasMoreElements(); ) {
            java.util.zip.ZipEntry e = en.nextElement();
            if (!e.getName().endsWith(".class")) continue;
            try (java.io.InputStream in = z.getInputStream(e)) { java.util.List<String> s = class_strings(in); if (s != null) cls.put(e.getName(), s); } catch (Exception ignored) { }
        }
        for (java.util.Map.Entry<String, java.util.List<String>> c : cls.entrySet()) {
            java.util.List<String> s = c.getValue();
            if (!s.contains(id) || !s.contains("side")) continue;
            String me = c.getKey().substring(0, c.getKey().length() - 6), dir = folder(s);
            for (java.util.List<String> o : cls.values()) if (dir == null && o.contains(me)) dir = folder(o);
            if (dir == null) continue;
            String ns = id.substring(0, id.indexOf(':'));
            String side = tok(z, ns, dir + "side", l);
            if (side.isEmpty()) continue;
            String top = s.contains("top") ? tok(z, ns, dir + "top", l) : "", bottom = s.contains("bottom") ? tok(z, ns, dir + "bottom", l) : "";
            String front = s.contains("front") ? tok(z, ns, dir + "front", l) : "";
            l.face[0] = top.isEmpty() ? side : top;
            l.face[1] = !bottom.isEmpty() ? bottom : l.face[0];
            l.face[2] = side;
            l.face[3] = (front.isEmpty() ? side : front) + "+" + tok(z, ns, id, l);
            return true;
        }
        return false;
    }
    static String folder(java.util.List<String> s) {
        for (String x : s) if (x.endsWith("/") && x.matches("[a-z0-9_.-]+:block/[a-z0-9_/.-]+")) return x;
        return null;
    }

    static java.util.List<String> class_strings(java.io.InputStream in0) throws IOException {
        java.io.DataInputStream in = new java.io.DataInputStream(new java.io.BufferedInputStream(in0));
        if (in.readInt() != 0xCAFEBABE) return null;
        in.readInt();
        int n = in.readUnsignedShort();
        java.util.List<String> out = new java.util.ArrayList<>();
        for (int k = 1; k < n; k++) {
            int t = in.readUnsignedByte();
            switch (t) {
                case 1: out.add(in.readUTF()); break;
                case 7: case 8: case 16: case 19: case 20: in.skipBytes(2); break;
                case 15: in.skipBytes(3); break;
                case 3: case 4: case 9: case 10: case 11: case 12: case 17: case 18: in.skipBytes(4); break;
                case 5: case 6: in.skipBytes(8); k++; break;
                default: return out;
            }
        }
        return out;
    }

    static String[] from_model(java.util.zip.ZipFile z, String base, String ns, String name) throws IOException {
        String[] out = new String[3];
        java.util.zip.ZipEntry e = z.getEntry(base + "models/block/" + name + ".json");
        if (e == null) return out;

        java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream();
        try (java.io.InputStream in = z.getInputStream(e)) { byte[] buf = new byte[8192]; for (int n; (n = in.read(buf)) > 0; ) bo.write(buf, 0, n); }
        String js = new String(bo.toByteArray(), StandardCharsets.UTF_8);
        int t = js.indexOf("\"textures\"");
        if (t < 0) return out;
        int a = js.indexOf('{', t), b = a < 0 ? -1 : js.indexOf('}', a);
        if (a < 0 || b < 0) return out;
        java.util.Map<String, String> m = new java.util.LinkedHashMap<>();
        java.util.regex.Matcher mm = java.util.regex.Pattern.compile("\"([^\"]+)\"\\s*:\\s*\"([^\"]+)\"").matcher(js.substring(a, b));
        while (mm.find()) m.put(mm.group(1), mm.group(2));
        String[][] want = { { "side", "all", "texture", "particle", "end" }, { "top", "end", "all", "side", "texture" }, { "bottom", "end", "all", "side", "texture" } };
        for (int f = 0; f < 3; f++) {
            for (String k : want[f]) {
                String v = m.get(k);
                for (int hop = 0; v != null && v.startsWith("#") && hop < 4; hop++) v = m.get(v.substring(1));
                if (v == null) continue;
                String p = tex_entry(v, ns);
                if (z.getEntry(p) != null) { out[f] = p; break; }
            }
        }
        if (out[0] == null) { for (String v : m.values()) { if (v.startsWith("#")) continue; String p = tex_entry(v, ns); if (z.getEntry(p) != null) { out[0] = p; break; } } }
        if (out[1] == null) out[1] = out[0];
        if (out[2] == null) out[2] = out[1];
        return out;
    }

    static String tex_entry(String v, String ns) {
        int c = v.indexOf(':');
        String n = c < 0 ? ns : v.substring(0, c), p = c < 0 ? v : v.substring(c + 1);
        if (!p.contains("/")) p = "block/" + p;
        return "assets/" + n + "/textures/" + p + ".png";
    }
    static String[] by_name(java.util.zip.ZipFile z, String base, String name) {
        String dir = base + "textures/block/";
        String[] out = new String[3];
        String side = first(z, dir, name + "_side", name, name + "_front", name + "_all");
        String top = first(z, dir, name + "_top", name + "_end", name + "_up");
        String bottom = first(z, dir, name + "_bottom", name + "_down", name + "_end");
        if (side == null) {

            java.util.List<String> all = new java.util.ArrayList<>();
            for (java.util.Enumeration<? extends java.util.zip.ZipEntry> en = z.entries(); en.hasMoreElements(); ) {
                String n = en.nextElement().getName();
                if (n.startsWith(dir) && n.endsWith(".png")) all.add(n);
            }
            String any = best(all, dir, name, null);
            side = best(all, dir, name, "side");
            if (side == null) side = any;
            if (top == null) top = best(all, dir, name, "top");
            if (bottom == null) bottom = best(all, dir, name, "bottom");
        }
        out[0] = side;
        out[1] = top != null ? top : side;
        out[2] = bottom != null ? bottom : out[1];
        return out;
    }
    static final java.util.Set<String> PLAIN = new java.util.HashSet<>(java.util.Arrays.asList("block", "blocks", "side", "top", "bottom", "front", "back", "end", "all", "idle", "active", "overlay"));

    static String best(java.util.List<String> all, String dir, String name, String face) {
        String nm = name.toLowerCase(java.util.Locale.ROOT);
        String[] words = nm.split("[_/]");
        String best = null;
        int bs = 0;
        for (String n : all) {
            String stem = n.substring(dir.length(), n.length() - 4).toLowerCase(java.util.Locale.ROOT);
            if (face != null && !stem.contains(face)) continue;
            int sc = 0;
            for (String w : stem.split("[_/]")) if (w.length() >= 3 && nm.contains(w)) sc += PLAIN.contains(w) ? 1 : 10;
            for (String w : words) if (w.length() >= 3 && !PLAIN.contains(w) && stem.contains(w)) sc += 5;
            if (stem.contains("overlay")) sc -= 6;
            if (nm.contains("idle") && stem.contains("active") || nm.contains("active") && stem.contains("idle")) sc -= 4;
            if (sc > bs || sc == bs && sc > 0 && best != null && n.length() < best.length()) { bs = sc; best = n; }
        }
        return bs >= 10 ? best : null;
    }
    static String first(java.util.zip.ZipFile z, String dir, String... names) {
        for (String n : names) if (z.getEntry(dir + n + ".png") != null) return dir + n + ".png";
        return null;
    }

    static byte[] tile16(java.util.zip.ZipFile z, String entry) {
        try {
            java.awt.image.BufferedImage im = javax.imageio.ImageIO.read(z.getInputStream(z.getEntry(entry)));
            if (im == null) return null;
            int w = im.getWidth(), h = Math.min(im.getHeight(), w);
            java.awt.image.BufferedImage o = new java.awt.image.BufferedImage(16, 16, java.awt.image.BufferedImage.TYPE_INT_ARGB);
            for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) o.setRGB(x, y, im.getRGB(x * w / 16, y * h / 16));
            ByteArrayOutputStream b = new ByteArrayOutputStream();
            javax.imageio.ImageIO.write(o, "png", b);
            return b.toByteArray();
        } catch (Exception e) { return null; }
    }

    static final String[] SLOT_KEY = new String[BetaKeys.KEY.length];

    static final int[] EXTRA_BACK = new int[BetaKeys.KEY.length];
    static {
        for (int id = 1; id < SLOT_KEY.length; id++) {
            if (BetaKeys.KEY[id] == null) continue;
            if (id < BetaTables.B71.length && BetaTables.B71[id] >= 0) {
                int[] b = blk_to(id, 0);
                if (blk_from(b[0], b[1])[0] == id) continue;
            }
            SLOT_KEY[id] = BetaKeys.KEY[id];
        }
        for (int id : BetaKeys.EXTRA) {
            int t = id < Bridge.B87.length && Bridge.B87[id] >= 0 ? Bridge.B87[id] : id;
            int keep = t == id ? 1 : Bridge.B87_KEEP[id];
            t = openhouse.Bta.fit(P71, t);
            EXTRA_BACK[id] = t << 1 | keep;
        }
    }

    static int wtype(int dim) {
        String k = dim == -1 ? "nether.default" : "overworld.default";
        for (int i = 0; i < Bridge.W72.length; i++) if (Bridge.W72[i].equals(k)) return i;
        return 0;
    }

    static final int D = 64;
    static final java.util.Set<Integer> CLIENT_NEVER = new java.util.HashSet<>(java.util.Arrays.asList(7, 14, 15, 16, 19, 27, 102)),
        SERVER_NEVER = new java.util.HashSet<>(java.util.Arrays.asList(4, 5, 6, 8, 17, 20, 21, 22, 23, 24, 25, 28, 29, 30, 31, 32, 33, 34, 38, 39, 40, 50, 51, 52, 53, 54, 60, 61, 70, 71, 100, 103, 104, 105, 131, 200));
    static final java.util.Set<Integer> BETA_OBJECTS = new java.util.HashSet<>(java.util.Arrays.asList(1, 10, 11, 12, 50, 60, 61, 62, 63, 70, 71, 90));

    static int[] blk_to(int id, int meta) {
        if (id <= 0) return new int[] { 0, 0 };
        int r = id < BetaTables.B71.length ? BetaTables.B71[id] : -1;
        if (r < 0) { if (UNKNOWN.add(id)) System.out.println("[openhouse] Beta bridge: no Beta block for 7.1 block " + id); return new int[] { 1, 0 }; }
        int bid = r >>> 8, rule = r & 0xFF, m;
        if (System.getenv("OPENHOUSE_BETADEBUG") != null && (bid == 5 || bid == 53 || bid == 67 || bid == 44) && UNKNOWN.add(-id)) System.out.println("[openhouse] Beta bridge: 7.1 block " + id + " -> " + bid);
        switch (rule) {
            case BetaTables.KEEP: m = meta & 15; break;
            case BetaTables.KEEP7: m = meta & 7; break;
            case BetaTables.STAIRS: m = meta & 3; break;
            case BetaTables.DOOR: m = meta & 7; break;
            case BetaTables.DOOR_TOP: m = (meta & 7) | 8; break;
            default: m = rule;
        }

        if (bid == 17 && id >= 280 && id <= 285) m = m & 3 | (meta & 3) << 2;
        return new int[] { bid, m };
    }
    static final java.util.Set<Integer> UNKNOWN = java.util.Collections.synchronizedSet(new java.util.HashSet<>());

    static int[] blk_from(int id, int meta) {
        switch (id) {
            case 0: return new int[] { 0, 0 };
            case 17: { int t = meta & 3; return new int[] { t == 1 ? 281 : t == 2 ? 282 : 280, meta >> 2 & 3 }; }
            case 18: return new int[] { meta % 4 == 1 ? 292 : meta % 4 == 2 ? 293 : 290, 0 };
            case 6: return new int[] { (meta & 3) == 1 ? 312 : (meta & 3) == 2 ? 313 : 310, 0 };
            case 31: return new int[] { meta == 2 ? 321 : meta == 0 ? 322 : 320, 0 };
            case 43: return new int[] { meta == 1 ? 30 : meta == 2 ? 50 : meta == 3 ? 10 : 1, 0 };
            case 44: return new int[] { meta == 1 ? 142 : meta == 2 ? 140 : meta == 3 ? 141 : 143, 0 };
            case 64: return new int[] { (meta & 8) != 0 ? 591 : 590, meta & 7 };
            case 71: return new int[] { (meta & 8) != 0 ? 593 : 592, meta & 7 };
        }
        int r = id < BetaTables.BETA_B.length ? BetaTables.BETA_B[id] : -1;
        return r < 0 ? new int[] { 1, 0 } : new int[] { r, meta };
    }

    static int[] item_to(int id, int dmg) {
        if (id < 16384) { int[] b = blk_to(id, dmg); return new int[] { b[0] == 0 ? 1 : b[0], b[1] }; }
        int b = id < BetaTables.I71.length ? BetaTables.I71[id] : -1;
        if (b < 0) return new int[] { 280, 0 };
        return new int[] { b, b >= 256 && id - 16128 == b ? dmg : 0 };
    }
    static int[] item_from(int id, int dmg) {
        if (id < 256) return blk_from(id, dmg);
        if (id >= 2256) return new int[] { id == 2257 ? 18385 : 18384, 0 };
        return new int[] { id + 16128, dmg };
    }

    static final String BTA_CODES = "0123456789abcdefklmnor", BETA_OF = "f6dbead8735962c0     f";
    static String colours(String s) {
        if (s.indexOf('§') < 0) return s;
        StringBuilder b = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c != '§' || i + 1 >= s.length()) { b.append(c); continue; }
            int k = BTA_CODES.indexOf(Character.toLowerCase(s.charAt(++i)));
            char to = k >= 0 ? BETA_OF.charAt(k) : ' ';
            if (to != ' ') b.append('§').append(to);
        }
        return b.toString();
    }

    volatile javax.crypto.SecretKey aes;
    volatile String cli_pub;
    void aes_from(String rsa_b64) {
        try {
            javax.crypto.Cipher c = javax.crypto.Cipher.getInstance("RSA");
            c.init(javax.crypto.Cipher.DECRYPT_MODE, keys.getPrivate());
            String k = new String(c.doFinal(java.util.Base64.getDecoder().decode(rsa_b64)), StandardCharsets.UTF_8);
            aes = new javax.crypto.spec.SecretKeySpec(java.util.Base64.getDecoder().decode(k), "AES");
        } catch (Exception e) { log.accept("Beta bridge: no chat key (" + e + ")"); }
    }
    String aes_dec(String b64) {
        try {
            javax.crypto.Cipher c = javax.crypto.Cipher.getInstance("AES");
            c.init(javax.crypto.Cipher.DECRYPT_MODE, aes);
            return new String(c.doFinal(java.util.Base64.getDecoder().decode(b64)), StandardCharsets.UTF_8);
        } catch (Exception e) { return b64; }
    }

    synchronized String public_key() {
        try {
            if (keys == null) { java.security.KeyPairGenerator g = java.security.KeyPairGenerator.getInstance("RSA"); g.initialize(2048); keys = g.generateKeyPair(); }
            return java.util.Base64.getEncoder().encodeToString(keys.getPublic().getEncoded());
        } catch (Exception e) { return ""; }
    }

    static String rd16(DataInputStream in, int max) throws IOException {
        int n = in.readShort();
        if (n < 0 || n > max) throw new IOException("Beta bridge: text " + n + " long");
        char[] c = new char[n];
        for (int i = 0; i < n; i++) c[i] = in.readChar();
        return new String(c);
    }
    static void wr16(DataOutputStream o, String s) throws IOException { o.writeShort(s.length()); o.writeChars(s); }
    static String rd8(DataInputStream in, int max) throws IOException {
        int n = in.readShort();
        if (n < 0 || n > max * 4) throw new IOException("Beta bridge: text " + n + " long");
        byte[] b = new byte[n];
        in.readFully(b);
        return new String(b, StandardCharsets.UTF_8);
    }
    static void wr8(DataOutputStream o, String s) throws IOException { byte[] b = s.getBytes(StandardCharsets.UTF_8); o.writeShort(b.length); o.write(b); }
    static String cut(String s, int max) { return s.length() <= max ? s : s.substring(0, max); }

    static byte[] inflate(byte[] z, int guess) throws IOException {
        Inflater f = new Inflater();
        f.setInput(z);
        ByteArrayOutputStream b = new ByteArrayOutputStream(Math.max(1024, guess));
        byte[] t = new byte[16384];
        try {
            while (!f.finished()) {
                int n = f.inflate(t);
                if (n == 0 && (f.needsInput() || f.needsDictionary())) break;
                b.write(t, 0, n);
            }
        } catch (DataFormatException e) { throw new IOException("Beta bridge: bad chunk"); }
        finally { f.end(); }
        return b.toByteArray();
    }
    static byte[] deflate(byte[] d) {
        Deflater f = new Deflater(-1);
        f.setInput(d);
        f.finish();
        ByteArrayOutputStream b = new ByteArrayOutputStream(d.length / 2 + 64);
        byte[] t = new byte[16384];
        while (!f.finished()) b.write(t, 0, f.deflate(t));
        f.end();
        return b.toByteArray();
    }
}
