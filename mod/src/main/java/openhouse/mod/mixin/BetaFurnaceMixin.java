package openhouse.mod.mixin;

import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.player.inventory.slot.SlotFurnace;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = SlotFurnace.class, remap = false)
public abstract class BetaFurnaceMixin {
    @Shadow private Player thePlayer;
    @Inject(method = "onTake", at = @At("HEAD"), require = 0)
    private void openhouse$beta_took(ItemStack s, CallbackInfo ci) { if (!thePlayer.world.isClientSide) openhouse.mod.beta.ml.ModLoader.took_smelt(thePlayer, s); }
}
