package openhouse.mod.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.player.PlayerLocal;
import net.minecraft.client.input.PlayerInput;
import openhouse.mod.beta.client.SMove;
import openhouse.mod.beta.jar.BetaKeys;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = Minecraft.class, remap = false)
public abstract class BetaJarKeyMixin {
    @Shadow public PlayerLocal thePlayer;

    @Inject(method = "runTick", at = @At("HEAD"), require = 0)
    private void openhouse$beta_beat(CallbackInfo ci) { openhouse.mod.beta.jar.JarBeat.n++; }

    @WrapOperation(method = "runTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/input/PlayerInput;keyEvent(IIZ)V"), require = 0)
    private void openhouse$beta_key(PlayerInput in, int key, int mouse, boolean down, Operation<Void> op) {
        if (key == -1 || !(thePlayer instanceof BetaKeys)) { op.call(in, key, mouse, down); return; }
        SMove.told = false;
        ((BetaKeys) thePlayer).beta$handleKeyPress(key, down);
    }

    @WrapOperation(method = "runTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/input/PlayerInput;keyEvent(IZ)V"), require = 0)
    private void openhouse$beta_key7(PlayerInput in, int key, boolean down, Operation<Void> op) {
        if (!(thePlayer instanceof BetaKeys)) { op.call(in, key, down); return; }
        SMove.told = false;
        ((BetaKeys) thePlayer).beta$handleKeyPress(key, down);
    }
}
