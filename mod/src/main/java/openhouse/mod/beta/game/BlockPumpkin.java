package openhouse.mod.beta.game;

import net.minecraft.core.entity.Mob;
import net.minecraft.core.world.World;
import openhouse.mod.beta.SWorld;

public class BlockPumpkin extends Block {
    public BlockPumpkin(int id, int tex, boolean lit) { super(id, Material.pumpkin); blockIndexInTexture = tex; blockType = lit; setTickOnLoad(true); }
    public boolean blockType;
    @Override public int getBlockTextureFromSideAndMetadata(int side, int meta) {
        if (side <= 1) return blockIndexInTexture;
        boolean face = meta == 2 && side == 2 || meta == 3 && side == 5 || meta == 0 && side == 3 || meta == 1 && side == 4;
        return face ? blockIndexInTexture + (blockType ? 18 : 17) : blockIndexInTexture + 16;
    }
    @Override public int getBlockTextureFromSide(int side) { return side <= 1 ? blockIndexInTexture : side == 3 ? blockIndexInTexture + 17 : blockIndexInTexture + 16; }
    @Override public void onBlockPlacedBy(World w, int x, int y, int z, Mob m) { SWorld.setBlockMetadataWithNotify(w, x, y, z, net.minecraft.core.util.helper.MathHelper.floor(m.yRot * 4.0F / 360.0F + 2.5) & 3); }
    @Override public boolean canPlaceBlockAt(World w, int x, int y, int z) { return super.canPlaceBlockAt(w, x, y, z) && (view || SWorld.isBlockNormalCube(w, x, y - 1, z)); }
    public BlockPumpkin(net.minecraft.core.block.Block<?> b, int id, int tex) { super(b, id, tex); blockType = id == 91; }
}
