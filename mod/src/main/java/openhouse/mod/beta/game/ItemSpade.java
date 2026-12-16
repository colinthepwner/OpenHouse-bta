package openhouse.mod.beta.game;

public class ItemSpade extends ItemTool {

    public static Block[] blocksEffectiveAgainst = list();
    static Block[] on() { return blocksEffectiveAgainst[0] == null ? blocksEffectiveAgainst = list() : blocksEffectiveAgainst; }
    static Block[] list() { return new Block[]{ Block.grass, Block.dirt, Block.sand, Block.gravel, Block.snow, Block.blockSnow, Block.blockClay, Block.tilledField }; }
    protected ItemSpade(int id, int dmg, EnumToolMaterial mat, Block[] on) { super(id, dmg, mat, on); }
    public ItemSpade(int id, EnumToolMaterial mat) { super(id, 1, mat, on()); }
    @Override protected void view(int beta) { super.view(beta); set(1, EnumToolMaterial.of(beta), on()); }
    @Override public boolean canHarvestBlock(Block b) { return b == Block.snow || b == Block.blockSnow; }
}
