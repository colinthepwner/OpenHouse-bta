package openhouse.mod.beta.game;

import java.util.Random;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.util.phys.AABB;
import net.minecraft.core.world.World;
import net.minecraft.core.world.WorldSource;
import openhouse.mod.beta.SWorld;

public class BlockCake extends Block {
    public BlockCake(int id, int tex) { super(id, tex, Material.cakeMaterial); setTickOnLoad(true); }
    @Override public boolean isOpaqueCube() { return false; }
    @Override public boolean renderAsNormalBlock() { return false; }
    @Override public int quantityDropped(Random r) { return 0; }
    @Override public int idDropped(int meta, Random r) { return 0; }
    @Override public void setBlockBoundsBasedOnState(WorldSource w, int x, int y, int z) { setBlockBounds((1 + SWorld.getBlockMetadata(w, x, y, z) * 2) / 16.0F, 0.0F, 0.0625F, 0.9375F, 0.5F, 0.9375F); }
    @Override public void setBlockBoundsForItemRender() { setBlockBounds(0.0625F, 0.0F, 0.0625F, 0.9375F, 0.5F, 0.9375F); }
    @Override public AABB getCollisionBoundingBoxFromPool(World w, int x, int y, int z) { return AABB.getPermanentBB(x + (1 + SWorld.getBlockMetadata(w, x, y, z) * 2) / 16.0, y, z + 0.0625, x + 0.9375, y + 0.4375, z + 0.9375); }
    @Override public AABB getSelectedBoundingBoxFromPool(World w, int x, int y, int z) { setBlockBoundsBasedOnState(w, x, y, z); return super.getSelectedBoundingBoxFromPool(w, x, y, z); }
    @Override public int getBlockTextureFromSideAndMetadata(int side, int meta) { return meta > 0 && side == 4 ? blockIndexInTexture + 2 : getBlockTextureFromSide(side); }
    @Override public int getBlockTextureFromSide(int side) { return side == 1 ? blockIndexInTexture : side == 0 ? blockIndexInTexture + 3 : blockIndexInTexture + 1; }
    @Override public void onBlockClicked(World w, int x, int y, int z, Player p) { if (view) super.onBlockClicked(w, x, y, z, p); else blockActivated(w, x, y, z, p); }
    @Override public boolean blockActivated(World w, int x, int y, int z, Player p) {
        if (view) return super.blockActivated(w, x, y, z, p);
        if (p.getHealth() >= 20) return true;
        p.heal(3);
        int m = SWorld.getBlockMetadata(w, x, y, z) + 1;
        if (m >= 6) SWorld.setBlockWithNotify(w, x, y, z, 0); else SWorld.setBlockMetadataWithNotify(w, x, y, z, m);
        return true;
    }
    @Override public boolean canPlaceBlockAt(World w, int x, int y, int z) { return super.canPlaceBlockAt(w, x, y, z) && (view || canBlockStay(w, x, y, z)); }
    @Override public boolean canBlockStay(World w, int x, int y, int z) { return view ? super.canBlockStay(w, x, y, z) : SWorld.getBlockMaterial(w, x, y - 1, z).isSolid(); }
    @Override public void onNeighborBlockChange(World w, int x, int y, int z, int id) { if (view) super.onNeighborBlockChange(w, x, y, z, id); else if (!canBlockStay(w, x, y, z)) Hung.fall(this, w, x, y, z); }
    public BlockCake(net.minecraft.core.block.Block<?> b, int id, int tex) { super(b, id, tex); }
}
