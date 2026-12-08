package openhouse.mod;

public final class PacketTrail {
    private PacketTrail() { }

    public static final java.util.Set<String> FAILED_CH = java.util.concurrent.ConcurrentHashMap.newKeySet();

    static final int N = 24;
    private static final String[] RING = new String[N];
    private static int at;

    public static void seen(Object p) {
        if (p == null) return;
        String n = p.getClass().getSimpleName();
        synchronized (RING) { RING[at++ % N] = n; }
    }

    public static String dump() {
        StringBuilder b = new StringBuilder();
        synchronized (RING) {
            for (int i = Math.max(0, at - N); i < at; i++) { if (b.length() > 0) b.append(", "); b.append(RING[i % N]); }
        }
        return b.length() == 0 ? "none" : b.toString();
    }
}
