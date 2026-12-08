package openhouse.mod.cmds;

import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.player.inventory.container.Container;
import net.minecraft.core.player.inventory.container.ContainerInventory;

public final class InvseeContainer implements Container {
	public static final int SIZE = 45;
	private final Player tgt;
	private final ContainerInventory inv;

	public InvseeContainer(Player tgt) {
		this.tgt = tgt;
		this.inv = tgt.inventory;
	}

	private static int map(int s) {
		if (s < 27) return s + 9;
		if (s < 36) return s - 27;
		if (s < 40) return 36 + (s - 36);
		return -1;
	}

	@Override public int getContainerSize() { return SIZE; }

	@Override public ItemStack getItem(int s) {
		int i = map(s);
		return i < 0 ? null : inv.getItem(i);
	}

	@Override public ItemStack removeItem(int s, int n) {
		int i = map(s);
		return i < 0 ? null : inv.removeItem(i, n);
	}

	@Override public void setItem(int s, ItemStack st) {
		int i = map(s);
		if (i >= 0) inv.setItem(i, st);
	}

	@Override public String getNameTranslationKey() { return tgt.username + "'s Inventory"; }
	@Override public int getMaxStackSize() { return inv.getMaxStackSize(); }
	@Override public void setChanged() { inv.setChanged(); }

	@Override public boolean stillValid(Player viewer) {
		return tgt.isAlive() && !tgt.removed && tgt.world != null && tgt.world.players.contains(tgt);
	}

	@Override public void sort() {}
	@Override public boolean locked(int s) { return map(s) < 0; }
}
