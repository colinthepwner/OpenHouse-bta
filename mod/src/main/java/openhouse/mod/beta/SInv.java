package openhouse.mod.beta;

import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.player.inventory.container.Container;
import net.minecraft.core.player.inventory.container.ContainerCrafting;
import net.minecraft.core.player.inventory.menu.MenuAbstract;

public final class SInv {
    private SInv() { }
    public static ContainerCrafting make(MenuAbstract m, int w, int h) { return new ContainerCrafting(m, w, h); }
    public static ItemStack method_974(ContainerCrafting c, int x, int y) { return c.getItemStackAt(x, y); }
    public static int getSizeInventory(Container c) { return c.getContainerSize(); }
    public static ItemStack getStackInSlot(Container c, int i) { return c.getItem(i); }
    public static ItemStack decrStackSize(Container c, int i, int n) { return c.removeItem(i, n); }
    public static void setInventorySlotContents(Container c, int i, ItemStack s) { c.setItem(i, s); }
    public static String getInvName(Container c) { return "Crafting"; }

    public static String said(String key) { return key != null && key.startsWith("container.") ? net.minecraft.core.lang.I18n.getInstance().translateKey(key) : key; }
    public static int getInventoryStackLimit(Container c) { return c.getMaxStackSize(); }
    public static void onInventoryChanged(Container c) { c.setChanged(); }
    public static boolean canInteractWith(Container c, Player p) { return c.stillValid(p); }
}
