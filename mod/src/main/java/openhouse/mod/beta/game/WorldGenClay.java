package openhouse.mod.beta.game;

import net.minecraft.core.world.World;
import openhouse.mod.beta.SWorld;

import java.util.Random;

public class WorldGenClay extends WorldGenerator {
    public int numberOfBlocks;
    public WorldGenClay(int size) { numberOfBlocks = size; }
    @Override public boolean generate(World w, Random r, int x, int y, int z) {
        if (SWorld.getBlockMaterial(w, x, y, z) != Material.water) return false;
        return WorldGenMinable.vein(w, r, x, y, z, numberOfBlocks, Block.blockClay.blockID, Block.sand.blockID);
    }
}
