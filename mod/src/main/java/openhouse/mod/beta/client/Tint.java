package openhouse.mod.beta.client;

import net.minecraft.client.render.colorizer.Colorizer;
import net.minecraft.client.render.colorizer.Colorizers;

public final class Tint {
    private Tint() { }
    public static int leaves(double t, double h) { return of(Colorizers.oak, t, h, 0x48B518); }
    public static int grass(double t, double h) { return of(Colorizers.grass, t, h, 0x91BD59); }
    private static int of(Colorizer c, double t, double h, int plain) {
        int v = c == null ? -1 : c.getColor(t, h);
        return v == -1 ? plain : v & 0xFFFFFF;
    }
}
