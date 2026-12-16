package openhouse.mod.mixin;

import net.minecraft.core.entity.EntityItem;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.player.inventory.container.ContainerInventory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(value = EntityItem.class, remap = false)
public abstract class BetaPickupMixin {
    @Redirect(method = "playerTouch", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/player/inventory/container/ContainerInventory;insertItem(Lnet/minecraft/core/item/ItemStack;Z)V"), require = 0)
    private void openhouse$beta_pickup(ContainerInventory inv, ItemStack s, boolean b) {
        int was = s.stackSize;
        inv.insertItem(s, b);
        if (s.stackSize < was) openhouse.mod.beta.ml.ModLoader.picked_up(inv.player, s);
    }
}
