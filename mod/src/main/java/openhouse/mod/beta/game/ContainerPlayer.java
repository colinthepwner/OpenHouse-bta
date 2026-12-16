package openhouse.mod.beta.game;

import it.unimi.dsi.fastutil.ints.IntList;
import net.minecraft.core.InventoryAction;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.player.inventory.container.ContainerInventory;
import net.minecraft.core.player.inventory.menu.MenuInventory;
import net.minecraft.core.player.inventory.slot.Slot;
import openhouse.mod.beta.STileEntity;

public class ContainerPlayer extends MenuInventory {
    public ContainerPlayer(ContainerInventory i) { super(i); }
    public ContainerPlayer(ContainerInventory i, boolean single) { super(i); }

    @Override public void slotsChanged(net.minecraft.core.player.inventory.container.Container c) { if (c != null && c == craftSlots) onCraftMatrixChanged(STileEntity.as_inv(c)); }
    @Override public boolean stillValid(Player p) { return isUsableByPlayer(p); }
    @Override public IntList getMoveSlots(InventoryAction a, Slot s, int target, Player p) { return s.index < 45 ? super.getMoveSlots(a, s, target, p) : IntList.of(s.index); }

    @Override public void handleItemMove(InventoryAction a, Slot s, int target, Player p) {
        if (a == InventoryAction.MOVE_STACK && own_move()) {
            for (int n = 0; n < 64; n++) { ItemStack was = getStackInSlot(s.index), now = s.getItemStack(); if (was == null || now == null || now.stackSize >= was.stackSize) break; }
        } else super.handleItemMove(a, s, target, p);
    }
    private Boolean moves;
    private boolean own_move() {
        if (moves == null) try { moves = getClass().getMethod("getStackInSlot", int.class).getDeclaringClass() != ContainerPlayer.class; } catch (NoSuchMethodException e) { moves = false; }
        return moves;
    }

    public void onCraftMatrixChanged(IInventory i) { if (resultSlots != null) super.slotsChanged(craftSlots); }
    public boolean isUsableByPlayer(Player p) { return true; }
    public ItemStack getStackInSlot(int i) { Slot s = slots.get(i); return s == null ? null : s.getItemStack(); }
}
