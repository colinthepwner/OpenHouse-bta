package openhouse.mod.beta.game;

public class ItemPickaxe extends ItemTool {

    public static Block[] blocksEffectiveAgainst = list();
    static Block[] on() { return blocksEffectiveAgainst[0] == null ? blocksEffectiveAgainst = list() : blocksEffectiveAgainst; }
    static Block[] list() {
        return new Block[]{ Block.cobblestone, Block.stairDouble, Block.stairSingle, Block.stone, Block.sandStone, Block.cobblestoneMossy, Block.oreIron, Block.blockSteel,
            Block.oreCoal, Block.blockGold, Block.oreGold, Block.oreDiamond, Block.blockDiamond, Block.ice, Block.netherrack, Block.oreLapis, Block.blockLapis };
    }
    protected ItemPickaxe(int id, int dmg, EnumToolMaterial mat, Block[] on) { super(id, dmg, mat, on); }
    public ItemPickaxe(int id, EnumToolMaterial mat) { super(id, 2, mat, on()); }
    @Override protected void view(int beta) { super.view(beta); set(2, EnumToolMaterial.of(beta), on()); }

    @Override public boolean canHarvestBlock(Block b) { return can(toolMaterial.getHarvestLevel(), b); }

    public static boolean can(int lvl, Block b) {
        if (b == null) return false;
        if (b == Block.obsidian) return lvl == 3;
        if (b == Block.blockDiamond || b == Block.oreDiamond || b == Block.blockGold || b == Block.oreGold || b == Block.oreRedstone || b == Block.oreRedstoneGlowing) return lvl >= 2;
        if (b == Block.blockSteel || b == Block.oreIron || b == Block.blockLapis || b == Block.oreLapis) return lvl >= 1;
        return b.blockMaterial == Material.rock || b.blockMaterial == Material.iron;
    }
}
