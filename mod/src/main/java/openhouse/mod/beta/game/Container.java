package openhouse.mod.beta.game;

import it.unimi.dsi.fastutil.ints.IntList;
import net.minecraft.core.InventoryAction;
import net.minecraft.core.crafting.ContainerListener;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.player.inventory.container.ContainerInventory;
import net.minecraft.core.player.inventory.menu.MenuAbstract;
import net.minecraft.core.player.inventory.slot.Slot;
import openhouse.mod.beta.STileEntity;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public abstract class Container extends MenuAbstract {
    public List<ItemStack> field_2733;
    public short field_2731 = 0;
    public List<ContainerListener> field_2736;
    public final Set<Player> field_2732 = new HashSet<>();

    public Container() { field_2733 = lastSlots; field_2736 = containerListeners; }

    @Override public void broadcastChanges() { updateCraftingResults(); }
    @Override public void setData(int id, int v) { method_2077(id, v); }
    @Override public void addSlotListener(ContainerListener l) { onCraftGuiOpened(l); }
    @Override public void setItem(int i, ItemStack s) { if (i >= 0 && i < slots.size()) putStackInSlot(i, s); }
    @Override public boolean stillValid(Player p) { return isUsableByPlayer(p); }

    @Override public void slotsChanged(net.minecraft.core.player.inventory.container.Container c) {
        if (c instanceof ContainerInventory) updateCraftingResults();
        else onCraftMatrixChanged(STileEntity.as_inv(c));
    }
    @Override public ItemStack clicked(InventoryAction a, int[] args, Player p) {
        int at = args != null && args.length > 0 ? args[0] : -1;
        switch (a) {
            case DROP_HELD_STACK: return method_2078(-999, 0, false, p);
            case DROP_HELD_SINGLE: return method_2078(-999, 1, false, p);
            case CLICK_LEFT: case CLICK_RIGHT: case MOVE_STACK:
                if (at < 0 || at >= slots.size()) return null;
                return method_2078(at, a == InventoryAction.CLICK_RIGHT ? 1 : 0, a == InventoryAction.MOVE_STACK, p);
            default: return super.clicked(a, args, p);
        }
    }

    @Override public void handleItemMove(InventoryAction a, Slot s, int target, Player p) {
        if (a == InventoryAction.MOVE_ALL || a == InventoryAction.MOVE_SIMILAR) {
            ItemStack like = s.getItemStack();
            if (a == InventoryAction.MOVE_SIMILAR && like == null) return;
            like = like == null ? null : like.copy();
            boolean pl = s.getContainer() instanceof ContainerInventory;
            for (Slot k : new java.util.ArrayList<>(slots)) {
                ItemStack it = k.getItemStack();
                if (it == null || (k.getContainer() instanceof ContainerInventory) != pl) continue;
                if (a == InventoryAction.MOVE_ALL || like.canStackWith(it)) method_2078(k.index, 0, true, p);
            }
            return;
        }
        ItemStack st = s.getItemStack();
        if (st == null) return;
        if (a != InventoryAction.MOVE_SINGLE_ITEM || st.stackSize <= 1 || !s.mayPlace(st)) { method_2078(s.index, 0, true, p); return; }
        ItemStack rest = st.splitStack(st.stackSize - 1);
        method_2078(s.index, 0, true, p);
        ItemStack left = s.getItemStack();
        if (left != null) left.stackSize += rest.stackSize; else s.set(rest);
    }
    @Override public IntList getMoveSlots(InventoryAction a, Slot s, int target, Player p) { return Ints.of(getMoveSlots7(a, s, target, p)); }
    @Override public IntList getTargetSlots(InventoryAction a, Slot s, int target, Player p) { return Ints.of(getTargetSlots7(a, s, target, p)); }

    public List<Integer> getMoveSlots7(InventoryAction a, Slot s, int target, Player p) { return side(s.getContainer() instanceof ContainerInventory, null); }
    public List<Integer> getTargetSlots7(InventoryAction a, Slot s, int target, Player p) { return side(!(s.getContainer() instanceof ContainerInventory), s.getItemStack()); }
    private static final class Ints { static IntList of(List<Integer> l) { return new it.unimi.dsi.fastutil.ints.IntArrayList(l); } }
    private List<Integer> side(boolean player, ItemStack fits) {
        List<Integer> l = new java.util.ArrayList<>();
        for (Slot k : slots) if ((k.getContainer() instanceof ContainerInventory) == player && (fits == null || k.mayPlace(fits))) l.add(k.index);
        return l;
    }

    public void updateCraftingResults() { super.broadcastChanges(); }
    public void onCraftGuiOpened(ContainerListener l) { super.addSlotListener(l); }
    public void method_2077(int id, int v) { }
    public void onCraftMatrixChanged(IInventory i) { updateCraftingResults(); }
    public abstract boolean isUsableByPlayer(Player p);
    public void putStackInSlot(int i, ItemStack s) { slots.get(i).set(s); }
    public void putStacksInSlots(ItemStack[] s) { for (int i = 0; i < s.length; i++) putStackInSlot(i, s[i]); }
    public List<ItemStack> method_2083() { return getSlotStackList(); }
    public Slot method_2082(IInventory v, int i) { for (Slot s : slots) if (s.isAt(STileEntity.as_container(v), i)) return s; return null; }
    public short method_2090(ContainerInventory i) { return ++field_2731; }
    public void method_2091(short n) { }
    public void method_2093(short n) { }
    public boolean getCanCraft(Player p) { return !field_2732.contains(p); }
    public void setCanCraft(Player p, boolean on) { if (on) field_2732.remove(p); else field_2732.add(p); }
    @Override public void onCraftGuiClosed(Player p) {
        ItemStack s = p.inventory.getHeldItemStack();
        if (s == null) return;
        p.dropPlayerItem(s);
        p.inventory.setHeldItemStack(null);
    }

    public ItemStack getStackInSlot(int i) { Slot s = slots.get(i); return s == null ? null : s.getItemStack(); }

    public ItemStack method_2078(int at, int btn, boolean shift, Player p) {
        if (btn != 0 && btn != 1) return null;
        ContainerInventory inv = p.inventory;
        ItemStack held = inv.getHeldItemStack();
        if (at == -999) {
            if (held == null) return null;
            if (btn == 0) { p.dropPlayerItem(held); inv.setHeldItemStack(null); }
            else { p.dropPlayerItem(held.splitStack(1)); if (held.stackSize <= 0) inv.setHeldItemStack(null); }
            return null;
        }
        if (shift) {
            ItemStack out = null;

            for (int n = 0; n < 4096; n++) {
                ItemStack r = getStackInSlot(at);
                if (r == null) break;
                out = r.copy();
                ItemStack now = slots.get(at).getItemStack();
                if (now == null || now.stackSize >= r.stackSize) break;
            }
            return out;
        }
        Slot s = slots.get(at);
        if (s == null) return null;
        s.setChanged();
        ItemStack in = s.getItemStack(), was = in == null ? null : in.copy();
        if (in == null) {
            if (held != null && s.mayPlace(held)) {
                s.set(held.splitStack(Math.min(btn == 0 ? held.stackSize : 1, s.getMaxStackSize())));
                if (held.stackSize <= 0) inv.setHeldItemStack(null);
            }
        } else if (held == null) {
            inv.setHeldItemStack(s.remove(btn == 0 ? in.stackSize : (in.stackSize + 1) / 2));
            if (in.stackSize <= 0) s.set(null);
            if (inv.getHeldItemStack() != null) s.onTake(inv.getHeldItemStack());
        } else if (s.mayPlace(held)) {
            if (!in.canStackWith(held)) {
                if (held.stackSize <= s.getMaxStackSize()) { s.set(held); inv.setHeldItemStack(in); }
            } else {
                int n = Math.min(btn == 0 ? held.stackSize : 1, Math.min(s.getMaxStackSize(), held.getMaxStackSize()) - in.stackSize);
                held.splitStack(n);
                if (held.stackSize <= 0) inv.setHeldItemStack(null);
                in.stackSize += n;
            }
        } else if (held.getMaxStackSize() > 1 && in.canStackWith(held) && in.stackSize > 0 && in.stackSize + held.stackSize <= held.getMaxStackSize()) {
            held.stackSize += in.stackSize;
            in.splitStack(in.stackSize);
            s.set(null);
            s.onTake(held);
        }
        return was;
    }

    public void method_2081(ItemStack st, int from, int to, boolean back) {
        if (st.getMaxStackSize() > 1) for (int k = 0; k < to - from && st.stackSize > 0; k++) {
            Slot s = slots.get(back ? to - 1 - k : from + k);
            ItemStack in = s.getItemStack();
            if (in == null || !in.canStackWith(st) || in.stackSize >= st.getMaxStackSize()) continue;
            int n = Math.min(st.stackSize, st.getMaxStackSize() - in.stackSize);
            in.stackSize += n;
            st.stackSize -= n;
            s.setChanged();
        }
        if (st.stackSize > 0) for (int k = 0; k < to - from; k++) {
            Slot s = slots.get(back ? to - 1 - k : from + k);
            if (s.getItemStack() != null) continue;
            s.set(st.copy());
            s.setChanged();
            st.stackSize = 0;
            break;
        }
    }
}
