package openhouse.mod.beta.game;

import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.ItemStack;

public class InventoryCraftResult implements IInventory {
    public ItemStack[] stackResult = new ItemStack[1];

    @Override public int getSizeInventory() { return 1; }
    @Override public ItemStack getStackInSlot(int i) { return stackResult[i]; }
    @Override public String getInvName() { return "Result"; }
    @Override public ItemStack decrStackSize(int i, int n) {
        ItemStack s = stackResult[i];
        stackResult[i] = null;
        return s;
    }
    @Override public void setInventorySlotContents(int i, ItemStack s) { stackResult[i] = s; }
    @Override public int getInventoryStackLimit() { return 64; }
    @Override public void onInventoryChanged() { }
    @Override public boolean canInteractWith(Player p) { return true; }
}
