package openhouse.mod.beta.game;

import java.util.Random;
import net.minecraft.core.world.World;
import net.minecraft.core.world.WorldSource;
import openhouse.mod.beta.SWorld;

public class BlockGrass extends Block {
    public BlockGrass(int id) { super(id, Material.grassMaterial); blockIndexInTexture = 3; setTickOnLoad(true); }
    @Override public int getBlockTextureFromSideAndMetadata(int side, int meta) { return side == 1 ? 0 : side == 0 ? 2 : 3; }
    @Override public int getBlockTexture(WorldSource w, int x, int y, int z, int side) {
        if (side <= 1) return side == 1 ? 0 : 2;
        Material m = SWorld.getBlockMaterial(w, x, y + 1, z);
        return m == Material.snow || m == Material.builtSnow ? 68 : 3;
    }
    @Override public int colorMultiplier(WorldSource w, int x, int y, int z) { return ColorizerGrass.at(w, x, y, z); }
    @Override public void updateTick(World w, int x, int y, int z, Random r) {
        if (view) { super.updateTick(w, x, y, z, r); return; }
        if (w.isClientSide) return;
        if (SWorld.getBlockLightValue(w, x, y + 1, z) < 4 && dark(w, x, y + 1, z)) {
            if (r.nextInt(4) == 0) SWorld.setBlockWithNotify(w, x, y, z, Block.dirt.blockID);
        } else if (SWorld.getBlockLightValue(w, x, y + 1, z) >= 9) {
            int a = x + r.nextInt(3) - 1, b = y + r.nextInt(5) - 3, c = z + r.nextInt(3) - 1;
            if (SWorld.getBlockId(w, a, b, c) == Block.dirt.blockID && SWorld.getBlockLightValue(w, a, b + 1, c) >= 4 && !dark(w, a, b + 1, c)) SWorld.setBlockWithNotify(w, a, b, c, Block.grass.blockID);
        }
    }
    private static boolean dark(World w, int x, int y, int z) { return Block.lightOpacity[SWorld.getBlockId(w, x, y, z)] > 2; }
    @Override public int idDropped(int meta, Random r) { return Block.dirt.blockID; }
    public BlockGrass(net.minecraft.core.block.Block<?> b, int id, int tex) { super(b, id, tex); }
}
