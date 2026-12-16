package openhouse.mod.beta.game;

import java.util.Random;
import net.minecraft.core.util.phys.AABB;
import net.minecraft.core.world.World;
import net.minecraft.core.world.WorldSource;
import openhouse.mod.beta.SWorld;

public class BlockSign extends BlockContainer {
    public BlockSign(int id, Class<?> te, boolean post) { super(id, Material.wood); isFreestanding = post; signEntityClass = te; blockIndexInTexture = 4; setBlockBounds(0.25F, 0.0F, 0.25F, 0.75F, 1.0F, 0.75F); }
    @Override public net.minecraft.core.block.entity.TileEntity getBlockEntity() { return make_te(); }
    public boolean isFreestanding;
    public Class<?> signEntityClass;
    private net.minecraft.core.block.entity.TileEntity make_te() {
        try { return (net.minecraft.core.block.entity.TileEntity) signEntityClass.getConstructor().newInstance(); } catch (ReflectiveOperationException e) { throw new RuntimeException(e); }
    }
    @Override public void setBlockBoundsBasedOnState(WorldSource w, int x, int y, int z) {
        if (isFreestanding) return;
        switch (SWorld.getBlockMetadata(w, x, y, z)) {
            case 2: setBlockBounds(0.0F, 0.28125F, 0.875F, 1.0F, 0.78125F, 1.0F); break;
            case 3: setBlockBounds(0.0F, 0.28125F, 0.0F, 1.0F, 0.78125F, 0.125F); break;
            case 4: setBlockBounds(0.875F, 0.28125F, 0.0F, 1.0F, 0.78125F, 1.0F); break;
            case 5: setBlockBounds(0.0F, 0.28125F, 0.0F, 0.125F, 0.78125F, 1.0F); break;
            default: setBlockBounds(0.0F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F);
        }
    }
    @Override public AABB getSelectedBoundingBoxFromPool(World w, int x, int y, int z) { setBlockBoundsBasedOnState(w, x, y, z); return super.getSelectedBoundingBoxFromPool(w, x, y, z); }
    @Override public AABB getCollisionBoundingBoxFromPool(World w, int x, int y, int z) { return null; }
    @Override public boolean isOpaqueCube() { return false; }
    @Override public boolean renderAsNormalBlock() { return false; }
    @Override public int getRenderType() { return -1; }
    @Override public int idDropped(int meta, Random r) { return 323; }
    @Override public void onNeighborBlockChange(World w, int x, int y, int z, int id) {
        if (view) { super.onNeighborBlockChange(w, x, y, z, id); return; }
        int m = SWorld.getBlockMetadata(w, x, y, z);
        boolean up = isFreestanding ? SWorld.getBlockMaterial(w, x, y - 1, z).isSolid()
            : m >= 2 && m <= 5 && SWorld.getBlockMaterial(w, m == 4 ? x + 1 : m == 5 ? x - 1 : x, y, m == 2 ? z + 1 : m == 3 ? z - 1 : z).isSolid();
        if (!up) Hung.fall(this, w, x, y, z);
    }
    public BlockSign(net.minecraft.core.block.Block<?> b, int id, int tex) { super(b, id, tex); isFreestanding = id == 63; signEntityClass = net.minecraft.core.block.entity.TileEntitySign.class; }
}
