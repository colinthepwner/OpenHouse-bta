package openhouse.mod.mixin;

import net.minecraft.client.Minecraft;
import openhouse.mod.Splash;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = Minecraft.class, remap = false, priority = 500)
public abstract class SplashMixin {
    @Inject(method = "startGame", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;loadScreen()V", ordinal = 4, shift = At.Shift.AFTER), require = 0)
    private void openhouse$splash_early(CallbackInfo ci) { try { Splash.start((Minecraft) (Object) this); } catch (Throwable ignored) { } }

    @Inject(method = "startGame", at = @At("RETURN"), require = 0)
    private void openhouse$splash_start(CallbackInfo ci) { try { Splash.start((Minecraft) (Object) this); } catch (Throwable ignored) { } }

    @Inject(method = "runTick", at = @At("HEAD"), require = 0)
    private void openhouse$splash_tick(CallbackInfo ci) { try { Splash.tick((Minecraft) (Object) this); } catch (Throwable ignored) { } }
}
