package openhouse.mod.mixin;

import net.minecraft.core.block.BlockLogic;
import net.minecraft.core.item.ItemStack;
import openhouse.mod.Drops;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(value = BlockLogic.class, remap = false)
public abstract class BlockDropMixin {
    @ModifyVariable(method = "dropWithCause", at = @At("STORE"), require = 0)
    private ItemStack[] openhouse$no_nulls(ItemStack[] drops) { return Drops.real(drops); }
}
