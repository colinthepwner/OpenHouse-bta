package openhouse.mod;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.BitSet;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

final class ClientCut {
    private ClientCut() { }

    static final int BAD = 1, OURS = 2, IFACE = 4, GAME_CLASS = 8;

    static volatile File GAME;
    private static ZipFile game_zip;
    private static File game_of;

    static synchronized byte[] game(String n) {
        try {
            File f = GAME;
            if (f == null) { try (java.io.InputStream in = ClientCut.class.getClassLoader().getResourceAsStream(n + ".class")) { return in == null ? null : in.readAllBytes(); } }
            if (!f.equals(game_of)) { if (game_zip != null) game_zip.close(); game_zip = null; game_of = f; game_zip = new ZipFile(f); }
            return game_zip == null ? null : ClientCode.bytes(game_zip, n + ".class");
        } catch (IOException | RuntimeException x) { return null; }
    }

    static final class Look {
        final ZipFile z;
        final Map<String, Integer> memo = new HashMap<>();
        Look(ZipFile z) { this.z = z; }

        int of(String n) throws IOException {
            if (n == null) return 0;
            if (n.startsWith("[")) { int l = n.indexOf('L'); return l < 0 ? 0 : of(n.substring(l + 1, n.length() - 1)) & BAD; }
            if (n.startsWith(ServerCopy.CLIENT)) return BAD;
            if (n.startsWith("java/")) return 0;
            Integer k = memo.get(n);
            if (k != null) return k;
            memo.put(n, 0);
            boolean theirs = n.startsWith("net/minecraft/");
            byte[] b = theirs ? game(n) : ClientCode.bytes(z, n + ".class");
            ClientCode.Pool p = b == null ? null : ClientCode.pool(b);
            int r = 0;
            if (p != null && theirs) r = GAME_CLASS | ((ClientCode.u2(b, p.body) & 0x0200) != 0 ? IFACE : 0);
            else if (p != null) {
                int i = p.body;
                r = OURS | ((ClientCode.u2(b, i) & 0x0200) != 0 ? IFACE : 0);
                boolean bad = ClientCode.isClientOnly(p, b) || (of(ClientCode.className(p, ClientCode.u2(b, i + 4))) & BAD) != 0;
                for (int j = 0, c = ClientCode.u2(b, i + 6); j < c && !bad; j++) bad = (of(ClientCode.className(p, ClientCode.u2(b, i + 8 + 2 * j))) & BAD) != 0;
                if (bad) r |= BAD;
            }
            memo.put(n, r);
            return r;
        }
        boolean bad(String n) throws IOException { return (of(n) & BAD) != 0; }

        boolean clash(String made, String want) throws IOException {
            if (made == null || want == null || made.length() < 2 || made.equals(want) || want.equals("java/lang/Object")) return false;
            int w = of(want);
            return (w & BAD) != 0 || (w & (OURS | GAME_CLASS)) != 0 && (w & IFACE) == 0 && bad(made);
        }
        boolean desc(String d) throws IOException {
            for (int i = d == null ? -1 : d.indexOf('L'); i >= 0; ) {
                int e = d.indexOf(';', i);
                if (e < 0) return false;
                if (bad(d.substring(i + 1, e))) return true;
                i = d.indexOf('L', e);
            }
            return false;
        }
    }

    static final class Code {
        String name, desc;
        int at, len, locals, access;
        int[] traps;
    }

    static List<Code> codes(ClientCode.Pool p, byte[] b) {
        List<Code> out = new ArrayList<>();
        ServerCopy.methods(p, b, (name, desc, acc, at) -> {
            int ac = ClientCode.u2(b, at), i = at + 2;
            if (loader_drops(p, b, at)) return false;
            for (int j = 0; j < ac; j++) {
                if ("Code".equals(p.utf8[ClientCode.u2(b, i)])) {
                    Code c = new Code();
                    c.name = name; c.desc = desc; c.access = acc;
                    c.locals = ClientCode.u2(b, i + 8); c.len = (int) ClientCode.u4(b, i + 10); c.at = i + 14;
                    int t = c.at + c.len, n = ClientCode.u2(b, t);
                    c.traps = new int[n * 3];
                    for (int k = 0; k < n; k++) for (int m = 0; m < 3; m++) c.traps[k * 3 + m] = ClientCode.u2(b, t + 2 + k * 8 + m * 2);
                    out.add(c);
                }
                i += 6 + (int) ClientCode.u4(b, i + 2);
            }
            return false;
        });
        return out;
    }

