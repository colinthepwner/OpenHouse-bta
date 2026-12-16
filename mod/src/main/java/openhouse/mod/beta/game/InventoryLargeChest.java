package openhouse.mod.beta.game;

import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.ItemStack;

public class InventoryLargeChest implements IInventory {
    public String name;
    public IInventory upperChest;
    public IInventory lowerChest;

    public InventoryLargeChest(String name, IInventory a, IInventory b) { this.name = name; upperChest = a != null ? a : b; lowerChest = b != null ? b : a; }
    private IInventory half(int i) { return i >= upperChest.getSizeInventory() ? lowerChest : upperChest; }
    private int at(int i) { return i >= upperChest.getSizeInventory() ? i - upperChest.getSizeInventory() : i; }
    @Override public int getSizeInventory() { return upperChest.getSizeInventory() + lowerChest.getSizeInventory(); }
    @Override public String getInvName() { return name; }
    @Override public ItemStack getStackInSlot(int i) { return half(i).getStackInSlot(at(i)); }
    @Override public ItemStack decrStackSize(int i, int n) { return half(i).decrStackSize(at(i), n); }
    @Override public void setInventorySlotContents(int i, ItemStack s) { half(i).setInventorySlotContents(at(i), s); }
    @Override public int getInventoryStackLimit() { return upperChest.getInventoryStackLimit(); }
    @Override public void onInventoryChanged() { upperChest.onInventoryChanged(); lowerChest.onInventoryChanged(); }
    @Override public boolean canInteractWith(Player p) { return upperChest.canInteractWith(p) && lowerChest.canInteractWith(p); }
}
