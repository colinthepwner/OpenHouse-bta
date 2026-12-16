package openhouse.mod.beta.game;

import java.util.Random;
import net.minecraft.core.world.World;
import openhouse.mod.beta.SWorld;

public class BlockSnowBlock extends Block {
    public BlockSnowBlock(int id, int tex) { super(id, tex, Material.builtSnow); setTickOnLoad(true); }
    @Override public int idDropped(int meta, Random r) { return 332; }
    @Override public int quantityDropped(Random r) { return 4; }
    @Override public void updateTick(World w, int x, int y, int z, Random r) {
        if (view || w.getSavedLightValue(net.minecraft.core.enums.LightLayer.Block, x, y, z) <= 11) return;
        dropBlockAsItem(w, x, y, z, SWorld.getBlockMetadata(w, x, y, z));
        SWorld.setBlockWithNotify(w, x, y, z, 0);
    }
    public BlockSnowBlock(net.minecraft.core.block.Block<?> b, int id, int tex) { super(b, id, tex); }
}
