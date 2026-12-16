package openhouse.mod.beta.forge;

import net.minecraft.core.world.World;

public interface IBlockSecondaryProperties {
    boolean isBlockNormalCube(World w, int x, int y, int z);
    boolean isBlockReplaceable(World w, int x, int y, int z);
    boolean isBlockBurning(World w, int x, int y, int z);
    boolean isAirBlock(World w, int x, int y, int z);
}
