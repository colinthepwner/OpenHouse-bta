package openhouse.mod.beta.game;

import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.player.inventory.slot.Slot;
import openhouse.mod.beta.SSlot;

public class ContainerChest extends Container {
    public IInventory field_2110;
    public int field_2111;

    public ContainerChest(IInventory p, IInventory c) {
        field_2110 = c;
        field_2111 = c.getSizeInventory() / 9;
        int dy = (field_2111 - 4) * 18;
        for (int y = 0; y < field_2111; y++) for (int x = 0; x < 9; x++) addSlot(SSlot.make(c, x + y * 9, 8 + x * 18, 18 + y * 18));
        for (int y = 0; y < 3; y++) for (int x = 0; x < 9; x++) addSlot(SSlot.make(p, x + y * 9 + 9, 8 + x * 18, 103 + dy + y * 18));
        for (int x = 0; x < 9; x++) addSlot(SSlot.make(p, x, 8 + x * 18, 161 + dy));
    }
    @Override public boolean isUsableByPlayer(Player p) { return field_2110.canInteractWith(p); }
    @Override public ItemStack getStackInSlot(int i) {
        Slot s = slots.get(i);
        if (s == null || !s.hasItem()) return null;
        ItemStack in = s.getItemStack(), was = in.copy();
        if (i < field_2111 * 9) method_2081(in, field_2111 * 9, slots.size(), true);
        else method_2081(in, 0, field_2111 * 9, false);
        if (in.stackSize == 0) s.set(null); else s.setChanged();
        return was;
    }
}