    static boolean loader_drops(ClientCode.Pool p, byte[] b, int at) {
        int ac = ClientCode.u2(b, at), i = at + 2;
        ClientCode.Ann a = new ClientCode.Ann();
        for (int j = 0; j < ac; j++) {
            String n = p.utf8[ClientCode.u2(b, i)];
            if ("RuntimeInvisibleAnnotations".equals(n) || "RuntimeVisibleAnnotations".equals(n))
                for (int q = i + 8, c = ClientCode.u2(b, i + 6); c > 0 && q >= 0; c--) q = ClientCode.annotation(p, b, q, a);
            i += 6 + (int) ClientCode.u4(b, i + 2);
        }
        return a.clientOnly;
    }

    static final class Walk {
        int[] depth;
        final BitSet wrong = new BitSet();
        final BitSet target = new BitSet(), raw = new BitSet();
    }

    static final class Broke extends RuntimeException { Broke(String s) { super(s, null, false, false); } }

    static String plain(int op) {
        if (op == 0) return "0";
        if (op >= 0x02 && op <= 0x08 || op == 0x10 || op == 0x11 || op >= 0x0b && op <= 0x0d) return "0I";
        if (op == 0x09 || op == 0x0a || op == 0x0e || op == 0x0f || op == 0x14) return "0JJ";
        if (op == 0x2f || op == 0x31) return "2JJ";
        if (op >= 0x2e && op <= 0x35 && op != 0x32) return "2I";
        if (op == 0x50 || op == 0x52) return "4";
        if (op >= 0x4f && op <= 0x56) return "3";
        if (op >= 0x60 && op <= 0x73) return (op & 1) == 0 ? "2I" : "4JJ";
        if (op >= 0x74 && op <= 0x77) return (op & 1) == 0 ? "1I" : "2JJ";
        if (op >= 0x78 && op <= 0x7d) return (op & 1) == 0 ? "2I" : "3JJ";
        if (op >= 0x7e && op <= 0x83) return (op & 1) == 0 ? "2I" : "4JJ";
        switch (op) {
            case 0x85: case 0x87: case 0x8c: case 0x8d: return "1JJ";
            case 0x86: case 0x8b: case 0x91: case 0x92: case 0x93: return "1I";
            case 0x88: case 0x89: case 0x8e: case 0x90: return "2I";
            case 0x8a: case 0x8f: return "2JJ";
            case 0x94: case 0x97: case 0x98: return "4I";
            case 0x95: case 0x96: return "2I";
            default: return null;
        }
    }

    static List<String> args(String d) {
        List<String> out = new ArrayList<>();
        for (int i = 1; d.charAt(i) != ')'; ) {
            int s = i;
            while (d.charAt(i) == '[') i++;
            i = d.charAt(i) == 'L' ? d.indexOf(';', i) + 1 : i + 1;
            out.add(d.substring(s, i));
        }
        return out;
    }
    static boolean wide(String d) { return d.equals("J") || d.equals("D"); }

    static String kind(String d) {
        char c = d.charAt(0);
        return c == 'L' ? d.substring(1, d.length() - 1) : c == '[' ? d : wide(d) ? "J" : "I";
    }

    static final class Stack {
        final List<String> s;
        final String[] loc;
        Stack(List<String> s, String[] loc) { this.s = new ArrayList<>(s); this.loc = loc.clone(); }
        String pop() { if (s.isEmpty()) throw new Broke("empty"); return s.remove(s.size() - 1); }
        void pop(int n) { while (n-- > 0) pop(); }
        void push(String t) { s.add(t); }
        void desc(String d) { if (d.equals("V")) return; push(kind(d)); if (wide(d)) push("J"); }
        String desc_off(String d) { if (wide(d)) pop(); return pop(); }
        void put(int i, String t) { if (i < loc.length) loc[i] = t; }
        String at(int i) { return i < loc.length ? loc[i] : null; }
    }

