package openhouse.mod.beta.game;

import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.ItemStack;

public interface IInventory {
    int getSizeInventory();
    ItemStack getStackInSlot(int i);
    ItemStack decrStackSize(int i, int n);
    void setInventorySlotContents(int i, ItemStack s);
    String getInvName();
    int getInventoryStackLimit();
    void onInventoryChanged();
    boolean canInteractWith(Player p);
}
