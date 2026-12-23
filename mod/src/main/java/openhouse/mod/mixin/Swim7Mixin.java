package openhouse.mod.mixin;

import net.minecraft.core.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = Player.class, remap = false)
public abstract class Swim7Mixin {
    @Unique public float openhouse$eye7 = 1.62f;
    @Shadow protected boolean sleeping;
    @Shadow protected boolean isDwarf;

    @Inject(method = "setupScale", at = @At("HEAD"), cancellable = true, require = 0)
    private void openhouse$low(CallbackInfo ci) {
        if (openhouse$eye7 != 1.62f && !sleeping && !isDwarf) ci.cancel();
    }
}