    static Walk walk(ClientCode.Pool p, byte[] b, Code m, String cls, Look k) throws IOException {
        byte[] c = Arrays.copyOfRange(b, m.at, m.at + m.len);
        Walk w = new Walk();
        w.depth = new int[m.len + 1];
        Arrays.fill(w.depth, -1);
        Map<Integer, Stack> in = new HashMap<>();
        String[] loc = new String[m.locals];
        int n = 0;
        boolean ctor = m.name.equals("<init>");
        if ((m.access & 0x0008) == 0) loc[n++] = ctor ? "!" : cls;
        for (String a : args(m.desc)) { if (n < loc.length) loc[n] = kind(a); n += wide(a) ? 2 : 1; }
        for (int i = 0; i < m.traps.length; i += 3) w.target.set(m.traps[i + 2]);
        Stack st = new Stack(new ArrayList<>(), loc);
        String ret = m.desc.substring(m.desc.indexOf(')') + 1);
        for (int i = 0; i < c.length; ) {
            int op = c[i] & 0xFF, len = ServerCopy.op_len(c, i);
            if (len <= 0 || i + len > c.length) throw new Broke("length");
            Stack j = in.get(i);
            if (j != null && st != null) join(st, j, w, i, k);
            else if (j != null) st = j;
            else if (st == null) {

                if (!w.target.get(i)) { i += len; continue; }
                st = new Stack(new ArrayList<>(), new String[m.locals]);
                st.push(null);
            }
            w.depth[i] = st.s.size();
            if (st.s.contains("!")) w.raw.set(i);
            boolean on = step(p, c, i, op, st, w, k, ret, cls);
            int[] to = jumps(c, i, op);
            for (int t : to) {
                w.target.set(t);
                if (t <= i) continue;
                Stack o = in.get(t);
                if (o == null) in.put(t, new Stack(st.s, st.loc));
                else join(o, st, w, t, k);
            }
            if (!on) st = null;
            i += len;
        }
        return w;
    }

    static void join(Stack a, Stack b, Walk w, int at, Look k) throws IOException {
        if (a.s.size() != b.s.size()) throw new Broke("join");
        for (int i = 0; i < a.s.size(); i++) {
            String x = a.s.get(i), y = b.s.get(i);
            if (x == null || y == null || x.equals(y)) { if (x == null || y == null) a.s.set(i, null); continue; }

            if (k.bad(x) || k.bad(y)) w.wrong.set(at);
            a.s.set(i, null);
        }
        for (int i = 0; i < a.loc.length; i++) if (a.loc[i] != null && !a.loc[i].equals(b.loc[i])) a.loc[i] = null;
    }

    static int[] jumps(byte[] c, int i, int op) {
        if (op >= 0x99 && op <= 0xa7 || op == 0xc6 || op == 0xc7) return new int[] { i + (short) ClientCode.u2(c, i + 1) };
        if (op == 0xc8) return new int[] { i + (int) ClientCode.u4(c, i + 1) };
        if (op != 0xaa && op != 0xab) return new int[0];
        int q = (i + 4) & ~3, cnt = op == 0xaa ? (int) ClientCode.u4(c, q + 8) - (int) ClientCode.u4(c, q + 4) + 1 : (int) ClientCode.u4(c, q + 4);
        int[] out = new int[cnt + 1];
        out[0] = i + (int) ClientCode.u4(c, q);
        for (int x = 0; x < cnt; x++) out[x + 1] = i + (int) ClientCode.u4(c, op == 0xaa ? q + 12 + 4 * x : q + 12 + 8 * x);
        return out;
    }

    static final String KINDS = "IJIJA";

