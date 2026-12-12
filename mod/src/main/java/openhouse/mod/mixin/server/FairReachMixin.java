package openhouse.mod.mixin.server;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.entity.Entity;
import net.minecraft.server.entity.player.PlayerServer;
import net.minecraft.server.net.handler.PacketHandlerServer;
import openhouse.mod.server.FairReach;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = PacketHandlerServer.class, remap = false)
public abstract class FairReachMixin {
    @WrapOperation(method = "handleEntityInteract", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/entity/player/PlayerServer;distanceToSqr(Lnet/minecraft/core/entity/Entity;)D"), require = 0)
    private double openhouse$fair(PlayerServer p, Entity target, Operation<Double> op) {
        double d = op.call(p, target);
        try {
            Boolean ok = FairReach.fair(p, target);
            if (ok != null) return ok ? 0.0 : Double.MAX_VALUE;
        } catch (Throwable ignored) { }
        return d;
    }
}
