package openhouse.mod.mixin;

import net.minecraft.client.gui.hud.HudIngame;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(value = HudIngame.class, remap = false)
public abstract class StreamerChatMixin {
    @ModifyVariable(method = "addChatMessage", at = @At("HEAD"), argsOnly = true, require = 0)
    private CharSequence openhouse$hideCode(CharSequence s) {
        if (s == null) return null;
        String t = openhouse.mod.Streamer.hide_codes(s.toString());
        return t == null ? s : t;
    }
}
