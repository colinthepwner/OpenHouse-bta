package openhouse.mod.beta.game;

import net.minecraft.core.block.entity.TileEntityFurnace;
import net.minecraft.core.crafting.ContainerListener;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.player.inventory.container.ContainerInventory;
import net.minecraft.core.player.inventory.slot.Slot;
import openhouse.mod.beta.SSlot;
import openhouse.mod.beta.STileEntity;

public class ContainerFurnace extends Container {
    public TileEntityFurnace furnace;
    public int cookTime = 0;
    public int burnTime = 0;
    public int itemBurnTime = 0;

    public ContainerFurnace(ContainerInventory pi, TileEntityFurnace te) {
        furnace = te;
        IInventory f = STileEntity.as_inv(te), p = STileEntity.as_inv(pi);
        addSlot(SSlot.make(f, 0, 56, 17));
        addSlot(SSlot.make(f, 1, 56, 53));
        addSlot(SSlot.make(pi.player, f, 2, 116, 35));
        for (int y = 0; y < 3; y++) for (int x = 0; x < 9; x++) addSlot(SSlot.make(p, x + y * 9 + 9, 8 + x * 18, 84 + y * 18));
        for (int x = 0; x < 9; x++) addSlot(SSlot.make(p, x, 8 + x * 18, 142));
    }
    @Override public void updateCraftingResults() {
        super.updateCraftingResults();
        for (ContainerListener l : field_2736) {
            if (cookTime != furnace.currentCookTime) l.updateCraftingInventoryInfo(this, 0, furnace.currentCookTime);
            if (burnTime != furnace.currentBurnTime) l.updateCraftingInventoryInfo(this, 1, furnace.currentBurnTime);
            if (itemBurnTime != furnace.maxBurnTime) l.updateCraftingInventoryInfo(this, 2, furnace.maxBurnTime);
        }
        cookTime = furnace.currentCookTime; burnTime = furnace.currentBurnTime; itemBurnTime = furnace.maxBurnTime;
    }
    @Override public void method_2077(int id, int v) {
        if (id == 0) furnace.currentCookTime = v;
        if (id == 1) furnace.currentBurnTime = v;
        if (id == 2) furnace.maxBurnTime = v;
    }
    @Override public boolean isUsableByPlayer(Player p) { return furnace.stillValid(p); }
    @Override public void onCraftGuiOpened(ContainerListener l) {
        super.onCraftGuiOpened(l);
        l.updateCraftingInventoryInfo(this, 0, furnace.currentCookTime);
        l.updateCraftingInventoryInfo(this, 1, furnace.currentBurnTime);
        l.updateCraftingInventoryInfo(this, 2, furnace.maxBurnTime);
    }
    @Override public ItemStack getStackInSlot(int i) {
        Slot s = slots.get(i);
        if (s == null || !s.hasItem()) return null;
        ItemStack in = s.getItemStack(), was = in.copy();
        if (i == 2) method_2081(in, 3, 39, true);
        else if (i >= 3 && i < 30) method_2081(in, 30, 39, false);
        else method_2081(in, 3, i >= 30 ? 30 : 39, false);
        if (in.stackSize == 0) s.set(null); else s.setChanged();
        if (in.stackSize == was.stackSize) return null;
        s.onTake(in);
        return was;
    }
}
