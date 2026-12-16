package openhouse.mod.beta.game;

public class ItemSapling extends ItemBlock {
    public ItemSapling(int id) { super(id); setMaxDamage(0); setHasSubtypes(true); }
    @Override public int getIconFromDamage(int d) { return Block.sapling.getBlockTextureFromSideAndMetadata(0, d); }
    @Override public int getPlacedBlockMetadata(int d) { return d; }
}
