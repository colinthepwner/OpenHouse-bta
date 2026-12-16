package openhouse.mod.beta.game;

public class ItemLeaves extends ItemBlock {
    public ItemLeaves(int id) { super(id); setMaxDamage(0); setHasSubtypes(true); }
    @Override public int getIconFromDamage(int d) { return Block.leaves.getBlockTextureFromSideAndMetadata(0, d); }
    @Override public int getPlacedBlockMetadata(int d) { return d | 8; }
    @Override public int getColorFromDamage(int d) { return (d & 1) == 1 ? ColorizerFoliage.getFoliageColorPine() : (d & 2) == 2 ? ColorizerFoliage.getFoliageColorBirch() : ColorizerFoliage.method_1083(); }
}
