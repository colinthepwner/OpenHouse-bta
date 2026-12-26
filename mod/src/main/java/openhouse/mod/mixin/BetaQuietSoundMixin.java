package openhouse.mod.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.sound.SoundRepository;
import org.slf4j.Logger;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = SoundRepository.class, remap = false)
public abstract class BetaQuietSoundMixin {
    @WrapOperation(method = "getSoundEntry(Lnet/minecraft/core/util/collection/NamespaceID;)Lnet/minecraft/client/sound/SoundEntry;",
            at = @At(value = "INVOKE", target = "Lorg/slf4j/Logger;error(Ljava/lang/String;[Ljava/lang/Object;)V"), require = 0)
    private void openhouse$beta_no_sound(Logger l, String msg, Object[] a, Operation<Void> orig) {
        if (a != null && a.length > 1 && "minecraft".equals(a[0]) && openhouse.mod.beta.ml.ModLoader.any()) openhouse.mod.beta.Beta.log_once("no sound called " + a[1] + " in any mod: nothing plays, same as on beta");
        else orig.call(l, msg, a);
    }
}
