package openhouse.mod.mixin;

import net.minecraft.client.gui.hud.HudIngame;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(value = HudIngame.class, remap = false)
public abstract class PlayerListNamesOldMixin {
    @ModifyArg(method = "drawPlayerList", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/font/FontRenderer;drawStringWithShadow(Ljava/lang/String;III)V", ordinal = 0), index = 0, require = 0)
    private String openhouse$realName(String shown) { return openhouse.mod.Nick.real_of(shown); }

    @ModifyArg(method = "drawPlayerList", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/font/FontRenderer;getStringWidth(Ljava/lang/String;)I", ordinal = 0), index = 0, require = 0)
    private String openhouse$realWidth(String shown) { return openhouse.mod.Nick.real_of(shown); }

    @ModifyArg(method = "drawPlayerList", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/Font;drawStringWithShadow(Ljava/lang/String;III)V", ordinal = 0), index = 0, require = 0)
    private String openhouse$realName73(String shown) { return openhouse.mod.Nick.real_of(shown); }

    @ModifyArg(method = "drawPlayerList", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/Font;getStringWidth(Ljava/lang/String;)I", ordinal = 0), index = 0, require = 0)
    private String openhouse$realWidth73(String shown) { return openhouse.mod.Nick.real_of(shown); }
}
