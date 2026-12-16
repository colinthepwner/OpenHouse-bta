package openhouse.mod.beta.game;

import java.util.Random;

public class BlockMobSpawner extends BlockContainer {
    public BlockMobSpawner(int id, int tex) { super(id, tex, Material.rock); TileEntityMobSpawner.known(); }
    @Override public net.minecraft.core.block.entity.TileEntity getBlockEntity() { return view ? new net.minecraft.core.block.entity.TileEntityMobSpawner() : new TileEntityMobSpawner(); }
    @Override public int idDropped(int meta, Random r) { return 0; }
    @Override public int quantityDropped(Random r) { return 0; }
    @Override public boolean isOpaqueCube() { return false; }
    public BlockMobSpawner(net.minecraft.core.block.Block<?> b, int id, int tex) { super(b, id, tex); }
}
