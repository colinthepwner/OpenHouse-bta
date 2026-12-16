package openhouse.mod.beta.game;

import net.minecraft.core.world.WorldSource;
import openhouse.mod.beta.Beta;

public class ColorizerFoliage {
    public static int[] mine;
    public static void method_1081(int[] map) { mine = map; }
    public static int getFoliageColor(double t, double h) { return mine != null ? spot(mine, t, h) : Beta.server() ? method_1083() : openhouse.mod.beta.client.Tint.leaves(t, h); }
    public static int getFoliageColorPine() { return 0x619961; }
    public static int getFoliageColorBirch() { return 0x80A755; }
    public static int method_1083() { return 0x48B518; }
    static int at(WorldSource w, int x, int y, int z) {
        net.minecraft.core.world.pos.TilePos p = Block.pos(x, y, z);
        return getFoliageColor(w.getBlockTemperature(p), w.getBlockHumidity(p));
    }
    static int spot(int[] map, double t, double h) {
        int i = (int) ((1.0 - h * t) * 255.0) << 8 | (int) ((1.0 - t) * 255.0);
        return i >= 0 && i < map.length ? map[i] : 0xFFFFFF;
    }
}
