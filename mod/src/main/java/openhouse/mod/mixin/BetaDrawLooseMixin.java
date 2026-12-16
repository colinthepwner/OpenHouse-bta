package openhouse.mod.mixin;

import net.minecraft.client.render.terrain.ChunkRendererMultiDraw;
import net.minecraft.client.render.terrain.TerrainRendererMultiDraw;
import net.minecraft.client.render.tessellator.TessellatorTerrainImpl;
import openhouse.mod.beta.client.Loose;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = TerrainRendererMultiDraw.class, remap = false)
public abstract class BetaDrawLooseMixin {
    @Inject(method = "chunkDeleted", at = @At("HEAD"), require = 0)
    private void openhouse$beta_drop(ChunkRendererMultiDraw c, CallbackInfo ci) { Loose.drop(c); }
    @Inject(method = "chunkRendered", at = @At("TAIL"), require = 0)
    private void openhouse$beta_done(ChunkRendererMultiDraw c, TessellatorTerrainImpl t, int pass, CallbackInfo ci) { Loose.done(c); }
    @Inject(method = "renderTranslucentTerrain", at = @At("TAIL"), require = 0)
    private void openhouse$beta_loose(float pt, CallbackInfo ci) { Loose.draw(pt); }
}