    static boolean step(ClientCode.Pool p, byte[] c, int i, int op, Stack st, Walk w, Look k, String ret, String cls) throws IOException {
        int idx = 0;
        if (op == 0xc4) {
            op = c[i + 1] & 0xFF;
            if (op == 0x84) return true;
            idx = ClientCode.u2(c, i + 2);
        } else if (op >= 0x15 && op <= 0x19 || op >= 0x36 && op <= 0x3a) idx = c[i + 1] & 0xFF;
        String s = plain(op);
        if (s != null) {
            st.pop(s.charAt(0) - '0');
            for (int x = 1; x < s.length(); x++) st.push(String.valueOf(s.charAt(x)));
            return true;
        }
        if (op >= 0x1a && op <= 0x2d) { idx = (op - 0x1a) & 3; op = 0x15 + ((op - 0x1a) >> 2); }
        if (op >= 0x3b && op <= 0x4e) { idx = (op - 0x3b) & 3; op = 0x36 + ((op - 0x3b) >> 2); }
        if (op >= 0x15 && op <= 0x19) {
            char t = KINDS.charAt(op - 0x15);
            st.push(t == 'A' ? st.at(idx) : String.valueOf(t));
            if (t == 'J') st.push("J");
            return true;
        }
        if (op >= 0x36 && op <= 0x3a) {
            char t = KINDS.charAt(op - 0x36);
            String v = st.pop();
            if (t == 'J') st.pop();
            st.put(idx, t == 'A' ? v : String.valueOf(t));
            return true;
        }
        int ref = op == 0x12 ? c[i + 1] & 0xFF : op == 0x13 || op >= 0xb2 && op <= 0xbd && op != 0xbc || op == 0xc0 || op == 0xc1 || op == 0xc5 ? ClientCode.u2(c, i + 1) : 0;
        String x, y, z, u;
        switch (op) {
            case 0x01: case 0x12: case 0x13: st.push(null); return true;
            case 0x32: {
                st.pop();
                String a = st.pop();
                st.push(a != null && a.startsWith("[") && a.length() > 2 ? kind(a.substring(1)) : null);
                return true;
            }
            case 0x57: st.pop(); return true;
            case 0x58: st.pop(2); return true;
            case 0x59: x = st.pop(); st.push(x); st.push(x); return true;
            case 0x5a: x = st.pop(); y = st.pop(); st.push(x); st.push(y); st.push(x); return true;
            case 0x5b: x = st.pop(); y = st.pop(); z = st.pop(); st.push(x); st.push(z); st.push(y); st.push(x); return true;
            case 0x5c: x = st.pop(); y = st.pop(); st.push(y); st.push(x); st.push(y); st.push(x); return true;
            case 0x5d: x = st.pop(); y = st.pop(); z = st.pop(); st.push(y); st.push(x); st.push(z); st.push(y); st.push(x); return true;
            case 0x5e: x = st.pop(); y = st.pop(); z = st.pop(); u = st.pop(); st.push(y); st.push(x); st.push(u); st.push(z); st.push(y); st.push(x); return true;
            case 0x5f: x = st.pop(); y = st.pop(); st.push(x); st.push(y); return true;
            case 0x84: return true;
            case 0x99: case 0x9a: case 0x9b: case 0x9c: case 0x9d: case 0x9e: case 0xc6: case 0xc7: case 0xc2: case 0xc3: st.pop(); return true;
            case 0x9f: case 0xa0: case 0xa1: case 0xa2: case 0xa3: case 0xa4: case 0xa5: case 0xa6: st.pop(2); return true;
            case 0xa7: case 0xc8: return false;
            case 0xaa: case 0xab: st.pop(); return false;
            case 0xac: case 0xad: case 0xae: case 0xaf: case 0xb1: case 0xbf: return false;
            case 0xb0: if (k.clash(st.pop(), kind(ret))) w.wrong.set(i); return false;
            case 0xb2: case 0xb3: case 0xb4: case 0xb5: {
                String d = ServerCopy.member_desc(p, ref), o = ClientCode.className(p, ref);
                if (d == null) throw new Broke("field");
                if ((op & 1) == 1 && k.clash(st.desc_off(d), kind(d))) w.wrong.set(i);
                if (op >= 0xb4) { x = st.pop(); if (!"!".equals(x) && k.clash(x, o)) w.wrong.set(i); }
                if ((op & 1) == 0) st.desc(d);
                return true;
            }
            case 0xb6: case 0xb7: case 0xb8: case 0xb9: case 0xba: {
                String d = op == 0xba ? indy_desc(p, ref) : ServerCopy.member_desc(p, ref), o = op == 0xba ? null : ClientCode.className(p, ref);
                if (d == null) throw new Broke("call");
                List<String> a = args(d);
                for (int q = a.size() - 1; q >= 0; q--) if (k.clash(st.desc_off(a.get(q)), kind(a.get(q)))) w.wrong.set(i);
                if (op != 0xb8 && op != 0xba) {
                    x = st.pop();
                    if ("!".equals(x)) { st.s.replaceAll(v -> "!".equals(v) ? cls : v); for (int q = 0; q < st.loc.length; q++) if ("!".equals(st.loc[q])) st.loc[q] = cls; }
                    else if (op != 0xb7 && k.clash(x, o)) w.wrong.set(i);
                }
                st.desc(d.substring(d.indexOf(')') + 1));
                return true;
            }
            case 0xbb: st.push(ClientCode.className(p, ref)); return true;
            case 0xbc: st.pop(); st.push("[I"); return true;
            case 0xbd: { st.pop(); String o = ClientCode.className(p, ref); st.push(o == null ? null : o.startsWith("[") ? "[" + o : "[L" + o + ";"); return true; }
            case 0xbe: case 0xc1: st.pop(); st.push("I"); return true;
            case 0xc0: st.pop(); st.push(ClientCode.className(p, ref)); return true;
            case 0xc5: st.pop(c[i + 3] & 0xFF); st.push(ClientCode.className(p, ref)); return true;
            default: throw new Broke("op " + op);
        }
    }

