package openhouse.mod.mixin.server;

import net.minecraft.core.world.generate.chunk.ChunkGenerator;
import net.minecraft.core.world.pos.ChunkPosc;
import net.minecraft.server.world.WorldServer;
import net.minecraft.server.world.chunk.provider.ChunkProviderServer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ChunkProviderServer.class, remap = false)
public abstract class BetaGenServerMixin {
    @Shadow @Final private WorldServer world;

    @Inject(method = "populate(Lnet/minecraft/core/world/pos/ChunkPosc;)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/world/generate/chunk/ChunkGenerator;decorate(Lnet/minecraft/core/world/chunk/Chunk;)V", shift = At.Shift.AFTER), require = 0)
    private void openhouse$beta_gen(ChunkPosc pos, CallbackInfo ci) {
        if (!openhouse.mod.beta.ml.ModLoader.any()) return;
        try { openhouse.mod.beta.ml.ModLoader.gen_chunk(world, pos.x(), pos.z()); } catch (Throwable t) { System.out.println("[RUBE beta] chunk gen: " + t); }
    }
}
