package openhouse.mod.beta.game;

import net.minecraft.core.entity.Entity;
import net.minecraft.core.entity.Mob;
import net.minecraft.core.item.ItemStack;
import openhouse.mod.beta.ml.BlockHarvestPower;
import openhouse.mod.beta.ml.Tool;
import openhouse.mod.beta.ml.ToolBase;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.block.tag.BlockTags;

public class ItemTool extends Tool {
    public Block[] blocksEffectiveAgainst;
    public float efficiencyOnProperMaterial;
    public int damageVsEntity;
    public EnumToolMaterial toolMaterial;

    public ItemTool(int id, int dmg, EnumToolMaterial mat, Block[] on) {
        super(false, null, id, mat.getMaxUses(), 0, 0, 0);
        set(dmg, mat, on);
    }
    void set(int dmg, EnumToolMaterial mat, Block[] on) {
        toolMaterial = mat; blocksEffectiveAgainst = on;
        efficiencyOnProperMaterial = mat.getEfficiencyOnProperMaterial();
        damageVsEntity = dmg + mat.getDamageVsEntity();
        baseDamage = damageVsEntity; basePower = getToolPower(mat); toolSpeed = efficiencyOnProperMaterial; defaultSpeed = 1;
        mineBlocks = new ArrayList(); mineMaterials = new ArrayList();
        if (on != null) for (Block b : on) if (b != null) mineBlocks.add(new BlockHarvestPower(b.blockID, 0));
        toolBase = getToolBase();
    }

    static void tags() {
        more(ItemAxe.on(), ItemAxe.list(), BlockTags.MINEABLE_BY_AXE);
        more(ItemPickaxe.on(), ItemPickaxe.list(), BlockTags.MINEABLE_BY_PICKAXE);
        more(ItemSpade.on(), ItemSpade.list(), BlockTags.MINEABLE_BY_SHOVEL);
    }
    private static void more(Block[] now, Block[] was, net.minecraft.core.data.tag.Tag<net.minecraft.core.block.Block<?>> t) {
        java.util.List<Block> old = java.util.Arrays.asList(was);
        for (Block b : now) if (b != null && b.block != null && !old.contains(b) && !b.block.hasTag(t)) t.tag(b.block);
    }
    @Override protected void view(int beta) { super.view(beta); set(0, EnumToolMaterial.of(beta), new Block[0]); }

    @Override public float getStrVsBlock(ItemStack s, Block b) {
        if (b != null && blocksEffectiveAgainst != null) for (Block x : blocksEffectiveAgainst) if (x == b) return efficiencyOnProperMaterial;
        return b != null && sapi() && canHarvest(b) ? toolSpeed : 1.0F;
    }

    private Boolean sapi;
    private boolean sapi() {
        if (sapi == null) try { sapi = getClass().getMethod("getToolBase").getDeclaringClass() != ItemTool.class; } catch (NoSuchMethodException e) { sapi = false; }
        return sapi;
    }
    public ToolBase getToolBase() { return this instanceof ItemPickaxe ? ToolBase.Pickaxe : this instanceof ItemAxe ? ToolBase.Axe : this instanceof ItemSpade ? ToolBase.Shovel : null; }
    public static float getToolPower(EnumToolMaterial m) { return m == EnumToolMaterial.EMERALD ? 80 : m == EnumToolMaterial.IRON ? 60 : m == EnumToolMaterial.STONE ? 40 : 20; }

    @Override public boolean canHarvest(Block b) {
        List<Object> l = new ArrayList<>(mineBlocks);
        if (toolBase != null) l.addAll(toolBase.mineBlocks);
        for (Object o : l) if (((BlockHarvestPower) o).blockID == b.blockID) return basePower >= ((BlockHarvestPower) o).percentage;
        if (mineMaterials.contains(b.blockMaterial) || toolBase != null && toolBase.mineMaterials.contains(b.blockMaterial)) return true;
        if (shiftedIndex <= 369) return false;
        Material m = b.blockMaterial;
        if (this instanceof ItemPickaxe) return m == Material.rock || m == Material.ice || m == Material.iron && basePower >= 40;
        if (this instanceof ItemAxe) return m == Material.wood || m == Material.leaves || m == Material.plants || m == Material.cactus || m == Material.pumpkin;
        return this instanceof ItemSpade && (m == Material.grassMaterial || m == Material.ground || m == Material.sand || m == Material.snow || m == Material.builtSnow || m == Material.clay);
    }
    @Override public boolean canHarvestBlock(Block b) { return false; }
    @Override public boolean hitEntity(ItemStack s, Mob hit, Mob by) { s.damageItem(2, by); return true; }
    @Override public boolean onBlockDestroyed(ItemStack s, int id, int x, int y, int z, Mob m) { s.damageItem(1, m); return true; }
    @Override public int getDamageVsEntity(Entity e) { return damageVsEntity; }
    @Override public boolean isFull3D() { return true; }
}
