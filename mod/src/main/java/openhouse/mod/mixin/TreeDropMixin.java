package openhouse.mod.mixin;

import net.minecraft.core.data.gamerule.TreecapitatorHelper;
import net.minecraft.core.item.ItemStack;
import openhouse.mod.Drops;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(value = TreecapitatorHelper.class, remap = false)
public abstract class TreeDropMixin {
    @ModifyVariable(method = "dropItems", at = @At("HEAD"), argsOnly = true, require = 0)
    private ItemStack[] openhouse$no_nulls(ItemStack[] items) { return Drops.real(items); }
}
