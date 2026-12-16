package openhouse.mod.beta.forge;

import net.minecraft.core.world.World;

public interface IOverrideReplace {
    boolean canReplaceBlock(World w, int x, int y, int z, int id);
    boolean getReplacedSuccess();
}
