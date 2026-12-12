package openhouse.mod.mixin.server;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.entity.Entity;
import net.minecraft.core.entity.monster.MobMonster;
import net.minecraft.core.util.helper.DamageType;
import net.minecraft.server.entity.player.PlayerServer;
import openhouse.mod.server.FairReach;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = MobMonster.class, remap = false)
public abstract class MobLagMixin {
    @WrapOperation(method = "attackEntity", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/entity/Entity;hurt(Lnet/minecraft/core/entity/Entity;ILnet/minecraft/core/util/helper/DamageType;)Z"), require = 0)
    private boolean openhouse$lagMiss(Entity victim, Entity by, int dmg, DamageType type, Operation<Boolean> op) {
        try { if (victim instanceof PlayerServer && FairReach.dodged((PlayerServer) victim, (Entity) (Object) this, 2.0)) return false; } catch (Throwable ignored) { }
        return op.call(victim, by, dmg, type);
    }
}
