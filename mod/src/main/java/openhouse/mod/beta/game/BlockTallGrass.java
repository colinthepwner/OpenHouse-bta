package openhouse.mod.beta.game;

import java.util.Random;
import net.minecraft.core.world.WorldSource;
import openhouse.mod.beta.SWorld;

public class BlockTallGrass extends BlockFlower {
    public BlockTallGrass(int id, int tex) { super(id, tex); setBlockBounds(0.1F, 0.0F, 0.1F, 0.9F, 0.8F, 0.9F); }
    @Override public int getBlockTextureFromSideAndMetadata(int side, int meta) { return meta == 1 ? blockIndexInTexture : meta == 2 ? blockIndexInTexture + 17 : meta == 0 ? blockIndexInTexture + 16 : blockIndexInTexture; }
    @Override public int getRenderColor(int meta) { return meta == 0 ? 0xFFFFFF : ColorizerFoliage.method_1083(); }
    @Override public int colorMultiplier(WorldSource w, int x, int y, int z) { return SWorld.getBlockMetadata(w, x, y, z) == 0 ? 0xFFFFFF : ColorizerGrass.at(w, x, y, z); }
    @Override public int idDropped(int meta, Random r) { return r.nextInt(8) == 0 ? 295 : -1; }
    public BlockTallGrass(net.minecraft.core.block.Block<?> b, int id, int tex) { super(b, id, tex); }
}
