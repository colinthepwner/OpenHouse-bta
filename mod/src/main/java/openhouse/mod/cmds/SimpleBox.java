package openhouse.mod.cmds;

import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.player.inventory.container.Container;

public final class SimpleBox implements Container {
	private final ItemStack[] slots;
	private final String title;

	public SimpleBox(int size, String title) { this.slots = new ItemStack[size]; this.title = title; }

	@Override public int getContainerSize() { return slots.length; }
	@Override public ItemStack getItem(int i) { return slots[i]; }

	@Override public ItemStack removeItem(int i, int n) {
		ItemStack s = slots[i];
		if (s == null) return null;
		if (s.stackSize <= n) { slots[i] = null; return s; }
		ItemStack out = s.copy();
		out.stackSize = n;
		s.stackSize -= n;
		return out;
	}

	@Override public void setItem(int i, ItemStack s) { slots[i] = s; }
	@Override public String getNameTranslationKey() { return title; }
	@Override public int getMaxStackSize() { return 64; }
	@Override public void setChanged() {}
	@Override public boolean stillValid(Player p) { return true; }
	@Override public void sort() {}
}
