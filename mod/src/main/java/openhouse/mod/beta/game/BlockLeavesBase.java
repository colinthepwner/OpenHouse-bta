package openhouse.mod.beta.game;

import net.minecraft.core.world.WorldSource;
import openhouse.mod.beta.SWorld;

public class BlockLeavesBase extends Block {
    public boolean graphicsLevel;
    public BlockLeavesBase(int id, int tex, Material m, boolean fancy) { super(id, tex, m); graphicsLevel = fancy; }
    @Override public boolean isOpaqueCube() { return false; }
    @Override public boolean shouldSideBeRendered(WorldSource w, int x, int y, int z, int side) {
        return (graphicsLevel || SWorld.getBlockId(w, x, y, z) != blockID) && super.shouldSideBeRendered(w, x, y, z, side);
    }
    public BlockLeavesBase(net.minecraft.core.block.Block<?> b, int id, int tex) { super(b, id, tex); graphicsLevel = true; }
}
