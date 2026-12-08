package openhouse.mod.mixin;

import net.minecraft.client.gui.container.ScreenInventory;
import net.minecraft.core.enums.HumanArmorShape;
import net.minecraft.core.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(value = ScreenInventory.class, remap = false)
public abstract class ArmorSlotsMixin {
    @Redirect(method = "checkForArmor", at = @At(value = "FIELD", target = "Lnet/minecraft/core/player/inventory/container/ContainerInventory;armorInventory:[Lnet/minecraft/core/item/ItemStack;", args = "array=length"), require = 0)
    private int openhouse$armour_only(ItemStack[] slots) { return Math.min(slots.length, HumanArmorShape.values().length); }
}
