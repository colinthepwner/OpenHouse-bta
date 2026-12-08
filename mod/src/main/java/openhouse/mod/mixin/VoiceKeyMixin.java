package openhouse.mod.mixin;

import net.minecraft.client.input.PlayerInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = PlayerInput.class, remap = false)
public abstract class VoiceKeyMixin {
    @Inject(method = "keyEvent(IIZ)V", at = @At("HEAD"), require = 0)
    private void openhouse$voice(int key, int mouse, boolean down, CallbackInfo ci) {
        if (key > 0) openhouse.mod.voice.Voice.game_key(key, down);
    }

    @Inject(method = "keyEvent(IZ)V", at = @At("HEAD"), require = 0)
    private void openhouse$voice_old(int key, boolean down, CallbackInfo ci) {
        if (key > 0) openhouse.mod.voice.Voice.game_key(key, down);
    }
}
