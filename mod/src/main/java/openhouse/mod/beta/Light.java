package openhouse.mod.beta;

import net.minecraft.core.world.WorldSource;
import net.minecraft.core.world.pos.TilePos;

public final class Light {
    private Light() { }

    public static final float LIT = 0.998f;
    public static final int FULL = 255;

    static volatile Thread in;
    static int depth;

    public static int idx = -1;

    public static void enter() {
        Thread t = Thread.currentThread();
        if (in != t) { in = t; depth = 0; }
        depth++;
        idx = -1;
        cnt = asked = 0;
    }
    public static void exit() { if (--depth <= 0) { in = null; depth = 0; } idx = -1; }
    public static boolean on() { return in != null && in == Thread.currentThread(); }

    private static final TilePos here = new TilePos();
    public static float at(WorldSource w, int x, int y, int z, int emission) {
        try { idx = w.getLightIndex(here.set(x, y, z), emission) & 255; } catch (RuntimeException e) { idx = FULL; }
        if (drawn) { drawn = false; asked = 0; }
        asked++;
        place(x, y, z, idx);
        return LIT;
    }
    public static float is(int index) { idx = index & 255; return LIT; }

    public static final int MANY = -2;
    static boolean drawn;
    static int cnt, asked;
    static final int[] at = new int[4 * 64];
    private static void place(int x, int y, int z, int v) {
        for (int i = 0; i < cnt; i += 4) if (at[i] == x && at[i + 1] == y && at[i + 2] == z) { at[i + 3] = v; return; }
        if (cnt == at.length) return;
        at[cnt++] = x; at[cnt++] = y; at[cnt++] = z; at[cnt++] = v;
    }

    public static int near(int x, int y, int z) {
        for (int i = 0; i < cnt; i += 4) if (at[i] == x && at[i + 1] == y && at[i + 2] == z) return at[i + 3];
        return -1;
    }
    public static int of_mesh(float r, float g, float b) { int l = of(r, g, b); drawn = true; return l != FULL && asked > 2 ? MANY : l; }

    public static int of(float r, float g, float b) { return idx < 0 || r >= 0.9999f || g >= 0.9999f || b >= 0.9999f ? FULL : idx; }
}
