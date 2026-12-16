package openhouse.mod.beta;

import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.player.inventory.container.Container;
import net.minecraft.core.player.inventory.menu.MenuAbstract;
import net.minecraft.core.player.inventory.menu.MenuInventory;
import net.minecraft.core.player.inventory.slot.Slot;
import net.minecraft.core.player.inventory.slot.SlotArmor;
import net.minecraft.core.player.inventory.slot.SlotFurnace;
import net.minecraft.core.enums.HumanArmorShape;
import openhouse.mod.beta.game.IInventory;
import openhouse.mod.beta.game.SlotCrafting;

public final class SSlot {
    private SSlot() { }
    public static Slot make(IInventory i, int at, int x, int y) { return new openhouse.mod.beta.game.Slot(i, at, x, y); }
    public static SlotCrafting make(Player p, IInventory grid, IInventory out, int at, int x, int y) { return new SlotCrafting(p, grid, out, at, x, y); }
    public static SlotFurnace make(Player p, IInventory i, int at, int x, int y) { return new SlotFurnace(p, STileEntity.as_container(i), at, x, y); }
    public static SlotArmor make(MenuInventory m, IInventory i, int at, int x, int y, int type) {
        Container c = STileEntity.as_container(i);
        return new SlotArmor(m, c, SInventory.slot(c, at), x, y, HumanArmorShape.values()[type]);
    }

    public static int get_slotNumber(Slot s) { return s.index; }
    public static void set_slotNumber(Slot s, int v) { s.index = v; }
    public static int get_xDisplayPosition(Slot s) { return s.x; }
    public static void set_xDisplayPosition(Slot s, int v) { s.x = v; }
    public static int get_yDisplayPosition(Slot s) { return s.y; }
    public static void set_yDisplayPosition(Slot s, int v) { s.y = v; }
    public static IInventory get_inventory(Slot s) { return STileEntity.as_inv(s.getContainer()); }
    public static ItemStack getStack(Slot s) { return s.getItemStack(); }
    public static boolean getHasStack(Slot s) { return s.hasItem(); }
    public static void putStack(Slot s, ItemStack v) { s.set(v); }
    public static ItemStack decrStackSize(Slot s, int n) { return s.remove(n); }
    public static boolean isItemValid(Slot s, ItemStack v) { return s.mayPlace(v); }
    public static void onPickupFromSlot(Slot s, ItemStack v) { s.onTake(v); }
    public static void onSlotChanged(Slot s) { s.setChanged(); }
    public static int getSlotStackLimit(Slot s) { return s.getMaxStackSize(); }
    public static int getBackgroundIconIndex(Slot s) { return s instanceof openhouse.mod.beta.game.Slot ? ((openhouse.mod.beta.game.Slot) s).getBackgroundIconIndex() : -1; }
    public static boolean isHere(Slot s, IInventory i, int at) { return s.isAt(STileEntity.as_container(i), at); }

    public static String icon(int i) {
        if (i < 0 || Beta.server()) return null;
        return openhouse.mod.beta.client.Vanilla.item_icon(i);
    }
}
