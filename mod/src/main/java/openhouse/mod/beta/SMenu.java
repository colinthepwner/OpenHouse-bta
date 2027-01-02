package openhouse.mod.beta;

import net.minecraft.core.InventoryAction;
import net.minecraft.core.crafting.ContainerListener;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.player.inventory.container.ContainerCrafting;
import net.minecraft.core.player.inventory.container.ContainerInventory;
import net.minecraft.core.player.inventory.container.ContainerResult;
import net.minecraft.core.player.inventory.menu.MenuAbstract;
import net.minecraft.core.player.inventory.menu.MenuInventory;
import net.minecraft.core.player.inventory.menu.MenuInventoryCreative;
import net.minecraft.core.player.inventory.slot.Slot;
import openhouse.mod.beta.game.Container;
import openhouse.mod.beta.game.IInventory;

import java.util.List;

public final class SMenu {
    private SMenu() { }
    public static int get_windowId(MenuAbstract m) { return m.containerId; }
    public static void set_windowId(MenuAbstract m, int v) { m.containerId = v; }
    public static List<ItemStack> get_field_2733(MenuAbstract m) { return m.lastSlots; }
    static java.lang.reflect.Field listeners;
    @SuppressWarnings("unchecked")
    public static List<ContainerListener> get_field_2736(MenuAbstract m) {
        if (m instanceof Container) return ((Container) m).field_2736;
        try {
            if (listeners == null) { listeners = MenuAbstract.class.getDeclaredField("containerListeners"); listeners.setAccessible(true); }
            return (List<ContainerListener>) listeners.get(m);
        } catch (Exception e) { return new java.util.ArrayList<>(); }
    }
    public static void updateCraftingResults(MenuAbstract m) { m.broadcastChanges(); }
    public static void onCraftGuiOpened(MenuAbstract m, ContainerListener l) { m.addSlotListener(l); }
    public static void method_2077(MenuAbstract m, int id, int v) { m.setData(id, v); }
    public static void onCraftMatrixChanged(MenuAbstract m, IInventory i) { m.slotsChanged(STileEntity.as_container(i)); }
    public static void putStackInSlot(MenuAbstract m, int i, ItemStack s) { m.setItem(i, s); }
    public static void putStacksInSlots(MenuAbstract m, ItemStack[] s) { for (int i = 0; i < s.length; i++) m.setItem(i, s[i]); }
    public static boolean isUsableByPlayer(MenuAbstract m, Player p) { return m.stillValid(p); }
    public static boolean getCanCraft(MenuAbstract m, Player p) { return true; }
    public static List<ItemStack> method_2083(MenuAbstract m) { return m.getSlotStackList(); }
    public static Slot method_2082(MenuAbstract m, IInventory i, int at) { return m.getSlotFor(STileEntity.as_container(i), at); }
    public static ItemStack getStackInSlot(MenuAbstract m, int i) {
        if (m instanceof Container) return ((Container) m).getStackInSlot(i);
        Slot s = m.getSlot(i);
        return s == null ? null : s.getItemStack();
    }
    public static ItemStack method_2078(MenuAbstract m, int at, int btn, boolean shift, Player p) {
        if (m instanceof Container) return ((Container) m).method_2078(at, btn, shift, p);
        if (at == -999) return m.clicked(btn == 0 ? InventoryAction.DROP_HELD_STACK : InventoryAction.DROP_HELD_SINGLE, null, p);
        return m.clicked(shift ? InventoryAction.MOVE_STACK : btn == 0 ? InventoryAction.CLICK_LEFT : InventoryAction.CLICK_RIGHT, new int[]{ at, 0 }, p);
    }

    public static MenuInventory make(ContainerInventory i, boolean single) { return new MenuInventory(i); }
    public static ContainerCrafting get_craftMatrix(MenuInventory m) { return m.craftSlots; }
    public static void set_craftMatrix(MenuInventory m, ContainerCrafting c) { m.craftSlots = c; }
    public static IInventory get_craftResult(MenuInventory m) { return STileEntity.as_inv(m.resultSlots); }
    public static void set_craftResult(MenuInventory m, IInventory i) { m.resultSlots = STileEntity.as_container(i); }
    public static boolean get_isSinglePlayer(MenuInventory m) { return m.inventory.player.world == null || !m.inventory.player.world.isClientSide; }

    private static final Own<Player, MenuInventory> his = new Own<>();

    public static MenuAbstract seen(MenuAbstract m) { return m instanceof CreativeBag ? ((CreativeBag) m).his : m; }
    public static MenuAbstract real(Player p, MenuAbstract m) { return p != null && p.inventoryMenu instanceof CreativeBag && ((CreativeBag) p.inventoryMenu).his == m ? p.inventoryMenu : m; }
    public static void his(Player p, MenuInventory m) {
        MenuAbstract was = p.inventoryMenu;
        if (real(p, m) == was) return;
        if (m instanceof MenuInventoryCreative) { p.inventoryMenu = m; return; }
        his.put(p, m);
        if (!(was instanceof MenuInventoryCreative)) { p.inventoryMenu = m; return; }
        p.inventoryMenu = new CreativeBag(p.inventory, m);
        get_field_2736(p.inventoryMenu).addAll(get_field_2736(was));
        if (p.containerMenu == was) p.containerMenu = p.inventoryMenu;
    }
    public static MenuInventory his(MenuInventory bta, Player p) {
        MenuInventory m = p == null ? null : his.get(p);
        if (m == null) return bta;
        if (bta.getClass() == MenuInventoryCreative.class) return new CreativeBag(bta.inventory, m);
        if (bta.getClass() != MenuInventory.class) return bta;
        CreativeBag.back(m);
        if (p instanceof ContainerListener) get_field_2736(m).remove(p);
        return m;
    }
    public static void set_isSinglePlayer(MenuInventory m, boolean v) { }

    public static void method_2100(ContainerListener l, MenuAbstract m, int i, ItemStack s) { l.updateInventorySlot(m, i, s); }
    public static void method_2099(ContainerListener l, MenuAbstract m, int id, int v) { l.updateCraftingInventoryInfo(m, id, v); }
    public static void updateCraftingInventory(ContainerListener l, MenuAbstract m, List<ItemStack> s) { l.updateCraftingInventory(m, s); }

    static boolean named(Object o, String a, String b) {
        for (Class<?> c = o.getClass(); c != null; c = c.getSuperclass()) if (c.getSimpleName().equals(a) || c.getSimpleName().equals(b)) return true;
        return false;
    }

    public static boolean is(Object o, String mcp) {
        if (o == null) return false;
        switch (mcp) {
            case "ContainerChest": return o instanceof openhouse.mod.beta.game.ContainerChest || o instanceof net.minecraft.core.player.inventory.menu.MenuContainer;
            case "ContainerWorkbench": return o instanceof openhouse.mod.beta.game.ContainerWorkbench || o instanceof net.minecraft.core.player.inventory.menu.MenuCrafting;
            case "ContainerFurnace": return o instanceof openhouse.mod.beta.game.ContainerFurnace || o instanceof net.minecraft.core.player.inventory.menu.MenuFurnace;
            case "ContainerDispenser": return o instanceof openhouse.mod.beta.game.ContainerDispenser || named(o, "MenuDispenser", "MenuTrap");
            default: return false;
        }
    }
}
