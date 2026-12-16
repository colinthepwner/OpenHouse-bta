package openhouse.mod.beta.game;

import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.ItemStack;

import java.util.List;

public class InventoryBasic implements IInventory {
    public String inventoryTitle;
    public int slotsCount;
    public ItemStack[] inventoryContents;
    public List<IInvBasic> field_2388;

    public InventoryBasic(String title, int n) { inventoryTitle = title; slotsCount = n; inventoryContents = new ItemStack[n]; }
    @Override public ItemStack getStackInSlot(int i) { return inventoryContents[i]; }
    @Override public ItemStack decrStackSize(int i, int n) {
        ItemStack s = inventoryContents[i];
        if (s == null) return null;
        ItemStack out = s.stackSize <= n ? s : s.splitStack(n);
        if (out == s || s.stackSize == 0) inventoryContents[i] = null;
        onInventoryChanged();
        return out;
    }
    @Override public void setInventorySlotContents(int i, ItemStack s) {
        inventoryContents[i] = s;
        if (s != null && s.stackSize > getInventoryStackLimit()) s.stackSize = getInventoryStackLimit();
        onInventoryChanged();
    }
    @Override public int getSizeInventory() { return slotsCount; }
    @Override public String getInvName() { return inventoryTitle; }
    @Override public int getInventoryStackLimit() { return 64; }
    @Override public void onInventoryChanged() { if (field_2388 != null) for (IInvBasic l : field_2388) l.method_971(this); }
    @Override public boolean canInteractWith(Player p) { return true; }
}
