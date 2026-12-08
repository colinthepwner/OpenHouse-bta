package openhouse.mod;

public final class SameDataGuard {
    private SameDataGuard() { }

    private static final int SLOTS = 4096;
    private static final long[] pos = new long[SLOTS], at = new long[SLOTS];

    static final boolean ON = !"off".equals(System.getProperty("openhouse.sameDataGuard"));

    public static boolean skip(Object world, int x, int y, int z, int now_data, int data) {
        if (!ON || now_data != data) return false;
        long key = ((long) x & 0x3FFFFFFL) << 38 | ((long) z & 0x3FFFFFFL) << 12 | (y & 0xFFFL);
        key ^= System.identityHashCode(world) * 0x9E3779B97F4A7C15L;
        int i = (int) ((key ^ key >>> 29) & (SLOTS - 1));
        long t = System.nanoTime() / 1_000_000L;
        synchronized (pos) {
            if (pos[i] == key && t - at[i] < 1000) return true;
            pos[i] = key;
            at[i] = t;
        }
        return false;
    }
}
