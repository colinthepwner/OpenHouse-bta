package openhouse.mod.mixin;

import net.minecraft.core.item.ItemStack;
import net.minecraft.core.player.inventory.container.ContainerInventory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(value = ContainerInventory.class, remap = false)
public abstract class Bucket7KeepMixin {
    @Shadow public abstract ItemStack getItem(int slot);

    @ModifyVariable(method = "setItem(ILnet/minecraft/core/item/ItemStack;)V", at = @At("HEAD"), argsOnly = true, require = 0)
    private ItemStack openhouse$keep(ItemStack give, int slot) {
        if (give == null) return null;
        ItemStack kept = openhouse.mod.Bucket7Hook.onto(getItem(slot), give);
        return kept != null ? kept : give;
    }
}
