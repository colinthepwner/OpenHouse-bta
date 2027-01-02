package openhouse.mod.beta.game;

import net.minecraft.core.entity.Entity;
import net.minecraft.core.entity.Mob;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.util.helper.Side;
import net.minecraft.core.world.World;
import net.minecraft.core.world.pos.TilePosc;
import openhouse.mod.beta.Beta;

public class Item extends net.minecraft.core.item.Item {
    public int shiftedIndex;
    public int lost;
    public int iconIndex;
    public boolean bFull3D, hasSubtypes;
    public int max_dmg;
    public String itemName;
    public static java.util.Random itemRand = new java.util.Random();

    public Item(int id) {
        this(256 + id, tag(256 + id));
    }
    private Item(int beta, String tag) {
        super("beta_" + Beta.mod + ".i" + tag, "beta_" + Beta.mod + ":item/i" + tag, make_id(beta, tag));
        shiftedIndex = beta;
        mine(beta, id);
    }

    Item(int beta, net.minecraft.core.util.collection.NamespaceID ns, String key, int bta) {
        super(ns, key, bta);
        shiftedIndex = beta;
        mine(beta, bta);
    }

    public net.minecraft.core.item.Item van;
    protected void view(int beta) { }
    public static Item view_of(Class<? extends Item> kind, net.minecraft.core.item.Item van, int beta, int icon) {
        Item v = openhouse.mod.beta.Peek.blank(kind, van);
        v.van = van; v.shiftedIndex = beta; v.iconIndex = icon;
        v.hasSubtypes = van.getHasSubtypes(); v.max_dmg = van.getMaxDamage(); v.itemName = van.getKey();
        v.view(beta);
        return v;
    }
    private void mine(int beta, int bta) {
        OWN.add(this);
        Beta.own_item(beta, bta);
        openhouse.mod.beta.SItem.put(beta, this);
    }

    public static final java.util.List<Item> OWN = java.util.Collections.synchronizedList(new java.util.ArrayList<>());

    public static java.util.List<Item> own() { synchronized (OWN) { return new java.util.ArrayList<>(OWN); } }

    private static final java.util.Map<String, Integer> TIMES = new java.util.HashMap<>();
    private static synchronized String tag(int beta) {
        int n = TIMES.merge(Beta.mod + ":" + beta, 1, Integer::sum);
        return n == 1 ? "" + beta : beta + "_" + n;
    }
    static int make_id(int beta, String tag) {
        if (beta < 256 || beta >= 32000) throw new IllegalArgumentException("Item id " + beta + " is outside beta's 256-31999");
        int t = Beta.item_to_bta(beta);
        Item had = t > 0 && t < net.minecraft.core.item.Item.itemsList.length && net.minecraft.core.item.Item.itemsList[t] instanceof Item ? (Item) net.minecraft.core.item.Item.itemsList[t] : null;
        if (had == null && t > 0 && t < net.minecraft.core.item.Item.itemsList.length && net.minecraft.core.item.Item.itemsList[t] != null)
            { openhouse.mod.beta.SItem.was(beta, net.minecraft.core.item.Item.itemsList[t]); Beta.log("item " + beta + " of " + Beta.mod + " takes a beta number a vanilla item has (" + net.minecraft.core.item.Item.itemsList[t].getKey() + ")"); }
        boolean[] taken = new boolean[net.minecraft.core.item.Item.itemsList.length];
        for (int i = 0; i < taken.length; i++) taken[i] = net.minecraft.core.item.Item.itemsList[i] != null || i < 20000;
        int id = Beta.bta_id("item", "beta_" + Beta.mod + ":" + tag, 20000, taken.length, taken);
        if (had != null) {

            int n = had.shiftedIndex == beta && openhouse.mod.beta.SItem.just_his(beta, had) ? Beta.moved_item(had.namespaceID.toString()) : 0;
            if (n > 0) {
                if (had.lost == 0) had.lost = beta;
                had.shiftedIndex = n;
                Beta.own_item(n, had.id); openhouse.mod.beta.SItem.put(n, had);
                openhouse.mod.beta.forge.ForgeHooks.renum(beta, n);
            }
            Beta.log("item " + beta + " of " + Beta.mod + ": " + had.itemName + " had that number too" + (n > 0 ? ", it's " + n + " now" : ""));
        }
        return id;
    }

