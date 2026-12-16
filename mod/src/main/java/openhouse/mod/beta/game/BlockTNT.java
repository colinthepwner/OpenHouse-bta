package openhouse.mod.beta.game;

import java.util.Random;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.world.World;
import openhouse.mod.beta.SItemStack;
import openhouse.mod.beta.SWorld;

public class BlockTNT extends Block {
    public BlockTNT(int id, int tex) { super(id, tex, Material.tnt); }
    @Override public int getBlockTextureFromSide(int side) { return side == 0 ? blockIndexInTexture + 2 : side == 1 ? blockIndexInTexture + 1 : blockIndexInTexture; }
    @Override public void onBlockAdded(World w, int x, int y, int z) { if (!view) power(w, x, y, z); }
    @Override public void onNeighborBlockChange(World w, int x, int y, int z, int id) { if (!view && id > 0 && id < 256 && Block.blocksList[id] != null && Block.blocksList[id].canProvidePower()) power(w, x, y, z); }
    private void power(World w, int x, int y, int z) {
        if (!SWorld.isBlockIndirectlyGettingPowered(w, x, y, z)) return;
        onBlockDestroyedByPlayer(w, x, y, z, 1);
        SWorld.setBlockWithNotify(w, x, y, z, 0);
    }
    @Override public int quantityDropped(Random r) { return 0; }
    @Override public void onBlockDestroyedByExplosion(World w, int x, int y, int z) {
        net.minecraft.core.entity.EntityPrimedTNT e = new net.minecraft.core.entity.EntityPrimedTNT(w, x + 0.5, y + 0.5, z + 0.5);
        e.fuse = w.rand.nextInt(e.fuse / 4) + e.fuse / 8;
        w.entityJoinedWorld(e);
    }
    @Override public void onBlockDestroyedByPlayer(World w, int x, int y, int z, int meta) {
        if (w.isClientSide) return;
        if ((meta & 1) == 0) { dropBlockAsItem_do(w, x, y, z, SItemStack.make(Block.tnt.blockID, 1, 0)); return; }
        net.minecraft.core.entity.EntityPrimedTNT e = new net.minecraft.core.entity.EntityPrimedTNT(w, x + 0.5, y + 0.5, z + 0.5);
        w.entityJoinedWorld(e);
        SWorld.playSoundAtEntity(w, e, "random.fuse", 1.0F, 1.0F);
    }
    @Override public void onBlockClicked(World w, int x, int y, int z, Player p) {
        net.minecraft.core.item.ItemStack s = p.inventory.getCurrentItem();
        if (!view && s != null && SItemStack.get_itemID(s) == 259) SWorld.setBlockMetadata(w, x, y, z, 1);
        super.onBlockClicked(w, x, y, z, p);
    }
    public BlockTNT(net.minecraft.core.block.Block<?> b, int id, int tex) { super(b, id, tex); }
}