    static String indy_desc(ClientCode.Pool p, int idx) {
        if (idx <= 0 || idx >= p.tag.length || p.tag[idx] != 18) return null;
        int d = p.b2[p.b2[idx]];
        return d > 0 && d < p.utf8.length ? p.utf8[d] : null;
    }

    static boolean dies(ClientCode.Pool p, byte[] b, int at, int boots, Look k) throws IOException {
        int op = b[at] & 0xFF;
        if (!(op == 0x12 || op == 0x13 || op >= 0xb2 && op <= 0xbb || op == 0xbd || op == 0xc0 || op == 0xc1 || op == 0xc5)) return false;
        int idx = op == 0x12 ? b[at + 1] & 0xFF : ClientCode.u2(b, at + 1);
        if (op != 0xba) return k.bad(ClientCode.className(p, idx));
        if (k.desc(indy_desc(p, idx))) return true;

        if (boots < 0) return false;
        int i = boots + 2;
        for (int q = p.a[idx]; q > 0; q--) i += 4 + 2 * ClientCode.u2(b, i + 2);
        for (int q = 0, n = ClientCode.u2(b, i + 2); q < n; q++) {
            int a = ClientCode.u2(b, i + 4 + 2 * q);
            if (p.tag[a] == 16 && k.desc(p.utf8[p.a[a]])) return true;
            if (p.tag[a] == 15 && (k.desc(ServerCopy.member_desc(p, p.a[a])) || k.bad(ClientCode.className(p, p.a[a])))) return true;
        }
        return false;
    }

    static int boots(ClientCode.Pool p, byte[] b) {
        int i = p.body + 6;
        i += 2 + 2 * ClientCode.u2(b, i);
        for (int pass = 0; pass < 2; pass++) {
            int cnt = ClientCode.u2(b, i);
            i += 2;
            for (; cnt > 0; cnt--) { int ac = ClientCode.u2(b, i + 6); i += 8; for (; ac > 0; ac--) i += 6 + (int) ClientCode.u4(b, i + 2); }
        }
        int ac = ClientCode.u2(b, i);
        i += 2;
        for (; ac > 0; ac--) {
            if ("BootstrapMethods".equals(p.utf8[ClientCode.u2(b, i)])) return i + 6;
            i += 6 + (int) ClientCode.u4(b, i + 2);
        }
        return -1;
    }

    static boolean cut(ClientCode.Pool p, byte[] b, Code m, String cls, Look k, boolean all) throws IOException {
        byte[] was = Arrays.copyOfRange(b, m.at, m.at + m.len);
        try {
            int boots = boots(p, b), got = 0;
            Walk w = walk(p, b, m, cls, k);
            boolean left = false;
            byte[] c = was;
            for (int i = 0; i < m.len; i += ServerCopy.op_len(c, i)) {
                if (w.depth[i] < 0 || !w.wrong.get(i) && !dies(p, b, m.at + i, boots, k)) continue;
                int e = statement(b, m, w, i);
                if (e < 0) { left = true; continue; }
                got++;
                c = Arrays.copyOfRange(b, m.at, m.at + m.len);
                w = walk(p, b, m, cls, k);
            }
            if (got > 0 && w.wrong.isEmpty() && !(all && left)) return true;
        } catch (Broke | IndexOutOfBoundsException x) { }
        System.arraycopy(was, 0, b, m.at, m.len);
        return false;
    }

