package openhouse.mod.mixin;

import net.minecraft.client.render.culling.CameraFrustum;
import net.minecraft.client.render.terrain.ChunkRenderer;
import net.minecraft.core.world.pos.TilePos;
import openhouse.mod.CaveCull;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ChunkRenderer.class, remap = false)
public abstract class CaveCullChunkMixin implements CaveCull.Node {
    @Shadow @Final protected TilePos pos;
    @Shadow public boolean visible;
    @Unique private long openhouse$g;
    @Unique private boolean openhouse$has;
    @Unique private int openhouse$seen;

    @Override public TilePos openhouse$pos() { return pos; }
    @Override public long openhouse$graph() { return openhouse$g; }
    @Override public boolean openhouse$hasGraph() { return openhouse$has; }
    @Override public void openhouse$graph(long g) { CaveCull.graph_changed(openhouse$has, openhouse$g, g); openhouse$g = g; openhouse$has = true; }
    @Override public int openhouse$seen() { return openhouse$seen; }
    @Override public void openhouse$seen(int e) { openhouse$seen = e; }

    @Inject(method = "cull", at = @At("TAIL"), require = 0)
    private void openhouse$cave(CameraFrustum f, float pt, CallbackInfo ci) {
        if (visible && CaveCull.hidden(this)) visible = false;
    }

    @Inject(method = "reset", at = @At("HEAD"), require = 0)
    private void openhouse$forget(CallbackInfo ci) {
        if (openhouse$has) { openhouse$has = false; CaveCull.opened = true; }
        CaveCull.moved = true;
        openhouse.mod.FrameCache.grid_stale = true;

        if ((Object) this instanceof openhouse.mod.DirtyFast.Cached) ((openhouse.mod.DirtyFast.Cached) (Object) this).openhouse$frame(0);
    }
}
