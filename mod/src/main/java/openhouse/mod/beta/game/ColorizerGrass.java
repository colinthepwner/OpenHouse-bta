package openhouse.mod.beta.game;

import net.minecraft.core.world.WorldSource;
import openhouse.mod.beta.Beta;

public class ColorizerGrass {
    public static int[] mine;
    public static void method_982(int[] map) { mine = map; }
    public static int getGrassColor(double t, double h) { return mine != null ? ColorizerFoliage.spot(mine, t, h) : Beta.server() ? 0x91BD59 : openhouse.mod.beta.client.Tint.grass(t, h); }
    static int at(WorldSource w, int x, int y, int z) {
        net.minecraft.core.world.pos.TilePos p = Block.pos(x, y, z);
        return getGrassColor(w.getBlockTemperature(p), w.getBlockHumidity(p));
    }
}
