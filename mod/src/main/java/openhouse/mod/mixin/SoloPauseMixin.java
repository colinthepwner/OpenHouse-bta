package openhouse.mod.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.Minecraft;
import openhouse.mod.Solo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = Minecraft.class, remap = false)
public abstract class SoloPauseMixin {
    @WrapOperation(method = {"run", "runTick"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;isMultiplayerWorld()Z"), require = 0)
    private boolean openhouse$pause(Minecraft mc, Operation<Boolean> op) {
        return op.call(mc) && !Solo.client();
    }
}
