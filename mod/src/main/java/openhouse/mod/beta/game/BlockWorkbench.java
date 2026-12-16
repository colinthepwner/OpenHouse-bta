package openhouse.mod.beta.game;

import net.minecraft.core.entity.player.Player;
import net.minecraft.core.world.World;

public class BlockWorkbench extends Block {
    public BlockWorkbench(int id) { super(id, 59, Material.wood); }
    @Override public int getBlockTextureFromSide(int side) { return side == 1 ? 43 : side == 0 ? Block.planks.getBlockTextureFromSide(0) : side == 2 || side == 4 ? 60 : 59; }
    @Override public boolean blockActivated(World w, int x, int y, int z, Player p) {
        if (view) return super.blockActivated(w, x, y, z, p);
        if (!w.isClientSide) p.displayWorkbenchScreen(pos(x, y, z));
        return true;
    }
    public BlockWorkbench(net.minecraft.core.block.Block<?> b, int id, int tex) { super(b, id, tex); }
}
