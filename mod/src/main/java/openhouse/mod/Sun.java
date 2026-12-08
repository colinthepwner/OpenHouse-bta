package openhouse.mod;

import net.minecraft.client.Minecraft;
import net.minecraft.core.world.World;

public final class Sun {
    private Sun() { }
    static volatile float a0, rate;
    static volatile long at;

    public static void got(byte[] d) {
        if (d.length < 9) return;
        float x = Float.intBitsToFloat(Afk.get(d, 1)), y = Float.intBitsToFloat(Afk.get(d, 5));
        float r = y - x;
        if (r > 0.5f) r -= 1; else if (r < -0.5f) r += 1;
        a0 = x; rate = r; at = System.currentTimeMillis();
    }

    public static float angle(World w, float own) {
        long t = at;
        if (t == 0) return own;
        long el = System.currentTimeMillis() - t;
        if (el > 5000) return own;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc == null || w != mc.currentWorld) return own;
        float a = a0 + rate * (el / 50f);
        return a - (float) Math.floor(a);
    }

    public static void reset() { at = 0; }
}
