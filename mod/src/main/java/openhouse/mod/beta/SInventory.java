package openhouse.mod.beta;

import net.minecraft.core.item.ItemStack;
import net.minecraft.core.player.inventory.container.ContainerInventory;

public final class SInventory {
    private SInventory() { }
    public static int get_currentItem(ContainerInventory i) { return i.getCurrentSlot(); }
    public static void set_player(ContainerInventory i, net.minecraft.core.entity.player.Player p) { if (i.player != p) Priv.put(ContainerInventory.class, "player", i, p); }
    public static void set_currentItem(ContainerInventory i, int n) { i.setCurrentSlot(n, false); }
    public static ItemStack getStackInSlot(ContainerInventory i, int n) { return i.getItem(slot(n)); }
    public static void setInventorySlotContents(ContainerInventory i, int n, ItemStack s) { i.setItem(slot(n), s); }
    public static ItemStack decrStackSize(ContainerInventory i, int n, int cnt) { return i.removeItem(slot(n), cnt); }
    public static int getSizeInventory(ContainerInventory i) { return i.getContainerSize(); }
    public static String getInvName(ContainerInventory i) { return "Inventory"; }
    public static int getInventoryStackLimit(ContainerInventory i) { return i.getMaxStackSize(); }

    private static final java.util.Map<ContainerInventory, Integer> seen = java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());
    private static int sum(ContainerInventory i) {
        int h = 1;
        for (ItemStack[] a : new ItemStack[][] {i.mainInventory, i.armorInventory})
            for (ItemStack s : a) h = h * 31 + (s == null ? 0 : (s.itemID * 31 + s.stackSize) * 31 + s.getMetadata());
        return h;
    }
    public static boolean get_inventoryChanged(ContainerInventory i) { Integer was = seen.get(i); return was == null || was != sum(i); }
    public static void set_inventoryChanged(ContainerInventory i, boolean on) { if (on) seen.remove(i); else seen.put(i, sum(i)); }
    public static void onInventoryChanged(ContainerInventory i) { i.setChanged(); set_inventoryChanged(i, true); }

    public static void set_mainInventory(ContainerInventory i, ItemStack[] a) { for (int n = 0; n < i.mainInventory.length; n++) i.mainInventory[n] = n < a.length ? a[n] : null; }
    public static boolean canInteractWith(ContainerInventory i, net.minecraft.core.entity.player.Player p) { return i.stillValid(p); }
    public static void changeCurrentItem(ContainerInventory i, int d) { i.changeCurrentSlot(d); }
    public static ItemStack getItemStack(ContainerInventory i) { return i.getHeldItemStack(); }
    public static void setItemStack(ContainerInventory i, ItemStack s) { i.setHeldItemStack(s); }
    public static float getStrVsBlock(ContainerInventory i, openhouse.mod.beta.game.Block b) { return b == null || b.block == null || i.player == null ? 1.0F : i.player.getCurrentPlayerStrVsBlock(b.block); }
    public static boolean canHarvestBlock(ContainerInventory i, openhouse.mod.beta.game.Block b) { return b != null && b.block != null && i.player != null && i.player.canHarvestBlock(b.block); }

    private static int at(ContainerInventory i, int k) { return SEye.OLD ? k : i.armorInventory.length - 1 - k; }
    private static int slot(int n) { return !SEye.OLD && n >= 36 && n < 40 ? 75 - n : n; }
    public static int slot(Object c, int n) { return c instanceof ContainerInventory ? slot(n) : n; }
    public static ItemStack armorItemInSlot(ContainerInventory i, int n) { return n >= 0 && n < i.armorInventory.length ? i.armorInventory[at(i, n)] : null; }

    private static final java.util.Map<ContainerInventory, ItemStack[]> worn = java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());
    private static final java.util.Map<Object[], java.lang.ref.WeakReference<ContainerInventory>> whose = java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());
    public static ItemStack[] get_armorInventory(ContainerInventory i) {
        if (SEye.OLD) return i.armorInventory;
        ItemStack[] a = worn.get(i);
        int n = i.armorInventory.length;
        if (a == null) { worn.put(i, a = new ItemStack[n]); whose.put(a, new java.lang.ref.WeakReference<>(i)); }
        for (int k = 0; k < n; k++) a[k] = i.armorInventory[n - 1 - k];
        return a;
    }
    public static void set_armorInventory(ContainerInventory i, ItemStack[] a) { for (int k = 0, n = i.armorInventory.length; k < n; k++) i.armorInventory[at(i, k)] = k < a.length ? a[k] : null; }
    public static void store(Object[] a, int k, Object v) {
        a[k] = v;
        java.lang.ref.WeakReference<ContainerInventory> w = whose.get(a);
        ContainerInventory i = w == null ? null : w.get();
        if (i != null) i.armorInventory[i.armorInventory.length - 1 - k] = (ItemStack) v;
    }
    public static int getTotalArmorValue(ContainerInventory i) { return i.getTotalArmorPoints(); }
    public static com.mojang.nbt.tags.ListTag writeToNBT(ContainerInventory i, com.mojang.nbt.tags.ListTag t) { return i.save(t); }
    public static void readFromNBT(ContainerInventory i, com.mojang.nbt.tags.ListTag t) { i.load(t); }
    public static int getFirstEmptyStack(ContainerInventory i) { for (int n = 0; n < i.mainInventory.length; n++) if (i.mainInventory[n] == null) return n; return -1; }

    public static int getInventorySlotContainItem(ContainerInventory i, int beta) {
        for (int n = 0; n < i.mainInventory.length; n++) if (i.mainInventory[n] != null && Beta.item_to_beta(i.mainInventory[n].itemID) == beta) return n;
        return -1;
    }
    public static boolean consumeInventoryItem(ContainerInventory i, int beta) {
        int n = getInventorySlotContainItem(i, beta);
        if (n < 0) return false;
        i.removeItem(n, 1);
        return true;
    }
    public static boolean method_681(ContainerInventory i, ItemStack s) { return s != null && i.containsItem(s); }

    public static boolean addItemStackToInventory(ContainerInventory i, ItemStack s) {
        if (s == null) return false;
        int was = s.stackSize;

        if (i.player != null && i.player.world != null && i.player.world.isClientSide) {
            for (ItemStack t : i.mainInventory) if (t == null || t.canStackWith(s) && t.stackSize < t.getMaxStackSize()) return true;
            return false;
        }
        i.insertItem(s, false);
        return s.stackSize < was;
    }
}
