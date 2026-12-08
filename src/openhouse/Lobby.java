package openhouse;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class Lobby {
    private Lobby() { }

    public static final int SLOTS = 64;
    public static final String SLOT = "ohpub-", TAG = "lobby";

    public static String url() { return Rtc.SIGNALS[1]; }
    public static String slot(int i) { return SLOT + (i < 10 ? "0" : "") + i; }
    static int slot_of(String id) {
        if (id == null || !id.startsWith(SLOT)) return -1;
        try { int i = Integer.parseInt(id.substring(SLOT.length())); return i >= 0 && i < SLOTS ? i : -1; } catch (NumberFormatException e) { return -1; }
    }

    public static final class Room {
        public String code = "", game = "", oh = "";
        public int n, max, rtt = -1, drops;
        public int mods;
        public boolean pw;
        public boolean full() { return max > 0 && n >= max; }

        public int score() { return (rtt < 0 ? 5000 : rtt) + Math.min(drops, 10) * 60 + (full() ? 1000000 : 0); }

        public int bars() { int s = score(); return full() ? 0 : s < 120 ? 4 : s < 250 ? 3 : s < 500 ? 2 : 1; }
    }

    static int num(Object o, int lo, int hi) {
        int v = o instanceof Number ? ((Number) o).intValue() : 0;
        return Math.max(lo, Math.min(hi, v));
    }

    static String word(Object o, int max) {
        String s = o instanceof String ? (String) o : "";
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < s.length() && b.length() < max; i++) {
            char c = s.charAt(i);
            if (c >= '0' && c <= '9' || c >= 'a' && c <= 'z' || c >= 'A' && c <= 'Z' || c == '.' || c == '-' || c == '_' || c == '+') b.append(c);
        }
        return b.toString();
    }

    static Room read(Map<String, Object> m) {
        if (m == null) return null;
        String code = Rtc.normalizeCode(Json.str(m.get("code")));
        if (code == null) return null;
        Room r = new Room();
        r.code = code;
        r.n = num(m.get("n"), 0, 9999);
        r.max = num(m.get("max"), 0, 9999);
        r.drops = num(m.get("drops"), 0, 9999);
        r.mods = num(m.get("mods"), 0, 9999);
        r.pw = Boolean.TRUE.equals(m.get("pw"));
        r.game = word(m.get("game"), 12);
        r.oh = word(m.get("oh"), 16);
        return r;
    }

    public interface Got { void rooms(List<Room> best_first, boolean done); }

    static List<Room> sorted(Map<Integer, Room> found) {

        Map<String, Room> by = new java.util.LinkedHashMap<>();
        for (Room r : found.values()) { Room h = by.get(r.code); if (h == null || r.score() < h.score()) by.put(r.code, r); }
        List<Room> l = new ArrayList<>(by.values());
        Collections.sort(l, (a, b) -> a.score() != b.score() ? Integer.compare(a.score(), b.score()) : a.code.compareTo(b.code));
        return l;
    }

    private static final java.security.SecureRandom rnd = new java.security.SecureRandom();
    static String rand() { return Long.toString(rnd.nextLong() & Long.MAX_VALUE, 36); }

    public static boolean ask(Got got) {
        final Map<Integer, Room> found = new ConcurrentHashMap<>();
        final long[][] sent = new long[2][SLOTS];
        final boolean[][] back = new boolean[2][SLOTS];
        final Object lock = new Object();
        final boolean[] open = { false }, shut = { false };
        final String nonce = rand();
        WsClient s = null;
        try {
            s = WsClient.connect(url() + "&id=ohq-" + rand() + "&token=" + rand() + "&version=1.5.4", new WsClient.Listener() {
                public void onText(String text) {
                    long now = System.nanoTime();
                    Map<String, Object> m;
                    try { m = Json.obj(Json.parse(text)); } catch (RuntimeException e) { return; }
                    if (m == null) return;
                    String type = Json.str(m.get("type"));
                    if ("OPEN".equals(type)) { synchronized (lock) { open[0] = true; lock.notifyAll(); } return; }
                    int i = slot_of(Json.str(m.get("src")));
                    if (i < 0) return;
                    if ("EXPIRE".equals(type) || "LEAVE".equals(type)) { synchronized (lock) { back[0][i] = back[1][i] = true; lock.notifyAll(); } return; }
                    if (!"ANSWER".equals(type)) return;
                    Map<String, Object> p = Json.obj(m.get("payload"));
                    if (p == null || !TAG.equals(Json.str(p.get("oh")))) return;
                    String t = Json.str(p.get("t"));
                    int round = (nonce + ":0").equals(t) ? 0 : (nonce + ":1").equals(t) ? 1 : -1;
                    if (round < 0 || sent[round][i] == 0) return;
                    Room r = read(Json.obj(p.get("room")));
                    synchronized (lock) {
                        if (r != null && !back[round][i]) {
                            r.rtt = (int) Math.min(60000, (now - sent[round][i]) / 1000000L);
                            Room had = found.get(i);
                            if (had != null && had.rtt >= 0 && had.rtt < r.rtt) r.rtt = had.rtt;
                            found.put(i, r);
                        }
                        back[round][i] = true;
                        lock.notifyAll();
                    }
                }
                public void onClosed(String why) { synchronized (lock) { shut[0] = true; lock.notifyAll(); } }
            });
            synchronized (lock) {
                long end = System.currentTimeMillis() + 8000;
                while (!open[0] && !shut[0] && System.currentTimeMillis() < end) lock.wait(200);
                if (!open[0]) { got.rooms(Collections.<Room>emptyList(), true); return false; }
            }
            for (int round = 0; round < 2; round++) {
                List<Integer> ask = new ArrayList<>();
                for (int i = 0; i < SLOTS; i++) if (round == 0 || found.containsKey(i)) ask.add(i);
                for (int i : ask) {
                    sent[round][i] = System.nanoTime();
                    s.send(Json.write(Json.map("type", "OFFER", "dst", slot(i), "payload", Json.map("oh", TAG, "t", nonce + ":" + round))));
                }
                synchronized (lock) {
                    long end = System.currentTimeMillis() + (round == 0 ? 4000 : 2000);
                    while (!shut[0] && System.currentTimeMillis() < end) {
                        boolean all = true;
                        for (int i : ask) if (!back[round][i]) { all = false; break; }
                        if (all) break;
                        lock.wait(100);
                    }
                }
                got.rooms(sorted(found), round == 1);
                if (found.isEmpty()) { if (round == 0) got.rooms(Collections.<Room>emptyList(), true); return true; }
            }
            return true;
        } catch (Exception e) {
            got.rooms(sorted(found), true);
            return !found.isEmpty();
        } finally {
            if (s != null) s.close();
        }
    }
}
