package openhouse.mod.mixin;

import net.minecraft.core.world.World;
import net.minecraft.core.world.chunk.Chunk;
import net.minecraft.core.world.chunk.provider.ChunkProviderThreaded;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ChunkProviderThreaded.class, remap = false)
public abstract class PlantFixMixin {
    @Shadow @Final protected World world;

    @Inject(method = "decorate", at = @At("RETURN"), require = 0)
    private void openhouse$remesh(Chunk chunk, CallbackInfo ci) {
        try { openhouse.mod.PlantFix.decorated(world, chunk.pos.x(), chunk.pos.z()); } catch (Throwable ignored) { }
    }
}
