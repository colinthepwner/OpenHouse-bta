package openhouse.mod.mixin;

import net.minecraft.core.world.World;
import net.minecraft.core.world.chunk.Chunk;
import net.minecraft.core.world.generate.chunk.ChunkDecorator;
import net.minecraft.core.world.generate.chunk.ChunkGenerator;
import openhouse.mod.Terrain71;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ChunkGenerator.class, remap = false)
public abstract class Terrain71Mixin {
    @Unique private ChunkDecorator openhouse$more;

    @Inject(method = "<init>", at = @At("RETURN"), require = 0)
    private void openhouse$take(World w, ChunkDecorator d, CallbackInfo ci) { openhouse$more = Terrain71.take(w); }

    @Inject(method = "decorate", at = @At("RETURN"), require = 0)
    private void openhouse$after(Chunk c, CallbackInfo ci) { if (openhouse$more != null) Terrain71.after(openhouse$more, c); }
}
