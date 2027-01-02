package openhouse.mod.beta.forge;

import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.Item;
import net.minecraft.core.item.ItemStack;
import openhouse.mod.beta.Beta;
import openhouse.mod.beta.SItem;
import openhouse.mod.beta.SItemStack;
import openhouse.mod.beta.game.Block;
import openhouse.mod.beta.game.EnumStatus;
import openhouse.mod.beta.game.IInventory;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class ForgeHooks {

    public static final int majorVersion = 1, minorVersion = 0, revisionVersion = 6;

    static final List<ICraftingHandler> crafters = new ArrayList<>();
    static final List<IDestroyToolHandler> tool_breaks = new ArrayList<>();
    static final List<ISleepHandler> sleepers = new ArrayList<>();

    public static void onTakenFromCrafting(Player p, ItemStack s, IInventory grid) {
        for (ICraftingHandler h : crafters) try { h.onTakenFromCrafting(p, s, grid); } catch (Throwable t) { Beta.log_once("crafting handler " + h.getClass().getName() + ": " + t); }
    }
    public static void onDestroyCurrentItem(Player p, ItemStack s) {
        for (IDestroyToolHandler h : tool_breaks) try { h.onDestroyCurrentItem(p, s); } catch (Throwable t) { Beta.log_once("tool handler " + h.getClass().getName() + ": " + t); }
    }
    public static EnumStatus sleepInBedAt(Player p, int x, int y, int z) {
        for (ISleepHandler h : sleepers) try { EnumStatus e = h.sleepInBedAt(p, x, y, z); if (e != null) return e; } catch (Throwable t) { Beta.log_once("sleep handler " + h.getClass().getName() + ": " + t); }
        return null;
    }

    public static ArmorProperties special_armor(Player p, int dmg) {
        ArmorProperties left = null;
        for (ItemStack s : p.inventory.armorInventory) {
            if (s == null || !(s.getItem() instanceof ISpecialArmor)) continue;
            if (left == null) left = new ArmorProperties(dmg, true);
            try {
                ArmorProperties a = ((ISpecialArmor) s.getItem()).getProperties(p, dmg, left.damageRemove);
                left.damageRemove -= a.damageRemove;
                left.allowRegularComputation &= a.allowRegularComputation;
            } catch (Throwable t) { Beta.log_once("armor " + s.getItem().getClass().getName() + ": " + t); }
        }
        return left;
    }

    public static boolean any_replace;
    public static boolean any_crafter() { return !crafters.isEmpty(); }
    public static boolean any_sleeper() { return !sleepers.isEmpty(); }
    public static boolean any_tool_break() { return !tool_breaks.isEmpty(); }
    public static boolean any_bucket() { return !MinecraftForge.buckets.isEmpty(); }

    static HashMap<Integer, List<Object>> toolClasses = new HashMap<>();
    static HashMap<List<Object>, Integer> toolHarvestLevels = new HashMap<>();
    static HashSet<List<Object>> toolEffectiveness = new HashSet<>();
    static boolean tools;

    public static final List<java.util.function.BiConsumer<Integer, Integer>> on_renum = new java.util.concurrent.CopyOnWriteArrayList<>();
    public static void renum(int old, int now) {
        List<Object> c = toolClasses.remove(old);
        if (c != null) toolClasses.put(now, c);
        for (java.util.function.BiConsumer<Integer, Integer> f : on_renum) f.accept(old, now);
    }

    static List<Object> cls(ItemStack s) { return s == null ? null : toolClasses.get(SItemStack.get_itemID(s)); }
    static ItemStack held(Player p) { return p == null ? null : p.inventory.getCurrentItem(); }

    static final Set<Integer> own = new HashSet<>();
    public static boolean on(Block b) { return own.contains(b.blockID); }

    public static int last_meta;
    public static Boolean harvest(Block b, Player p) {
        if (b.view) return null;
        return on(b) || b.own_harvest() ? (Boolean) b.canHarvestBlock(p, last_meta) : null;
    }

    public static boolean canHarvestBlock(Block b, Player p, int meta) {
        if (b.blockMaterial.getIsHarvestable()) return true;
        ItemStack s = held(p);
        if (s == null) return false;
        List<Object> c = cls(s);
        Integer want = c == null ? null : toolHarvestLevels.get(MinecraftForge.key(b, meta, (String) c.get(0)));

        return want != null ? want <= (Integer) c.get(1) : s.canHarvestBlock(p, b.block);
    }
    public static boolean canToolHarvestBlock(Block b, int meta, ItemStack s) {
        List<Object> c = cls(s);
        Integer want = c == null ? null : toolHarvestLevels.get(MinecraftForge.key(b, meta, (String) c.get(0)));
        return want != null && want <= (Integer) c.get(1);
    }
    public static float blockStrength(Block b, Player p, int meta) {
        float h = b.getHardness(meta);
        if (h < 0.0F) return 0.0F;
        if (!b.canHarvestBlock(p, meta)) return 1.0F / h / 100.0F;
        ItemStack s = held(p);
        float f = s == null ? 1.0F : p.getCurrentPlayerStrVsBlock(b.block);

        if (s != null && f <= 1.0F && isToolEffective(s, b, meta)) f = Math.max(f, speed(s));
        return f / h / 30.0F;
    }
    public static boolean isToolEffective(ItemStack s, Block b, int meta) {
        List<Object> c = cls(s);
        return c != null && toolEffectiveness.contains(MinecraftForge.key(b, meta, (String) c.get(0)));
    }
    static float speed(ItemStack s) {
        Item it = s.getItem();
        if (it instanceof net.minecraft.core.item.tool.ItemTool) return ((net.minecraft.core.item.tool.ItemTool) it).getMaterial().getEfficiency(false);
        return 1.0F;
    }

    static void init_tools() {
        if (tools) return;
        tools = true;
        String[] kind = { "shovel", "pickaxe", "axe" };

        int[][] tier = { { 269, 0 }, { 273, 1 }, { 256, 2 }, { 284, 0 }, { 277, 3 } };
        for (int[] t : tier) for (int k = 0; k < 3; k++) { Item it = SItem.item(t[0] + k); if (it != null) MinecraftForge.setToolClass(it, kind[k], t[1]); }
        Block[] zero = { Block.cobblestone, Block.stairDouble, Block.stairSingle, Block.stone, Block.sandStone, Block.cobblestoneMossy, Block.oreCoal, Block.ice, Block.netherrack };
        for (Block b : zero) if (b != null) MinecraftForge.setBlockHarvestLevel(b, "pickaxe", 0);
        int[][] lv = { { 49, 3 }, { 56, 2 }, { 57, 2 }, { 14, 2 }, { 41, 2 }, { 15, 1 }, { 42, 1 }, { 21, 1 }, { 22, 1 }, { 73, 2 }, { 74, 2 } };
        for (int[] l : lv) if (Block.blocksList[l[0]] != null) MinecraftForge.setBlockHarvestLevel(Block.blocksList[l[0]], "pickaxe", l[1]);
        for (int b : new int[] { 73, 74 }) if (Block.blocksList[b] != null) MinecraftForge.removeBlockEffectiveness(Block.blocksList[b], "pickaxe");
    }
}