    static int statement(byte[] b, Code m, Walk w, int i) {
        byte[] c = Arrays.copyOfRange(b, m.at, m.at + m.len);
        int s = i, e;
        while (w.depth[s] != 0) {
            if (w.target.get(s)) return -1;
            do { if (--s < 0) return -1; } while (w.depth[s] < 0);
        }
        java.io.ByteArrayOutputStream keep = new java.io.ByteArrayOutputStream();
        e = s;
        do {
            int op = c[e] & 0xFF, at = e, len = ServerCopy.op_len(c, e);
            if (at != s && w.target.get(at) || w.raw.get(at) || op >= 0x99 && op <= 0xb1 || op == 0xbf || op >= 0xc6 && op <= 0xc9 || op == 0xc2 || op == 0xc3 || op == 0x84) return -1;
            boolean wd = op == 0xc4;
            if (wd) op = c[at + 1] & 0xFF;
            if (wd && op == 0x84) return -1;

            int t = op >= 0x36 && op <= 0x3a ? op - 0x36 : op >= 0x3b && op <= 0x4e ? (op - 0x3b) >> 2 : -1;
            if (t >= 0) {
                if (t == 4 && read_later(c, at + len, slot(c, at))) return -1;
                keep.write(new byte[] { 0x03, 0x09, 0x0b, 0x0e, 0x01 }[t]);
                keep.write(c, at, len);
            }
            e = at + len;
            if (e >= c.length) return -1;
        } while (e <= i || w.depth[e] != 0);
        byte[] kb = keep.toByteArray();
        if (kb.length > e - s) return -1;
        Arrays.fill(b, m.at + s, m.at + e, (byte) 0);
        System.arraycopy(kb, 0, b, m.at + e - kb.length, kb.length);
        return e;
    }

    static int slot(byte[] c, int i) {
        int op = c[i] & 0xFF;
        return op == 0xc4 ? ClientCode.u2(c, i + 2) : op <= 0x3a && op >= 0x36 || op <= 0x19 ? c[i + 1] & 0xFF : op >= 0x3b ? (op - 0x3b) & 3 : (op - 0x1a) & 3;
    }

    static boolean read_later(byte[] c, int i, int slot) {
        while (i < c.length) {
            int op = c[i] & 0xFF, o = op == 0xc4 ? c[i + 1] & 0xFF : op, len = ServerCopy.op_len(c, i);
            if (len <= 0) return true;
            if ((o == 0x19 || o >= 0x2a && o <= 0x2d) && slot(c, i) == slot) return true;
            if ((o == 0x3a || o >= 0x4b && o <= 0x4e) && slot(c, i) == slot) return false;
            i += len;
        }
        return false;
    }

    static void scan(ZipFile z, ServerCopy.Plan plan, Map<String, Object> fmj) throws IOException {
        Look k = new Look(z);
        Set<String> games = null;
        for (java.util.Enumeration<? extends ZipEntry> en = z.entries(); en.hasMoreElements(); ) {
            ZipEntry ze = en.nextElement();
            String f = ze.getName();
            if (!f.endsWith(".class") || f.startsWith("META-INF/") || ze.getSize() > 1024 * 1024) continue;
            byte[] b = ClientCode.bytes(z, f);
            ClientCode.Pool p = b == null ? null : ClientCode.pool(b);
            String cls = f.substring(0, f.length() - 6);
            if (p == null || k.bad(cls) || !names_bad(p, k)) continue;

            if (ServerCopy.has(b, "Lorg/spongepowered/asm/mixin/Mixin;")) continue;
            for (Code m : codes(p, b)) {
                try {
                    if (walk(p, b, m, cls, k).wrong.isEmpty()) continue;
                } catch (Broke | IndexOutOfBoundsException x) { continue; }
                if (games == null) games = games_only(z, fmj, k);
                if (games.contains(cls)) break;
                if (!cut(p, b, m, cls, k, false) && m.name.startsWith("<")) continue;
                plan.cut.computeIfAbsent(f, q -> new LinkedHashSet<>()).add(m.name + m.desc);
            }
        }
    }

