package openhouse.mod.mixin;

import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.player.inventory.container.Container;
import openhouse.mod.beta.game.IInventory;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(value = Container.class, remap = false)
public interface BetaInvMixin extends IInventory {
    @Override default int getSizeInventory() { return ((Container) this).getContainerSize(); }
    @Override default ItemStack getStackInSlot(int i) { return ((Container) this).getItem(i); }
    @Override default ItemStack decrStackSize(int i, int n) { return ((Container) this).removeItem(i, n); }
    @Override default void setInventorySlotContents(int i, ItemStack s) { ((Container) this).setItem(i, s); }
    @Override default String getInvName() { return openhouse.mod.beta.STileEntity.named((Container) this); }
    @Override default int getInventoryStackLimit() { return ((Container) this).getMaxStackSize(); }
    @Override default void onInventoryChanged() { ((Container) this).setChanged(); }
    @Override default boolean canInteractWith(Player p) { return ((Container) this).stillValid(p); }
}
