package openhouse;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.RandomAccessFile;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

final class UpdatePatch {
    private UpdatePatch() { }

    static final class Ent { String name; byte[] raw; int ver, flags, method, time, date; long crc, csize, usize, at, end; }

    static int u2(byte[] b, int i) { return (b[i] & 0xff) | (b[i + 1] & 0xff) << 8; }
    static long u4(byte[] b, int i) { return (u2(b, i) | (long) u2(b, i + 2) << 16) & 0xffffffffL; }
    static void p2(byte[] b, int i, int v) { b[i] = (byte) v; b[i + 1] = (byte) (v >> 8); }
    static void p4(byte[] b, int i, long v) { p2(b, i, (int) (v & 0xffff)); p2(b, i + 2, (int) (v >> 16 & 0xffff)); }

    static long[] eocd(byte[] tail) {
        for (int i = tail.length - 22; i >= 0 && i >= tail.length - 22 - 65535; i--) {
            if (tail[i] != 0x50 || tail[i + 1] != 0x4b || tail[i + 2] != 5 || tail[i + 3] != 6) continue;
            int n = u2(tail, i + 10);
            long len = u4(tail, i + 12), at = u4(tail, i + 16);
            if (n == 0xffff || at == 0xffffffffL || u2(tail, i + 4) != 0) return null;
            return new long[] { at, len, n };
        }
        return null;
    }
    static List<Ent> dir(byte[] cd, int n) {
        List<Ent> l = new ArrayList<>();
        int i = 0;
        for (int k = 0; k < n; k++) {
            if (i + 46 > cd.length || u4(cd, i) != 0x02014b50L) return null;
            Ent e = new Ent();
            e.ver = u2(cd, i + 6); e.flags = u2(cd, i + 8); e.method = u2(cd, i + 10); e.time = u2(cd, i + 12); e.date = u2(cd, i + 14);
            e.crc = u4(cd, i + 16); e.csize = u4(cd, i + 20); e.usize = u4(cd, i + 24); e.at = u4(cd, i + 42);
            int nl = u2(cd, i + 28), xl = u2(cd, i + 30), cl = u2(cd, i + 32);
            if (i + 46 + nl > cd.length || e.csize == 0xffffffffL || e.at == 0xffffffffL) return null;
            e.raw = java.util.Arrays.copyOfRange(cd, i + 46, i + 46 + nl);
            e.name = new String(e.raw, StandardCharsets.UTF_8);
            l.add(e);
            i += 46 + nl + xl + cl;
        }
        return l;
    }

    static byte[] range(String url, long from, long to, java.util.concurrent.atomic.AtomicLong got, long total, Update.Progress p, String[] where) throws IOException {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(6000);
        c.setReadTimeout(15000);
        c.setRequestProperty("User-Agent", "OpenHouse/" + Version.VERSION);
        c.setRequestProperty("Range", "bytes=" + from + "-" + (to - 1));
        c.setInstanceFollowRedirects(true);
        if (c.getResponseCode() != 206) throw new IOException("no ranges there (HTTP " + c.getResponseCode() + ")");
        if (where != null) where[0] = c.getURL().toString();
        byte[] b = new byte[(int) (to - from)];
        try (InputStream in = c.getInputStream()) {
            int at = 0;
            while (at < b.length) {
                int n = in.read(b, at, Math.min(b.length - at, 16384));
                if (n <= 0) throw new IOException("the download stopped short");
                at += n;
                if (got != null) { long g = got.addAndGet(n); if (p != null && total > 0) p.at(g, total); }
            }
            in.read();
        }
        return b;
    }

