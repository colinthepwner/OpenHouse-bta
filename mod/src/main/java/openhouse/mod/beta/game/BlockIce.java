package openhouse.mod.beta.game;

import java.util.Random;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.world.World;
import net.minecraft.core.world.WorldSource;
import openhouse.mod.beta.SWorld;

public class BlockIce extends BlockBreakable {
    public BlockIce(int id, int tex) { super(id, tex, Material.ice, false); slipperiness = 0.98F; setTickOnLoad(true); }
    @Override public int getRenderBlockPass() { return 1; }
    @Override public boolean shouldSideBeRendered(WorldSource w, int x, int y, int z, int side) { return super.shouldSideBeRendered(w, x, y, z, 1 - side); }
    @Override public void harvestBlock(World w, Player p, int x, int y, int z, int meta) {
        super.harvestBlock(w, p, x, y, z, meta);
        Material m = SWorld.getBlockMaterial(w, x, y - 1, z);
        if (m.isSolid() || m.getIsLiquid()) SWorld.setBlockWithNotify(w, x, y, z, Block.waterMoving.blockID);
    }
    @Override public void updateTick(World w, int x, int y, int z, Random r) {
        if (w.getSavedLightValue(net.minecraft.core.enums.LightLayer.Block, x, y, z) <= 11 - lightOpacity[blockID]) return;
        dropBlockAsItem(w, x, y, z, SWorld.getBlockMetadata(w, x, y, z));
        SWorld.setBlockWithNotify(w, x, y, z, Block.waterStill.blockID);
    }
    @Override public int getMobilityFlag() { return 0; }
    @Override public int quantityDropped(Random r) { return 0; }
    public BlockIce(net.minecraft.core.block.Block<?> b, int id, int tex) { super(b, id, tex); }
}
