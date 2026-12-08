package openhouse.mod.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = { "net.minecraft.client.world.chunk.provider.ChunkProviderStatic", "net.minecraft.client.world.chunk.provider.ChunkProviderDynamic" }, remap = false)
public abstract class PlantFixOldMixin {
    @Inject(method = "populate", at = @At("RETURN"), require = 0)
    private void openhouse$remesh(CallbackInfo ci, @Local(ordinal = 0, argsOnly = true) int cx, @Local(ordinal = 1, argsOnly = true) int cz) {
        try { openhouse.mod.PlantFix.decorated(net.minecraft.client.Minecraft.getMinecraft().currentWorld, cx, cz); } catch (Throwable ignored) { }
    }
}
