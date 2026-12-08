package openhouse.mod.mixin;

import net.minecraft.client.gui.hud.HudIngame;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(value = HudIngame.class, remap = false)
public abstract class StreamerChatOldMixin {
    @ModifyVariable(method = "addChatMessage", at = @At("HEAD"), argsOnly = true, require = 0)
    private String openhouse$hideCode(String s) {
        String t = s == null ? null : openhouse.mod.Streamer.hide_codes(s);
        return t == null ? s : t;
    }
}
