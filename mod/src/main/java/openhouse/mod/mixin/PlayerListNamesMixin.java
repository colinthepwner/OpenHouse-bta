package openhouse.mod.mixin;

import net.minecraft.client.gui.hud.HudIngame;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(value = HudIngame.class, remap = false)
public abstract class PlayerListNamesMixin {
    @ModifyArg(method = "drawPlayerList", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/hud/HudIngame;drawStringShadow(Lnet/minecraft/client/render/font/FontRenderer;Ljava/lang/CharSequence;III)V", ordinal = 0), index = 1, require = 0)
    private CharSequence openhouse$realName(CharSequence shown) { return shown == null ? null : openhouse.mod.Nick.real_of(shown.toString()); }

    @ModifyArg(method = "drawPlayerList", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/font/FontRenderer;stringWidthDouble(Ljava/lang/CharSequence;)D", ordinal = 0), index = 0, require = 0)
    private CharSequence openhouse$realWidth(CharSequence shown) { return shown == null ? null : openhouse.mod.Nick.real_of(shown.toString()); }
}
