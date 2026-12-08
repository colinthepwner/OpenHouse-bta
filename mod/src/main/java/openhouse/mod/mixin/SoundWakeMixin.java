package openhouse.mod.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import openhouse.mod.QuickWait;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(targets = "paulscode.sound.SoundSystem", remap = false)
public abstract class SoundWakeMixin {

    @WrapOperation(method = "init", at = @At(value = "INVOKE", target = "Lpaulscode/sound/SoundSystem;snooze(J)V"), require = 0)
    private void openhouse$started(long ms, Operation<Void> op) {
        Thread t = QuickWait.sound_thread(this);
        if (!QuickWait.wait(ms, () -> t == null || t.isAlive())) op.call(ms);
    }

    @WrapOperation(method = "newLibrary", at = @At(value = "INVOKE", target = "Lpaulscode/sound/SoundSystem;snooze(J)V"), require = 0)
    private void openhouse$loaded(long ms, Operation<Void> op) {
        if (!QuickWait.wait(ms, () -> QuickWait.sound_up(this))) op.call(ms);
    }

    @WrapOperation(method = "cleanup", at = @At(value = "INVOKE", target = "Lpaulscode/sound/SoundSystem;snooze(J)V"), require = 0)
    private void openhouse$gone(long ms, Operation<Void> op) {
        Thread t = QuickWait.sound_thread(this);
        if (!QuickWait.wait(ms, () -> t == null || !QuickWait.sound_alive(t))) op.call(ms);
    }
}
