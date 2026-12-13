package openhouse.mod;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.SourceDataLine;

final class Plink {
    private Plink() { }

    static final int RATE = 44100, CHUNK = 441, FADE = RATE / 20;
    static final int[] KEY = { 0, 2, 4, 7, 9, 12 };
    static final String PLINK = "wood_block", DONE = "good";
    static final int UP = 12;
    static final float PLINK_VOL = 0.219f, CHIME_VOL = 0.5f;
    static final int PLINK_LEN = RATE * 45 / 100;
    static final long GAP = 65;

    static final String REC = System.getProperty("openhouse.plink.rec", "");

    static volatile float vol = -1;
    static volatile boolean off, busy;
    static final Map<String, String> where = new HashMap<>();
    static final Map<String, float[]> smp = new HashMap<>();
    static final Map<String, List<String[]>> chimes = new HashMap<>();
    static final List<Note> due = new ArrayList<>();
    static Thread th;
    static final ByteArrayOutputStream rec = new ByteArrayOutputStream();
    static final java.util.ArrayDeque<Long> recent = new java.util.ArrayDeque<>();

    static final class Note {
        long at; float[] s; double pos, step; float v; int len, done; boolean plink; String what;
    }

    static {
        try (InputStream in = Plink.class.getResourceAsStream("/assets/openhouse/chimes.txt")) {
            if (in != null) {
                BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
                for (String l; (l = r.readLine()) != null; ) {
                    l = l.trim();
                    if (l.isEmpty() || l.startsWith("#") || !l.contains("=")) continue;
                    List<String[]> ns = new ArrayList<>();
                    for (String n : l.substring(l.indexOf('=') + 1).split(";")) { String[] p = n.trim().split("\\s+"); if (p.length == 4) ns.add(p); }
                    chimes.put(l.substring(0, l.indexOf('=')).trim(), ns);
                }
            }
        } catch (Throwable ignored) { }
    }

    static Set<String> need() {
        Set<String> s = new LinkedHashSet<>();
        s.add(PLINK);
        List<String[]> c = chimes.get(DONE);
        if (c != null) for (String[] n : c) s.add(n[2]);
        return s;
    }

    static synchronized boolean ready() {
        if (off) return false;
        if (vol < 0) {
            String p = System.getProperty("openhouse.plink", "");
            try {
                if (!p.isEmpty()) {
                    String[] a = p.split("\\|");
                    vol = Float.parseFloat(a[0]);
                    for (int i = 1; i < a.length; i++) { int e = a[i].indexOf('='); if (e > 0) where.put(a[i].substring(0, e), a[i].substring(e + 1)); }
                } else PlinkFind.fill();
            } catch (Throwable t) { off = true; return false; }
            if (vol < 0) vol = 0;
        }
        return vol > 0.001f;
    }

    static String handover() {
        if (!ready()) return "";
        StringBuilder b = new StringBuilder(String.valueOf(vol));
        synchronized (Plink.class) { for (Map.Entry<String, String> e : where.entrySet()) b.append('|').append(e.getKey()).append('=').append(e.getValue()); }
        return b.toString();
    }

    static void plink(int size, long at) {
        synchronized (recent) {
            for (long t : recent) if (Math.abs(t - at) < GAP) return;
            recent.addLast(at);
            if (recent.size() > 32) recent.removeFirst();
        }
        int k = Math.max(0, Math.min(KEY.length - 1, Math.round((9 - size) * (KEY.length - 1) / 6f)));
        note(PLINK, KEY[k] + UP, PLINK_VOL, at, PLINK_LEN, true);
    }

    static void chime(String name, long at) {
        List<String[]> c = chimes.get(name);
        if (c == null) return;
        hush(at);
        try {
            for (String[] n : c) note(n[2], Float.parseFloat(n[1]), Float.parseFloat(n[3]) / 100f * CHIME_VOL, at + (long) Float.parseFloat(n[0]), -1, false);
        } catch (NumberFormatException ignored) { }
    }

    static void note(String inst, float semis, float v, long at, int len, boolean plink) {
        if (!ready()) return;
        float[] s = sample(inst);
        if (s == null) return;
        Note n = new Note();
        n.at = at; n.s = s; n.step = Math.pow(2.0, semis / 12.0); n.v = v; n.len = len; n.plink = plink;
        n.what = inst + " " + (int) semis;
        synchronized (due) {
            due.add(n);
            if (th == null) { th = new Thread(Plink::mix, "OpenHouse plinks"); th.setDaemon(true); th.start(); }
        }
    }

    static void hush() { hush(Long.MIN_VALUE); }
    static void hush(long from) { synchronized (due) { due.removeIf(n -> n.plink && n.at >= from); } }

    static void drain(long max) {
        long end = System.currentTimeMillis() + max;
        while (System.currentTimeMillis() < end) {
            synchronized (due) { if (th == null || (!busy && due.isEmpty())) return; }
            try { Thread.sleep(20); } catch (InterruptedException e) { return; }
        }
    }

    static float[] sample(String inst) {
        synchronized (smp) {
            if (smp.containsKey(inst)) return smp.get(inst);
            float[] s = null;
            String f;
            synchronized (Plink.class) { f = where.get(inst); }
            if (f != null) try { s = decode(new File(f)); } catch (Throwable ignored) { }
            smp.put(inst, s);
            return s;
        }
    }

