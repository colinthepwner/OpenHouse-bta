package openhouse.mod.beta.game;

import net.minecraft.core.util.phys.AABB;
import net.minecraft.core.world.World;
import openhouse.mod.beta.SWorld;

public class BlockLadder extends Block {
    public BlockLadder(int id, int tex) { super(id, tex, Material.circuits); }
    @Override public boolean isOpaqueCube() { return false; }
    @Override public boolean renderAsNormalBlock() { return false; }
    @Override public int getRenderType() { return 8; }
    @Override public AABB getCollisionBoundingBoxFromPool(World w, int x, int y, int z) { flat(w, x, y, z); return super.getCollisionBoundingBoxFromPool(w, x, y, z); }
    @Override public AABB getSelectedBoundingBoxFromPool(World w, int x, int y, int z) { flat(w, x, y, z); return super.getSelectedBoundingBoxFromPool(w, x, y, z); }
    private void flat(World w, int x, int y, int z) {
        switch (SWorld.getBlockMetadata(w, x, y, z)) {
            case 2: setBlockBounds(0.0F, 0.0F, 0.875F, 1.0F, 1.0F, 1.0F); break;
            case 3: setBlockBounds(0.0F, 0.0F, 0.0F, 1.0F, 1.0F, 0.125F); break;
            case 4: setBlockBounds(0.875F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F); break;
            case 5: setBlockBounds(0.0F, 0.0F, 0.0F, 0.125F, 1.0F, 1.0F);
        }
    }
    @Override public boolean canPlaceBlockAt(World w, int x, int y, int z) { return view ? super.canPlaceBlockAt(w, x, y, z) : Hung.any(w, x, y, z); }
    @Override public void onBlockPlaced(World w, int x, int y, int z, int side) {
        int m = SWorld.getBlockMetadata(w, x, y, z);
        for (int s = 2; s < 6; s++) if ((m == 0 || side == s) && Hung.on(w, x, y, z, 6 - s)) m = s;
        SWorld.setBlockMetadataWithNotify(w, x, y, z, m);
    }
    @Override public void onNeighborBlockChange(World w, int x, int y, int z, int id) {
        int m = SWorld.getBlockMetadata(w, x, y, z);
        if (view) super.onNeighborBlockChange(w, x, y, z, id);
        else if (m < 2 || m > 5 || !Hung.on(w, x, y, z, 6 - m)) Hung.fall(this, w, x, y, z);
    }
    public BlockLadder(net.minecraft.core.block.Block<?> b, int id, int tex) { super(b, id, tex); }
}
