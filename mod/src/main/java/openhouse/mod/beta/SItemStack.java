package openhouse.mod.beta;

import net.minecraft.core.item.ItemBucket;
import net.minecraft.core.block.Blocks;
import net.minecraft.core.entity.Entity;
import net.minecraft.core.entity.Mob;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.Item;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.world.World;
import openhouse.mod.beta.game.Block;

public final class SItemStack {
    private SItemStack() { }

    public static ItemStack make(Block b) { return make(b, 1, 0); }
    public static ItemStack make(com.mojang.nbt.tags.CompoundTag t) { return ItemStack.readItemStackFromNbt(t); }
    public static ItemStack make(Block b, int n) { return make(b, n, 0); }
    public static ItemStack make(Block b, int n, int meta) {
        if (b == null) return null;
        if (b.view) return make(b.blockID, n, meta);
        return new ItemStack(b.block, n, meta);
    }
    public static ItemStack make(Item it) { return make(it, 1, 0); }
    public static ItemStack make(Item it, int n) { return make(it, n, 0); }
    public static ItemStack make(Item it, int n, int meta) {
        if (it == null) return null;
        if (it instanceof openhouse.mod.beta.game.ItemBucket && full(SItem.get_shiftedIndex(it)) != null) return make(SItem.get_shiftedIndex(it), n, 0);
        return new ItemStack(it, n, meta);
    }

    static net.minecraft.core.util.collection.NamespaceID full(int beta) {
        switch (beta) {
            case 326: return ItemBucket.STATE_WATER;
            case 327: return ItemBucket.STATE_LAVA;
            case 335: return ItemBucket.STATE_MILK;
            default: return null;
        }
    }
    static int bucket_id(ItemStack s) {
        net.minecraft.core.util.collection.NamespaceID st = ItemBucket.getState(s);
        return ItemBucket.STATE_WATER.equals(st) ? 326 : ItemBucket.STATE_LAVA.equals(st) ? 327 : ItemBucket.STATE_MILK.equals(st) ? 335 : 325;
    }
    public static ItemStack make(int id, int n, int meta) {
        if (id > 0 && id < Beta.NB) {
            int t = Beta.to_bta(id, meta);
            if (t <= 0 || Blocks.blocksList[t] == null) { Beta.gap("item stack of unknown beta block " + id); return nothing(n); }
            return new ItemStack(t, n, Beta.to_bta_meta(id, meta));
        }
        if (full(id) != null) {
            ItemStack s = ItemBucket.createItemStack(net.minecraft.core.item.Items.BUCKET_IRON, full(id), 1);
            s.stackSize = n;
            return s;
        }
        int t = Beta.item_to_bta(id);
        if (t <= 0 || t >= Item.itemsList.length || Item.itemsList[t] == null) { Beta.gap("item stack of unknown beta item " + id); return nothing(n); }
        return new ItemStack(t, n, meta);
    }

    static ItemStack nothing(int n) { return new ItemStack(Blocks.STONE, n, 15); }

    public static int get_itemID(ItemStack s) { return s.itemID == BUCKET ? bucket_id(s) : Beta.item_to_beta(s.itemID); }
    static final int BUCKET = net.minecraft.core.item.Items.BUCKET_IRON.id;
    public static void set_itemID(ItemStack s, int id) { int m = get_itemDamage(s); ItemStack t = make(id, 1, m);
        if (s.itemID == BUCKET || t.itemID == BUCKET) s.setData(t.getData());
        s.itemID = t.itemID; s.setMetadata(t.getMetadata()); }

    public static com.mojang.nbt.tags.CompoundTag get_itemData(ItemStack s) { return s.getData(); }
    public static void set_itemData(ItemStack s, com.mojang.nbt.tags.CompoundTag t) { s.setData(t == null ? new com.mojang.nbt.tags.CompoundTag() : t); }
    public static com.mojang.nbt.tags.CompoundTag getItemData(ItemStack s) { return s.getData(); }
    public static void setItemData(ItemStack s, com.mojang.nbt.tags.CompoundTag t) { set_itemData(s, t); }
    public static int get_stackSize(ItemStack s) { return s.stackSize; }
    public static void set_stackSize(ItemStack s, int n) { s.stackSize = n; }
    public static int get_animationsToGo(ItemStack s) { return s.animationsToGo; }
    public static void set_animationsToGo(ItemStack s, int n) { s.animationsToGo = n; }
    public static int get_itemDamage(ItemStack s) { return s.itemID < Blocks.blocksList.length && Blocks.blocksList[s.itemID] != null ? Beta.to_beta_meta(s.itemID, s.getMetadata()) : s.getMetadata(); }
    public static void set_itemDamage(ItemStack s, int d) { setItemDamage(s, d); }

