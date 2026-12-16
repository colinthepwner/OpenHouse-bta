package openhouse.mod.mixin;

import net.minecraft.core.item.Item;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.player.inventory.menu.MenuAbstract;
import net.minecraft.core.player.inventory.slot.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = MenuAbstract.class, remap = false)
public abstract class MenuSlotGuardMixin {
    @Shadow public abstract Slot getSlot(int i);

    @Inject(method = "setAll", at = @At("HEAD"), cancellable = true, require = 0)
    private void openhouse$setAll(ItemStack[] all, CallbackInfo ci) {
        if (all == null) { ci.cancel(); return; }
        for (int i = 0; i < all.length; i++) { Slot s = getSlot(i); if (s != null) s.set(openhouse$known(all[i])); }
        ci.cancel();
    }

    @Inject(method = "setItem", at = @At("HEAD"), cancellable = true, require = 0)
    private void openhouse$setItem(int i, ItemStack it, CallbackInfo ci) {
        if (getSlot(i) == null) { ci.cancel(); return; }
        if (it != null && openhouse$known(it) == null) { getSlot(i).set(null); ci.cancel(); }
    }

    @Unique
    private static ItemStack openhouse$known(ItemStack it) {
        return it == null || it.itemID >= 0 && it.itemID < Item.itemsList.length && Item.itemsList[it.itemID] != null ? it : null;
    }
}