    public Item setIconIndex(int i) { iconIndex = i; return this; }
    public Item setIconCoord(int x, int y) { iconIndex = x + y * 16; return this; }
    public int getIconFromDamage(int d) { return iconIndex; }
    public final int getIconIndex(ItemStack s) { return getIconFromDamage(s == null ? 0 : openhouse.mod.beta.SItemStack.get_itemDamage(s)); }
    public boolean onItemUse(ItemStack s, Player p, World w, int x, int y, int z, int side) { return van != null && openhouse.mod.beta.SItem.onItemUse(van, s, p, w, x, y, z, side); }
    public float getStrVsBlock(ItemStack s, Block b) { return 1.0F; }
    public float getStrVsBlock(ItemStack s, Block b, int meta) { return getStrVsBlock(s, b); }
    public ItemStack onItemRightClick(ItemStack s, World w, Player p) { return van != null ? openhouse.mod.beta.SItem.onItemRightClick(van, s, w, p) : s; }
    public int getItemStackLimit() { return getItemStackLimit(null); }
    public int getPlacedBlockMetadata(int d) { return 0; }
    public Item setHasSubtypes(boolean b) { hasSubtypes = b; return this; }
    @Override public boolean getHasSubtypes() { return hasSubtypes; }
    public Item setMaxDamage(int d) { max_dmg = d; return this; }
    @Override public int getMaxDamage() { return max_dmg; }
    @Override public boolean isDamagable() { return max_dmg > 0 && !hasSubtypes; }
    public boolean onBlockDestroyed(ItemStack s, int id, int x, int y, int z, Mob m) { return false; }
    public int getDamageVsEntity(Entity e) { return 1; }
    public boolean canHarvestBlock(Block b) { return false; }
    public void saddleEntity(ItemStack s, Mob m) { }
    public Item setFull3D() { bFull3D = true; return this; }
    public boolean isFull3D() { return bFull3D; }
    public boolean shouldRotateAroundWhenRendering() { return false; }
    public Item setItemName(String n) { itemName = "item." + n; openhouse.mod.beta.ml.ModLoader.named(this, itemName); return this; }
    public String getItemName() { return itemName; }
    public String getItemNameIS(ItemStack s) { return itemName; }

    @Override public String getLanguageKey(ItemStack s) {
        String n = null;
        try { n = getItemNameIS(s); } catch (Throwable ignored) { }
        return n != null && openhouse.mod.beta.ml.ModLoader.has_name(n) ? n : super.getLanguageKey(s);
    }
    public int getColorFromDamage(int d) { return 0xFFFFFF; }
    public void onUpdate(ItemStack s, World w, Entity e, int slot, boolean held) { }
    public void onCreated(ItemStack s, World w, Player p) { }
    public boolean method_445() { return false; }

    @Override public boolean onUseOnBlock(ItemStack s, World w, Player p, TilePosc pos, Side side, double hx, double hy) {
        boolean echo = w != null && w.isClientSide;
        if (echo) ECHO.set(ECHO.get() + 1);
        Player was = openhouse.mod.beta.Dims.by(p);
        try {

            if (p != null && p.isSneaking() && this instanceof openhouse.mod.beta.forge.IUseItemFirst && ((openhouse.mod.beta.forge.IUseItemFirst) this).onItemUseFirst(s, p, w, pos.x(), pos.y(), pos.z(), side == null ? 1 : side.id)) return true;
            return onItemUse(s, p, w, pos.x(), pos.y(), pos.z(), side == null ? 1 : side.id);
        }
        finally { openhouse.mod.beta.Dims.done(was); if (echo) ECHO.set(ECHO.get() - 1); }
    }
    @Override public ItemStack onUse(ItemStack s, World w, Player p) {
        boolean echo = w != null && w.isClientSide;
        if (echo) ECHO.set(ECHO.get() + 1);
        Player was = openhouse.mod.beta.Dims.by(p);
        try { return onItemRightClick(s, w, p); }
        finally { openhouse.mod.beta.Dims.done(was); if (echo) ECHO.set(ECHO.get() - 1); }
    }
    public static final ThreadLocal<Integer> ECHO = ThreadLocal.withInitial(() -> 0);
    @Override public float getStrVsBlock(ItemStack s, net.minecraft.core.block.Block<?> b) {
        Block bb = b == null ? null : Block.blocksList[Beta.to_beta(b.id()) & 255];
        return bb == null ? 1.0F : getStrVsBlock(s, bb);
    }
    @Override public boolean onBlockDestroyed(ItemStack s, World w, Mob m, net.minecraft.core.block.Block<?> b, TilePosc pos, Side side) {
        return onBlockDestroyed(s, b == null ? 0 : Beta.to_beta(b.id()), pos.x(), pos.y(), pos.z(), m);
    }
    @Override public int getDamageVsEntity(ItemStack s, Entity e) { return getDamageVsEntity(e); }
    @Override public boolean canHarvestBlock(ItemStack s, Mob m, net.minecraft.core.block.Block<?> b) {
        Block bb = b == null ? null : Block.blocksList[Beta.to_beta(b.id()) & 255];
        return bb != null && canHarvestBlock(bb);
    }
    @Override public boolean useOnEntity(ItemStack s, Player p, Mob m) { saddleEntity(s, m); return false; }
    @Override public void inventoryTick(ItemStack s, World w, Entity e, int slot, boolean held) { if (slot < 100) onUpdate(s, w, e, slot, held); }
    @Override public void onCraftedBy(ItemStack s, World w, Player p) { onCreated(s, w, p); }
    @Override public int getMaxDamageForStack(ItemStack s) { return getMaxDamage(); }

    @Override public String toString() { return "beta item " + shiftedIndex + (itemName != null ? " " + itemName : ""); }

}
