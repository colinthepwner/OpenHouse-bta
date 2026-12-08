package openhouse.mod.mixin;

import net.minecraft.core.world.World;
import net.minecraft.core.world.type.overworld.WorldTypeOverworld;
import net.minecraft.core.world.type.overworld.WorldTypeOverworldHell;
import net.minecraft.core.world.type.overworld.WorldTypeOverworldParadise;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = { WorldTypeOverworld.class, WorldTypeOverworldHell.class, WorldTypeOverworldParadise.class }, remap = false)
public abstract class WorldTypeSunMixin {
    @Inject(method = "getCelestialAngle(Lnet/minecraft/core/world/World;JF)F", at = @At("RETURN"), cancellable = true, require = 0)
    private void openhouse$hosts(World w, long time, float pt, CallbackInfoReturnable<Float> cir) {
        try { cir.setReturnValue(openhouse.mod.Sun.angle(w, cir.getReturnValue())); } catch (Throwable ignored) { }
    }
}