    public static Item getItem(ItemStack s) { return s.itemID == BUCKET && bucket_id(s) != 325 ? SItem.bucket(bucket_id(s)) : s.getItem(); }
    public static int getItemDamage(ItemStack s) { return get_itemDamage(s); }
    public static int getItemDamageForDisplay(ItemStack s) { return get_itemDamage(s); }
    public static void setItemDamage(ItemStack s, int d) {
        if (s.itemID < Blocks.blocksList.length && Blocks.blocksList[s.itemID] != null) {
            int b = Beta.to_beta(s.itemID), t = Beta.to_bta(b, d);
            if (t > 0 && t != s.itemID) s.itemID = t;
            s.setMetadata(Beta.to_bta_meta(b, d));
        } else s.setMetadata(d);
    }
    public static ItemStack splitStack(ItemStack s, int n) { return s.splitStack(n); }
    public static ItemStack copy(ItemStack s) { return s.copy(); }
    public static ItemStack copyItemStack(ItemStack s) { return s == null ? null : s.copy(); }
    public static int getMaxStackSize(ItemStack s) { return s.getMaxStackSize(); }
    public static boolean isStackable(ItemStack s) { return s.isStackable(); }
    public static boolean isItemStackDamageable(ItemStack s) { return s.isItemStackDamageable(); }
    public static boolean getHasSubtypes(ItemStack s) { return s.getHasSubtypes(); }
    public static boolean isItemDamaged(ItemStack s) { return s.isItemDamaged(); }
    public static int getMaxDamage(ItemStack s) { return s.getMaxDamage(); }
    public static void damageItem(ItemStack s, int n, Entity e) { s.damageItem(n, e); }
    public static boolean isItemEqual(ItemStack a, ItemStack b) { return b != null && get_itemID(a) == get_itemID(b) && a.itemID == b.itemID && a.getMetadata() == b.getMetadata(); }
    public static boolean areItemStacksEqual(ItemStack a, ItemStack b) { return a == null && b == null || a != null && b != null && a.stackSize == b.stackSize && isItemEqual(a, b); }
    public static boolean isItemStackEqual(ItemStack a, ItemStack b) { return areItemStacksEqual(a, b); }
    public static boolean isStackEqual(ItemStack a, ItemStack b) { return a.itemID == b.itemID && a.stackSize == b.stackSize; }
    public static String getItemName(ItemStack s) { return s.getItem() == null ? "" : SItem.getItemNameIS(s.getItem(), s); }
    public static int getIconIndex(ItemStack s) { return SItem.getIconIndex(getItem(s), s); }
    public static float getStrVsBlock(ItemStack s, Block b) { return SItem.getStrVsBlock(s.getItem(), s, b); }
    public static boolean canHarvestBlock(ItemStack s, Block b) { return SItem.canHarvestBlock(s.getItem(), b); }
    public static boolean useItem(ItemStack s, Player p, World w, int x, int y, int z, int side) { return SItem.onItemUse(s.getItem(), s, p, w, x, y, z, side); }
    public static void onDestroyBlock(ItemStack s, int id, int x, int y, int z, Player p) { SItem.onBlockDestroyed(s.getItem(), s, id, x, y, z, p); }
    public static void method_700(ItemStack s, net.minecraft.core.entity.player.Player p) { }
    public static void useItemOnEntity(ItemStack s, Mob m) { SItem.saddleEntity(s.getItem(), s, m); }
    public static void onCrafting(ItemStack s, World w, Player p) { SItem.onCreated(s.getItem(), s, w, p); }
    public static ItemStack useItemRightClick(ItemStack s, World w, Player p) { return s.useItemRightClick(w, p); }
    public static void hitEntity(ItemStack s, Mob m, Player p) { s.hitEntity(m, p); }
    public static int getDamageVsEntity(ItemStack s, Entity e) { return s.getDamageVsEntity(e); }
    public static String toString(ItemStack s) { return s.stackSize + "x" + getItemName(s) + "@" + get_itemDamage(s); }
}
