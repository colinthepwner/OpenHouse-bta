package openhouse.mod.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.render.ItemRenderer;
import net.minecraft.core.item.ItemStack;
import openhouse.mod.beta.client.Eye;
import openhouse.mod.beta.game.Item;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ItemRenderer.class, remap = false)
public abstract class BetaDrawHandMixin {
    @Shadow private ItemStack itemToRender;
    @Shadow private int lastSlot;
    @Shadow @Final private Minecraft mc;
    @Inject(method = "renderItemInFirstPerson", at = @At("HEAD"), cancellable = true, require = 0)
    private void openhouse$beta_hand(float pt, CallbackInfo ci) { if (openhouse.mod.beta.ml.ModLoader.any() && Eye.hand(pt)) ci.cancel(); }
    @Inject(method = "renderOverlays", at = @At("HEAD"), cancellable = true, require = 0)
    private void openhouse$beta_overlays(float pt, CallbackInfo ci) { if (openhouse.mod.beta.ml.ModLoader.any() && Eye.overlays(pt)) ci.cancel(); }
    @Inject(method = "updateEquippedItem", at = @At("HEAD"), require = 0)
    private void openhouse$beta_equip(CallbackInfo ci) {
        if (!openhouse.mod.beta.ml.ModLoader.any()) return;
        openhouse$worn();
        Eye.equip();
    }

    @Unique private void openhouse$worn() {
        if (itemToRender == null || mc.thePlayer == null || lastSlot != mc.thePlayer.inventory.getCurrentSlot()) return;
        ItemStack now = mc.thePlayer.inventory.getCurrentItem();
        if (now != null && now != itemToRender && now.itemID == itemToRender.itemID && now.getItem() instanceof Item && now.getMaxDamage() > 0) itemToRender = now;
    }
}
