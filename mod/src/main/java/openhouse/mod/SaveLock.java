package openhouse.mod;

import net.minecraft.core.world.World;
import net.minecraft.core.world.chunk.Chunk;

public final class SaveLock {
    private SaveLock() { }
    public static final boolean ON = openhouse.gate.Speed.on("savelock");
    public static volatile World w;
    public static volatile Chunk c;

    public static boolean writing(World world, int x, int z) {
        Chunk ch = c;
        return ch != null && w == world && ch.pos.x == x && ch.pos.z == z;
    }
}