    static float[] decode(File f) throws Exception {
        if (!f.isFile()) return null;
        Class<?> c = Class.forName("paulscode.sound.codecs.CodecJOrbis", true, Plink.class.getClassLoader());
        Object codec = c.getConstructor().newInstance();
        if (!(Boolean) c.getMethod("initialize", java.net.URL.class).invoke(codec, f.toURI().toURL())) return null;
        Object buf = c.getMethod("readAll").invoke(codec);
        try { c.getMethod("cleanup").invoke(codec); } catch (Throwable ignored) { }
        if (buf == null) return null;
        byte[] d = (byte[]) buf.getClass().getField("audioData").get(buf);
        AudioFormat af = (AudioFormat) buf.getClass().getField("audioFormat").get(buf);
        if (af.getSampleSizeInBits() != 16) return null;
        int ch = Math.max(1, af.getChannels()), frames = d.length / (2 * ch);
        boolean be = af.isBigEndian();
        float[] mono = new float[frames];
        for (int i = 0; i < frames; i++) {
            float sum = 0;
            for (int k = 0; k < ch; k++) {
                int o = (i * ch + k) * 2;
                int v = be ? (d[o] << 8) | (d[o + 1] & 0xFF) : (d[o + 1] << 8) | (d[o] & 0xFF);
                sum += v / 32768f;
            }
            mono[i] = sum / ch;
        }
        float sr = af.getSampleRate();
        if (Math.abs(sr - RATE) < 1) return mono;
        int n = (int) ((long) frames * RATE / sr);
        float[] out = new float[n];
        for (int i = 0; i < n; i++) {
            double p = i * (double) sr / RATE;
            int a = (int) p;
            float t = (float) (p - a);
            out[i] = a + 1 < frames ? mono[a] + (mono[a + 1] - mono[a]) * t : mono[Math.min(a, frames - 1)];
        }
        return out;
    }

    static void mix() {
        SourceDataLine line = null;
        boolean recording = !REC.isEmpty();
        try {
            if (!recording) {
                AudioFormat af = new AudioFormat(RATE, 16, 1, true, false);
                line = AudioSystem.getSourceDataLine(af);
                line.open(af, CHUNK * 2 * 6);
                line.start();
            }
            List<Note> on = new ArrayList<>();
            float[] m = new float[CHUNK];
            byte[] b = new byte[CHUNK * 2];
            long idle = System.currentTimeMillis(), tick = idle;
            while (true) {
                long now = System.currentTimeMillis();
                synchronized (due) {
                    for (Iterator<Note> it = due.iterator(); it.hasNext(); ) {
                        Note n = it.next();
                        if (n.at <= now) {
                            on.add(n); it.remove();
                            if (recording) System.out.println("[plink] " + now + " " + n.what + " " + n.v);
                        }
                    }
                    if (on.isEmpty() && due.isEmpty() && now - idle > 2500) { th = null; break; }
                }
                boolean was = busy;
                if (!on.isEmpty()) idle = now;
                java.util.Arrays.fill(m, 0);
                for (Iterator<Note> it = on.iterator(); it.hasNext(); ) {
                    Note n = it.next();
                    boolean end = false;
                    for (int i = 0; i < CHUNK; i++) {
                        int p = (int) n.pos;
                        if (p + 1 >= n.s.length || (n.len > 0 && n.done >= n.len)) { end = true; break; }
                        float x = n.s[p] + (n.s[p + 1] - n.s[p]) * (float) (n.pos - p), g = n.v;
                        if (n.len > 0 && n.done > n.len - FADE) g *= (n.len - n.done) / (float) FADE;
                        m[i] += x * g;
                        n.pos += n.step; n.done++;
                    }
                    if (end) it.remove();
                }
                synchronized (due) { busy = !on.isEmpty() || !due.isEmpty(); }
                if (was && !busy && recording) write_wav();
                for (int i = 0; i < CHUNK; i++) {
                    int v = Math.max(-32768, Math.min(32767, Math.round(m[i] * vol * 32767f)));
                    b[2 * i] = (byte) v; b[2 * i + 1] = (byte) (v >> 8);
                }
                if (line != null) line.write(b, 0, b.length);
                else {
                    rec.write(b, 0, b.length);
                    tick += 10;
                    long w = tick - System.currentTimeMillis();
                    if (w > 0) Thread.sleep(w);
                }
            }
            if (line != null) line.drain();
        } catch (Throwable t) {
            off = true;
            synchronized (due) { due.clear(); th = null; }
        } finally {
            if (line != null) try { line.close(); } catch (Throwable ignored) { }
            if (recording) write_wav();
        }
    }

    static void write_wav() {
        try {
            byte[] d = rec.toByteArray();
            try (java.io.FileOutputStream o = new java.io.FileOutputStream(REC)) {
                java.nio.ByteBuffer h = java.nio.ByteBuffer.allocate(44).order(java.nio.ByteOrder.LITTLE_ENDIAN);
                h.put("RIFF".getBytes(StandardCharsets.US_ASCII)).putInt(36 + d.length).put("WAVEfmt ".getBytes(StandardCharsets.US_ASCII))
                        .putInt(16).putShort((short) 1).putShort((short) 1).putInt(RATE).putInt(RATE * 2).putShort((short) 2).putShort((short) 16)
                        .put("data".getBytes(StandardCharsets.US_ASCII)).putInt(d.length);
                o.write(h.array());
                o.write(d);
            }
        } catch (Throwable ignored) { }
    }
}
