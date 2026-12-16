package openhouse.mod.beta.game;

import net.minecraft.core.world.World;
import openhouse.mod.beta.SWorld;

import java.util.Random;

public class WorldGenLakes extends WorldGenerator {
    public final int liquid;
    public WorldGenLakes(int id) { liquid = id; }
    private static boolean at(boolean[] b, int x, int y, int z) { return x >= 0 && x < 16 && z >= 0 && z < 16 && y >= 0 && y < 8 && b[(x * 16 + z) * 8 + y]; }
    private static boolean rim(boolean[] b, int x, int y, int z) {
        return !at(b, x, y, z) && (at(b, x + 1, y, z) || at(b, x - 1, y, z) || at(b, x, y, z + 1) || at(b, x, y, z - 1) || at(b, x, y + 1, z) || at(b, x, y - 1, z));
    }
    @Override public boolean generate(World w, Random r, int x, int y, int z) {
        x -= 8; z -= 8;
        while (y > 0 && SWorld.isAirBlock(w, x, y, z)) y--;
        y -= 4;
        boolean[] b = new boolean[2048];
        for (int n = r.nextInt(4) + 4; n > 0; n--) {
            double sx = r.nextDouble() * 6.0 + 3.0, sy = r.nextDouble() * 4.0 + 2.0, sz = r.nextDouble() * 6.0 + 3.0;
            double cx = r.nextDouble() * (16.0 - sx - 2.0) + 1.0 + sx / 2.0, cy = r.nextDouble() * (8.0 - sy - 4.0) + 2.0 + sy / 2.0, cz = r.nextDouble() * (16.0 - sz - 2.0) + 1.0 + sz / 2.0;
            for (int a = 1; a < 15; a++) for (int c = 1; c < 15; c++) for (int d = 1; d < 7; d++) {
                double dx = (a - cx) / (sx / 2.0), dy = (d - cy) / (sy / 2.0), dz = (c - cz) / (sz / 2.0);
                if (dx * dx + dy * dy + dz * dz < 1.0) b[(a * 16 + c) * 8 + d] = true;
            }
        }
        for (int a = 0; a < 16; a++) for (int c = 0; c < 16; c++) for (int d = 0; d < 8; d++) {
            if (!rim(b, a, d, c)) continue;
            Material m = SWorld.getBlockMaterial(w, x + a, y + d, z + c);
            if (d >= 4 ? m.getIsLiquid() : !m.isSolid() && SWorld.getBlockId(w, x + a, y + d, z + c) != liquid) return false;
        }
        for (int a = 0; a < 16; a++) for (int c = 0; c < 16; c++) for (int d = 0; d < 8; d++) if (at(b, a, d, c)) SWorld.setBlock(w, x + a, y + d, z + c, d >= 4 ? 0 : liquid);
        for (int a = 0; a < 16; a++) for (int c = 0; c < 16; c++) for (int d = 4; d < 8; d++)
            if (at(b, a, d, c) && SWorld.getBlockId(w, x + a, y + d - 1, z + c) == Block.dirt.blockID && w.getSavedLightValue(net.minecraft.core.enums.LightLayer.Sky, x + a, y + d, z + c) > 0) SWorld.setBlock(w, x + a, y + d - 1, z + c, Block.grass.blockID);
        if (Block.blocksList[liquid].blockMaterial != Material.lava) return true;
        for (int a = 0; a < 16; a++) for (int c = 0; c < 16; c++) for (int d = 0; d < 8; d++)
            if (rim(b, a, d, c) && (d < 4 || r.nextInt(2) != 0) && SWorld.getBlockMaterial(w, x + a, y + d, z + c).isSolid()) SWorld.setBlock(w, x + a, y + d, z + c, Block.stone.blockID);
        return true;
    }
}
