package openhouse.mod.beta.game;

public class ItemPiston extends ItemBlock {
    public ItemPiston(int id) { super(id); }
    @Override public int getPlacedBlockMetadata(int d) { return 7; }
}
