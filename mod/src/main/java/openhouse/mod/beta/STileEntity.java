package openhouse.mod.beta;

import net.minecraft.core.block.entity.TileEntity;
import net.minecraft.core.block.piston.TileEntityMovingPistonBlock;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.player.inventory.container.Container;
import openhouse.mod.beta.game.Block;
import openhouse.mod.beta.game.IInventory;

public final class STileEntity {
    private STileEntity() { }
    public static int get_xCoord(TileEntity t) { return t.tilePos == null ? 0 : t.tilePos.x; }
    public static int get_yCoord(TileEntity t) { return t.tilePos == null ? 0 : t.tilePos.y; }
    public static int get_zCoord(TileEntity t) { return t.tilePos == null ? 0 : t.tilePos.z; }
    public static void set_xCoord(TileEntity t, int v) { if (t.tilePos != null) t.tilePos.x = v; }
    public static void set_yCoord(TileEntity t, int v) { if (t.tilePos != null) t.tilePos.y = v; }
    public static void set_zCoord(TileEntity t, int v) { if (t.tilePos != null) t.tilePos.z = v; }
    public static void updateEntity(TileEntity t) { t.tick(); }
    public static void onInventoryChanged(TileEntity t) { t.setChanged(); }
    public static int getBlockMetadata(TileEntity t) { return Beta.to_beta_meta(t.getBlockId(), t.getBlockMeta()); }
    public static Block getBlockType(TileEntity t) { int id = Beta.to_beta(t.getBlockId()); return id > 0 && id < Block.blocksList.length ? Block.blocksList[id] : null; }
    public static void readFromNBT(TileEntity t, com.mojang.nbt.tags.CompoundTag c) { t.readFromNBT(c); }
    public static void writeToNBT(TileEntity t, com.mojang.nbt.tags.CompoundTag c) { t.writeToNBT(c); }

    public static String mob_id(String n) {
        Class<? extends net.minecraft.core.entity.Entity> c = openhouse.mod.beta.game.EntityList.type(n);
        net.minecraft.core.entity.EntityDispatcher.EntityDispatcherEntry<?> e = c == null ? null : net.minecraft.core.entity.EntityDispatcher.getInstance().entryForClass(c);
        return e == null ? n : e.stringID;
    }
    public static void setMobID(net.minecraft.core.block.entity.TileEntityMobSpawner t, String n) { t.setMobId(mob_id(n)); }
    public static String getMobID(net.minecraft.core.block.entity.TileEntityMobSpawner t) { return openhouse.mod.beta.game.EntityList.name(t.getMobId()); }

    public static void broke(TileEntity e, String what, Throwable t) {

        if (what.equals("writeToNBT") && !openhouse.mod.beta.mp.TileSync.up(e)) return;
        StackTraceElement[] st = t.getStackTrace();
        Beta.log_once(e.getClass().getName() + " " + what + ": " + t + (st.length > 0 ? " at " + st[0] : ""));
    }

    public static TileEntity createAndLoadEntity(com.mojang.nbt.tags.CompoundTag c) { return net.minecraft.core.block.entity.TileEntityDispatcher.createAndLoadEntity(c); }

    public static int get_currentItemBurnTime(net.minecraft.core.block.entity.TileEntityFurnace f) { return f.maxBurnTime; }
    public static void set_currentItemBurnTime(net.minecraft.core.block.entity.TileEntityFurnace f, int n) { f.maxBurnTime = n; }

    public static int getStoredBlockID(TileEntityMovingPistonBlock t) { return Beta.to_beta(t.movingBlock().id()); }
    public static int getBlockMetadata(TileEntityMovingPistonBlock t) { return Beta.to_beta_meta(t.movingBlock().id(), t.movingBlockData()); }
    public static boolean method_1521(TileEntityMovingPistonBlock t) { return t.isExtending(); }
    public static int method_1522(TileEntityMovingPistonBlock t) { return t.direction().ordinal(); }

    public static int getSizeInventory(Container c) { return c.getContainerSize(); }

    public static IInventory as_inv(Object o) {
        if (o instanceof Box) return ((Box) o).i;
        if (o == null || o instanceof IInventory) return (IInventory) o;
        if (o instanceof Container) return new Inv((Container) o);
        throw new ClassCastException(o.getClass().getName() + " is no inventory");
    }
    public static boolean is_inv(Object o) { return o instanceof IInventory || o instanceof Container; }
    public static Container as_container(IInventory i) {
        if (i == null) return null;
        if (i instanceof Inv) return ((Inv) i).c;
        return i instanceof Container ? (Container) i : new Box(i);
    }

    public static String said(String key) { return key == null ? "" : net.minecraft.core.lang.I18n.getInstance().translateKey(key); }

    public static String named(Container c) { return c instanceof net.minecraft.core.player.inventory.container.ContainerInventory ? "Inventory" : said(c.getNameTranslationKey()); }

    static final class Inv implements IInventory {
        final Container c;
        Inv(Container c) { this.c = c; }
        public int getSizeInventory() { return c.getContainerSize(); }
        public ItemStack getStackInSlot(int i) { return c.getItem(i); }
        public ItemStack decrStackSize(int i, int n) { return c.removeItem(i, n); }
        public void setInventorySlotContents(int i, ItemStack s) { c.setItem(i, s); }
        public String getInvName() { return named(c); }
        public int getInventoryStackLimit() { return c.getMaxStackSize(); }
        public void onInventoryChanged() { c.setChanged(); }
        public boolean canInteractWith(Player p) { return c.stillValid(p); }
        @Override public boolean equals(Object o) { return o instanceof Inv && ((Inv) o).c == c; }
        @Override public int hashCode() { return System.identityHashCode(c); }
    }

    static final class Box implements Container {
        final IInventory i;
        Box(IInventory i) { this.i = i; }
        public int getContainerSize() { return i.getSizeInventory(); }
        public ItemStack getItem(int n) { return i.getStackInSlot(n); }
        public ItemStack removeItem(int n, int cnt) { return i.decrStackSize(n, cnt); }
        public void setItem(int n, ItemStack s) { i.setInventorySlotContents(n, s); }
        public String getNameTranslationKey() { return i.getInvName(); }
        public int getMaxStackSize() { return i.getInventoryStackLimit(); }
        public void setChanged() { i.onInventoryChanged(); }
        public boolean stillValid(Player p) { return i.canInteractWith(p); }
        public void sort() { }
    }
}
