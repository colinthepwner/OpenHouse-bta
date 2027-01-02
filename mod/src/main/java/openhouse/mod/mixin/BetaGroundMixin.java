package openhouse.mod.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.core.world.World;
import net.minecraft.core.world.generate.chunk.ChunkGenerator;
import net.minecraft.core.world.generate.chunk.ChunkGeneratorResult;
import openhouse.mod.beta.Pops;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = ChunkGenerator.class, remap = false)
public abstract class BetaGroundMixin {
    @Shadow @Final protected World world;

    @ModifyExpressionValue(method = "generate", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/world/generate/chunk/ChunkGenerator;doBlockGeneration(Lnet/minecraft/core/world/chunk/Chunk;)Lnet/minecraft/core/world/generate/chunk/ChunkGeneratorResult;"), require = 0)
    private ChunkGeneratorResult openhouse$beta_ground(ChunkGeneratorResult r, int cx, int cz) {
        if (Pops.any_ground()) Pops.ground(world, cx, cz, r);
        return r;
    }
}