    static boolean get(String url, long size, String sha256, File base, File out, Update.Progress p) throws Exception {
        if (size < (1 << 20) || size > (64L << 20) || sha256 == null || base == null || !base.isFile()) return false;
        Map<String, Ent> have = new HashMap<>();
        try (RandomAccessFile b = new RandomAccessFile(base, "r")) {
            long bl = b.length();
            byte[] t = new byte[(int) Math.min(bl, 66000)];
            b.seek(bl - t.length); b.readFully(t);
            long[] e = eocd(t);
            if (e == null || e[0] + e[1] > bl) return false;
            byte[] cd = new byte[(int) e[1]];
            b.seek(e[0]); b.readFully(cd);
            List<Ent> l = dir(cd, (int) e[2]);
            if (l == null) return false;
            for (Ent x : l) have.put(x.name, x);

            long tail_at = Math.max(0, size - Math.max(256 << 10, Math.min(4 << 20, size / 20)));
            String[] where = { url };
            byte[] tail = range(url, tail_at, size, null, 0, null, where);
            final String src = where[0];
            long[] r = eocd(tail);
            if (r == null || r[0] + r[1] > size) return false;
            if (r[0] < tail_at) {
                byte[] more = range(src, r[0], tail_at, null, 0, null, null), all = new byte[more.length + tail.length];
                System.arraycopy(more, 0, all, 0, more.length); System.arraycopy(tail, 0, all, more.length, tail.length);
                tail = all; tail_at = r[0];
            }
            long cd_at = r[0];
            List<Ent> want = dir(java.util.Arrays.copyOfRange(tail, (int) (cd_at - tail_at), (int) (cd_at - tail_at + r[1])), (int) r[2]);
            if (want == null || want.isEmpty()) return false;
            Collections.sort(want, (x, y) -> Long.compare(x.at, y.at));

            List<long[]> fetch = new ArrayList<>();
            if (want.get(0).at > 0) fetch.add(new long[] { 0, want.get(0).at });
            for (int i = 0; i < want.size(); i++) {
                Ent w = want.get(i), o = have.get(w.name);
                w.end = i + 1 < want.size() ? want.get(i + 1).at : cd_at;
                long extra = w.end - w.at - 30 - w.raw.length - w.csize;
                if (extra < 0) return false;
                boolean same = extra == 0 && (w.flags & 0x49) == 0 && o != null && o.crc == w.crc && o.csize == w.csize && o.usize == w.usize && o.method == w.method && (o.flags & 0x49) == 0;
                if (!same) fetch.add(new long[] { w.at, w.end });
            }

            for (int i = 0; i + 1 < fetch.size(); ) { if (fetch.get(i + 1)[0] - fetch.get(i)[1] < 16384) { fetch.get(i)[1] = fetch.remove(i + 1)[1]; } else i++; }
            while (fetch.size() > 96) {
                int best = 0;
                for (int i = 1; i + 1 < fetch.size(); i++) if (fetch.get(i + 1)[0] - fetch.get(i)[1] < fetch.get(best + 1)[0] - fetch.get(best)[1]) best = i;
                fetch.get(best)[1] = fetch.remove(best + 1)[1];
            }
            long total = tail.length;
            for (long[] f : fetch) total += f[1] - f[0];
            if (total > size * 6 / 10) return false;

            java.util.concurrent.atomic.AtomicLong got = new java.util.concurrent.atomic.AtomicLong(tail.length);
            if (p != null) p.at(got.get(), total);
            final long all = total;
            try (RandomAccessFile o = new RandomAccessFile(out, "rw")) {
                o.setLength(0);
                o.setLength(size);

                java.util.concurrent.ExecutorService ex = java.util.concurrent.Executors.newFixedThreadPool(Math.min(5, Math.max(1, fetch.size())), q -> { Thread th = new Thread(q, "openhouse update part"); th.setDaemon(true); return th; });
                try {
                    List<java.util.concurrent.Future<?>> jobs = new ArrayList<>();
                    for (long[] f : fetch) jobs.add(ex.submit(() -> {
                        byte[] part = range(src, f[0], f[1], got, all, p, null);
                        try (RandomAccessFile w = new RandomAccessFile(out, "rw")) { w.seek(f[0]); w.write(part); }
                        return null;
                    }));
                    for (java.util.concurrent.Future<?> j : jobs) j.get();
                } finally { ex.shutdownNow(); }
                byte[] buf = new byte[65536];
                int fi = 0;
                for (Ent w : want) {
                    while (fi < fetch.size() && fetch.get(fi)[1] <= w.at) fi++;
                    if (fi < fetch.size() && fetch.get(fi)[0] <= w.at && w.end <= fetch.get(fi)[1]) continue;
                    Ent old = have.get(w.name);

                    byte[] lh = new byte[30];
                    b.seek(old.at); b.readFully(lh);
                    if (u4(lh, 0) != 0x04034b50L) return false;
                    long data = old.at + 30 + u2(lh, 26) + u2(lh, 28);
                    byte[] h = new byte[30 + w.raw.length];
                    p4(h, 0, 0x04034b50L); p2(h, 4, w.ver); p2(h, 6, w.flags); p2(h, 8, w.method); p2(h, 10, w.time); p2(h, 12, w.date);
                    p4(h, 14, w.crc); p4(h, 18, w.csize); p4(h, 22, w.usize); p2(h, 26, w.raw.length); p2(h, 28, 0);
                    System.arraycopy(w.raw, 0, h, 30, w.raw.length);
                    o.seek(w.at); o.write(h);
                    b.seek(data);
                    for (long left = w.csize; left > 0; ) { int n = (int) Math.min(left, buf.length); b.readFully(buf, 0, n); o.write(buf, 0, n); left -= n; }
                }
                o.seek(tail_at); o.write(tail);
            }
        }
        if (out.length() != size) return false;
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        try (InputStream in = new java.io.FileInputStream(out)) { byte[] buf = new byte[65536]; for (int n; (n = in.read(buf)) > 0; ) md.update(buf, 0, n); }
        StringBuilder hex = new StringBuilder();
        for (byte x : md.digest()) hex.append(String.format("%02x", x & 0xff));
        return hex.toString().equals(sha256);
    }
}
