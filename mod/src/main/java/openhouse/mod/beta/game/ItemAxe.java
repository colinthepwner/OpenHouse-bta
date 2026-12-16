package openhouse.mod.beta.game;

public class ItemAxe extends ItemTool {

    public static Block[] blocksEffectiveAgainst = list();
    static Block[] on() { return blocksEffectiveAgainst[0] == null ? blocksEffectiveAgainst = list() : blocksEffectiveAgainst; }
    static Block[] list() { return new Block[]{ Block.planks, Block.bookShelf, Block.wood, Block.chest }; }
    protected ItemAxe(int id, int dmg, EnumToolMaterial mat, Block[] on) { super(id, dmg, mat, on); }
    public ItemAxe(int id, EnumToolMaterial mat) { super(id, 3, mat, on()); }
    @Override protected void view(int beta) { super.view(beta); set(3, EnumToolMaterial.of(beta), on()); }
}
