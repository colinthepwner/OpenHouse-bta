package openhouse.mod.beta.game;

import net.minecraft.core.world.WorldSource;
import openhouse.mod.beta.SWorld;

public class BlockBreakable extends Block {
    public boolean field_2378;
    public BlockBreakable(int id, int tex, Material m, boolean all_sides) { super(id, tex, m); field_2378 = all_sides; }
    @Override public boolean isOpaqueCube() { return false; }
    @Override public boolean shouldSideBeRendered(WorldSource w, int x, int y, int z, int side) {
        return (field_2378 || SWorld.getBlockId(w, x, y, z) != blockID) && super.shouldSideBeRendered(w, x, y, z, side);
    }
    public BlockBreakable(net.minecraft.core.block.Block<?> b, int id, int tex) { super(b, id, tex); }
}
