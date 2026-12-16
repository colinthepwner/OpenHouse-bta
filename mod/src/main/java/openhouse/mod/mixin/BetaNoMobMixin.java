package openhouse.mod.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.net.handler.PacketHandlerClient;
import net.minecraft.core.entity.Mob;
import net.minecraft.core.net.packet.PacketAddMob;
import openhouse.mod.beta.Beta;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = PacketHandlerClient.class, remap = false)
public abstract class BetaNoMobMixin {
    @Inject(method = "handleAddMob", at = @At(value = "FIELD", target = "Lnet/minecraft/core/entity/Mob;serverPosX:I", opcode = Opcodes.PUTFIELD, ordinal = 0), cancellable = true, require = 0)
    private void openhouse$none(PacketAddMob p, CallbackInfo ci, @Local Mob mob) {
        if (mob != null) return;
        Beta.log_once("no mob for id " + p.type);
        ci.cancel();
    }
}
