package openhouse.mod.mixin;

import net.minecraft.client.sound.SoundEngine;
import net.minecraft.client.sound.SoundEntry;
import net.minecraft.core.sound.SoundCategory;
import openhouse.mod.WorldThread;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = SoundEngine.class, remap = false)
public abstract class WorldThreadSinkSoundMixin {
    private SoundEngine openhouse$wt_me() { return (SoundEngine) (Object) this; }

    @Inject(method = "playSound(Ljava/lang/String;Lnet/minecraft/core/sound/SoundCategory;FF)V", at = @At("HEAD"), cancellable = true)
    private void openhouse$wt0(String s, SoundCategory c, float v, float p, CallbackInfo ci) { if (WorldThread.here()) { SoundEngine m = openhouse$wt_me(); WorldThread.soon(() -> m.playSound(s, c, v, p)); ci.cancel(); } }
    @Inject(method = "playSound(Lnet/minecraft/client/sound/SoundEntry;Lnet/minecraft/core/sound/SoundCategory;FF)V", at = @At("HEAD"), cancellable = true)
    private void openhouse$wt1(SoundEntry s, SoundCategory c, float v, float p, CallbackInfo ci) { if (WorldThread.here()) { SoundEngine m = openhouse$wt_me(); WorldThread.soon(() -> m.playSound(s, c, v, p)); ci.cancel(); } }
    @Inject(method = "playSoundAt(Ljava/lang/String;Lnet/minecraft/core/sound/SoundCategory;FFFFF)V", at = @At("HEAD"), cancellable = true)
    private void openhouse$wt2(String s, SoundCategory c, float x, float y, float z, float v, float p, CallbackInfo ci) { if (WorldThread.here()) { SoundEngine m = openhouse$wt_me(); WorldThread.soon(() -> m.playSoundAt(s, c, x, y, z, v, p)); ci.cancel(); } }
    @Inject(method = "playSoundAt(Lnet/minecraft/client/sound/SoundEntry;Lnet/minecraft/core/sound/SoundCategory;FFFFF)V", at = @At("HEAD"), cancellable = true)
    private void openhouse$wt3(SoundEntry s, SoundCategory c, float x, float y, float z, float v, float p, CallbackInfo ci) { if (WorldThread.here()) { SoundEngine m = openhouse$wt_me(); WorldThread.soon(() -> m.playSoundAt(s, c, x, y, z, v, p)); ci.cancel(); } }
    @Inject(method = "playSoundWithID(Ljava/lang/String;Lnet/minecraft/core/sound/SoundCategory;FFLjava/lang/String;)V", at = @At("HEAD"), cancellable = true)
    private void openhouse$wt4(String s, SoundCategory c, float v, float p, String id, CallbackInfo ci) { if (WorldThread.here()) { SoundEngine m = openhouse$wt_me(); WorldThread.soon(() -> m.playSoundWithID(s, c, v, p, id)); ci.cancel(); } }
    @Inject(method = "playSoundWithID(Lnet/minecraft/client/sound/SoundEntry;Lnet/minecraft/core/sound/SoundCategory;FFLjava/lang/String;)V", at = @At("HEAD"), cancellable = true)
    private void openhouse$wt5(SoundEntry s, SoundCategory c, float v, float p, String id, CallbackInfo ci) { if (WorldThread.here()) { SoundEngine m = openhouse$wt_me(); WorldThread.soon(() -> m.playSoundWithID(s, c, v, p, id)); ci.cancel(); } }
    @Inject(method = "playSoundWithIdAtPos(Ljava/lang/String;Lnet/minecraft/core/sound/SoundCategory;FFFFFLjava/lang/String;)V", at = @At("HEAD"), cancellable = true)
    private void openhouse$wt6(String s, SoundCategory c, float x, float y, float z, float v, float p, String id, CallbackInfo ci) { if (WorldThread.here()) { SoundEngine m = openhouse$wt_me(); WorldThread.soon(() -> m.playSoundWithIdAtPos(s, c, x, y, z, v, p, id)); ci.cancel(); } }
    @Inject(method = "playSoundWithIdAtPos(Lnet/minecraft/client/sound/SoundEntry;Lnet/minecraft/core/sound/SoundCategory;FFFFFLjava/lang/String;)V", at = @At("HEAD"), cancellable = true)
    private void openhouse$wt7(SoundEntry s, SoundCategory c, float x, float y, float z, float v, float p, String id, CallbackInfo ci) { if (WorldThread.here()) { SoundEngine m = openhouse$wt_me(); WorldThread.soon(() -> m.playSoundWithIdAtPos(s, c, x, y, z, v, p, id)); ci.cancel(); } }
    @Inject(method = "playMusic(Ljava/lang/String;FFFFF)V", at = @At("HEAD"), cancellable = true)
    private void openhouse$wt8(String s, float x, float y, float z, float v, float p, CallbackInfo ci) { if (WorldThread.here()) { SoundEngine m = openhouse$wt_me(); WorldThread.soon(() -> m.playMusic(s, x, y, z, v, p)); ci.cancel(); } }
    @Inject(method = "playMusic(Lnet/minecraft/client/sound/SoundEntry;FFFFF)V", at = @At("HEAD"), cancellable = true)
    private void openhouse$wt9(SoundEntry s, float x, float y, float z, float v, float p, CallbackInfo ci) { if (WorldThread.here()) { SoundEngine m = openhouse$wt_me(); WorldThread.soon(() -> m.playMusic(s, x, y, z, v, p)); ci.cancel(); } }
}
