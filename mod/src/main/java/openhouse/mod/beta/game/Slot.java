package openhouse.mod.beta.game;

import net.minecraft.core.item.ItemStack;
import openhouse.mod.beta.STileEntity;

public class Slot extends net.minecraft.core.player.inventory.slot.Slot {
    public Slot(IInventory i, int at, int x, int y) { super(STileEntity.as_container(i), openhouse.mod.beta.SInventory.slot(i, at), x, y); }

    @Override public ItemStack getItemStack() { return getStack(); }
    @Override public boolean hasItem() { return getHasStack(); }
    @Override public void set(ItemStack s) { putStack(s); }
    @Override public ItemStack remove(int n) { return decrStackSize(n); }
    @Override public boolean mayPlace(ItemStack s) { return isItemValid(s); }
    @Override public void onTake(ItemStack s) { onPickupFromSlot(s); }
    @Override public void setChanged() { onSlotChanged(); }
    @Override public int getMaxStackSize() { return getSlotStackLimit(); }
    @Override public String getItemIcon() { return openhouse.mod.beta.SSlot.icon(getBackgroundIconIndex()); }
    @Override public boolean isAt(net.minecraft.core.player.inventory.container.Container c, int i) { return isHere(STileEntity.as_inv(c), i); }

    public ItemStack getStack() { return super.getItemStack(); }
    public boolean getHasStack() { return getStack() != null; }
    public void putStack(ItemStack s) { container.setItem(slot, s); onSlotChanged(); }
    public ItemStack decrStackSize(int n) { return super.remove(n); }
    public boolean isItemValid(ItemStack s) { return true; }
    public void onPickupFromSlot(ItemStack s) { onSlotChanged(); }
    public void onSlotChanged() { super.setChanged(); }
    public int getSlotStackLimit() { return super.getMaxStackSize(); }
    public int getBackgroundIconIndex() { return -1; }
    public boolean isHere(IInventory i, int at) { return super.isAt(STileEntity.as_container(i), at); }
}