    static Set<String> games_only(ZipFile z, Map<String, Object> fmj, Look k) throws IOException {
        List<String> game = new ArrayList<>(), both = new ArrayList<>();
        Map<String, Object> eps = openhouse.Json.obj(fmj.get("entrypoints"));
        if (eps != null) for (Map.Entry<String, Object> st : eps.entrySet()) for (Object e : ClientCode.list(st.getValue())) {
            String c = ServerCopy.entry_class(e);
            if (c != null) (ServerCopy.CLIENT_STAGES.contains(st.getKey()) ? game : both).add(c.replace('.', '/'));
        }
        for (Object cfg : ClientCode.list(fmj.get("mixins"))) {
            Map<String, Object> o = openhouse.Json.obj(cfg), cj = null;
            String t = ClientCode.text(z, String.valueOf(o == null ? cfg : o.get("config")));
            try { cj = t == null ? null : openhouse.Json.obj(openhouse.Json.parse(t)); } catch (RuntimeException ignored) { }
            if (cj == null) continue;
            for (String s : new String[] { "mixins", "server" }) for (Object m : ClientCode.list(cj.get(s))) both.add((cj.get("package") + "." + m).replace('.', '/'));
        }
        Set<String> out = reach(z, game, k);
        out.removeAll(reach(z, both, k));
        return out;
    }

    static Set<String> reach(ZipFile z, List<String> from, Look k) throws IOException {
        Set<String> seen = new LinkedHashSet<>(from);
        java.util.ArrayDeque<String> todo = new java.util.ArrayDeque<>(from);
        while (!todo.isEmpty()) {
            byte[] b = ClientCode.bytes(z, todo.poll() + ".class");
            ClientCode.Pool p = b == null ? null : ClientCode.pool(b);
            if (p != null) for (int i = 1; i < p.tag.length; i++) {
                String c = p.tag[i] == 7 ? ClientCode.className(p, i) : null;

                if (c != null && (k.of(c) & (OURS | BAD)) == OURS && seen.add(c)) todo.add(c);
            }
        }
        return seen;
    }

    static boolean names_bad(ClientCode.Pool p, Look k) throws IOException {
        for (int i = 1; i < p.tag.length; i++) if (p.tag[i] == 7 && k.bad(ClientCode.className(p, i))) return true;
        for (String s : p.utf8) if (s != null && s.indexOf('L') >= 0 && s.indexOf(ServerCopy.CLIENT) >= 0) return true;
        return false;
    }

    static Set<String> lesson(ZipFile z, String cls, String name) throws IOException {
        byte[] b = ClientCode.bytes(z, cls + ".class");
        ClientCode.Pool p = b == null ? null : ClientCode.pool(b);
        if (p == null) return null;
        Look k = new Look(z);
        Set<String> out = new LinkedHashSet<>();
        for (Code m : codes(p, b)) {
            if (!m.name.equals(name) || !needs_game(p, b, m, k)) continue;
            if (!cut(p, b, m, cls, k, true)) return null;
            out.add(m.name + m.desc);
        }
        return out.isEmpty() ? null : out;
    }

    static boolean needs_game(ClientCode.Pool p, byte[] b, Code m, Look k) throws IOException {
        byte[] c = Arrays.copyOfRange(b, m.at, m.at + m.len);
        for (int i = 0, bt = boots(p, b), len; i < c.length; i += len) {
            if ((len = ServerCopy.op_len(c, i)) <= 0) return false;
            if (dies(p, b, m.at + i, bt, k)) return true;
        }
        return false;
    }

    static byte[] apply(ZipFile z, String file, byte[] b, Set<String> which) throws IOException {
        ClientCode.Pool p = ClientCode.pool(b);
        if (p == null) return b;
        b = b.clone();
        Look k = new Look(z);
        Set<String> whole = new LinkedHashSet<>();
        for (Code m : codes(p, b)) if (which.contains(m.name + m.desc) && !cut(p, b, m, file.substring(0, file.length() - 6), k, false)) whole.add(m.name + m.desc);
        return whole.isEmpty() ? b : ServerCopy.strip(b, whole);
    }
}
