package openhouse.mod.mixin;

import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.player.inventory.slot.SlotResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = SlotResult.class, remap = false)
public abstract class BetaCraftMixin {
    @Shadow private Player thePlayer;
    @Inject(method = "onTake", at = @At("HEAD"), require = 0)
    private void openhouse$beta_took(ItemStack s, CallbackInfo ci) { if (!thePlayer.world.isClientSide) openhouse.mod.beta.ml.ModLoader.took_craft(thePlayer, s); }
}
