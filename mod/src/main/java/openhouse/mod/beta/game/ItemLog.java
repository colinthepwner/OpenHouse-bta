package openhouse.mod.beta.game;

public class ItemLog extends ItemBlock {
    public ItemLog(int id) { super(id); setMaxDamage(0); setHasSubtypes(true); }
    @Override public int getIconFromDamage(int d) { return Block.wood.getBlockTextureFromSideAndMetadata(2, d); }
    @Override public int getPlacedBlockMetadata(int d) { return d; }
}
