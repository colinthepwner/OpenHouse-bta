package openhouse.mod.beta.game;

import java.util.Random;

public class BlockOre extends Block {
    public BlockOre(int id, int tex) { super(id, tex, Material.rock); }
    @Override public int idDropped(int meta, Random r) { return blockID == Block.oreCoal.blockID ? 263 : blockID == Block.oreDiamond.blockID ? 264 : blockID == Block.oreLapis.blockID ? 351 : blockID; }
    @Override public int quantityDropped(Random r) { return blockID == Block.oreLapis.blockID ? 4 + r.nextInt(5) : 1; }
    @Override public int damageDropped(int meta) { return blockID == Block.oreLapis.blockID ? 4 : 0; }
    public BlockOre(net.minecraft.core.block.Block<?> b, int id, int tex) { super(b, id, tex); }
}
