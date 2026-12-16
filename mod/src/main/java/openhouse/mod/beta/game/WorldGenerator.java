package openhouse.mod.beta.game;

import net.minecraft.core.world.World;

import java.util.Random;

public abstract class WorldGenerator {
    public WorldGenerator() { }
    public WorldGenerator(boolean notify) { }
    public abstract boolean generate(World w, Random r, int x, int y, int z);
    public void method_1143(double a, double b, double c) { }
}
