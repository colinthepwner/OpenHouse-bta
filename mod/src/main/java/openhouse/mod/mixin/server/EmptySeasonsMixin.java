package openhouse.mod.mixin.server;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.data.gamerule.GameRule;
import net.minecraft.core.data.gamerule.GameRules;
import net.minecraft.core.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = World.class, remap = false)
public abstract class EmptySeasonsMixin {
    @WrapOperation(method = "tick()V", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/world/World;getGameRuleValue(Lnet/minecraft/core/data/gamerule/GameRule;)Ljava/lang/Object;"), require = 0)
    private Object openhouse$holdClock(World w, GameRule<?> rule, Operation<Object> og) {
        if (rule == GameRules.DO_DAY_CYCLE && openhouse.mod.server.EmptySeasons.paused(w)) return Boolean.FALSE;
        return og.call(w, rule);
    }
}
