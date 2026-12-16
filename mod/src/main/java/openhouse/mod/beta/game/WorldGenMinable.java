package openhouse.mod.beta.game;

import net.minecraft.core.world.World;
import openhouse.mod.beta.SWorld;

import java.util.Random;

public class WorldGenMinable extends WorldGenerator {
    public final int minableBlockId, numberOfBlocks;

    public WorldGenMinable(int id, int n) { minableBlockId = id; numberOfBlocks = n; }

    @Override public boolean generate(World w, Random r, int x, int y, int z) { return vein(w, r, x, y, z, numberOfBlocks, minableBlockId, Block.stone.blockID); }
    static boolean vein(World w, Random r, int x, int y, int z, int numberOfBlocks, int id, int in) {
        float a = r.nextFloat() * (float) Math.PI;
        double x0 = x + 8 + (float) Math.sin(a) * numberOfBlocks / 8.0F, x1 = x + 8 - (float) Math.sin(a) * numberOfBlocks / 8.0F;
        double z0 = z + 8 + (float) Math.cos(a) * numberOfBlocks / 8.0F, z1 = z + 8 - (float) Math.cos(a) * numberOfBlocks / 8.0F;
        double y0 = y + r.nextInt(3) + 2, y1 = y + r.nextInt(3) + 2;
        for (int i = 0; i <= numberOfBlocks; i++) {
            double cx = x0 + (x1 - x0) * i / numberOfBlocks, cy = y0 + (y1 - y0) * i / numberOfBlocks, cz = z0 + (z1 - z0) * i / numberOfBlocks;
            double s = r.nextDouble() * numberOfBlocks / 16.0;
            double h = ((float) Math.sin((float) i * (float) Math.PI / numberOfBlocks) + 1.0F) * s + 1.0, v = h;
            int ax = (int) Math.floor(cx - h / 2.0), ay = (int) Math.floor(cy - v / 2.0), az = (int) Math.floor(cz - h / 2.0);
            int bx = (int) Math.floor(cx + h / 2.0), by = (int) Math.floor(cy + v / 2.0), bz = (int) Math.floor(cz + h / 2.0);
            for (int px = ax; px <= bx; px++) {
                double dx = (px + 0.5 - cx) / (h / 2.0);
                if (dx * dx >= 1.0) continue;
                for (int py = ay; py <= by; py++) {
                    double dy = (py + 0.5 - cy) / (v / 2.0);
                    if (dx * dx + dy * dy >= 1.0) continue;
                    for (int pz = az; pz <= bz; pz++) {
                        double dz = (pz + 0.5 - cz) / (h / 2.0);
                        if (dx * dx + dy * dy + dz * dz < 1.0 && SWorld.getBlockId(w, px, py, pz) == in) SWorld.setBlock(w, px, py, pz, id);
                    }
                }
            }
        }
        return true;
    }
}
