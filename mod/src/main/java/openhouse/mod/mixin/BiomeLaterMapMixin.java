package openhouse.mod.mixin;

import net.minecraft.core.world.biome.data.BiomeRangeMap;
import openhouse.mod.BiomeLater;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = BiomeRangeMap.class, remap = false)
public abstract class BiomeLaterMapMixin {
    @Inject(method = { "addRange", "clear", "lock" }, at = @At("HEAD"), require = 0)
    private void openhouse$ready(CallbackInfo ci) {
        BiomeLater.ready();
    }
}
