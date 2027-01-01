package openhouse.mod.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.world.World;
import net.minecraft.core.world.chunk.Chunk;
import net.minecraft.core.world.chunk.provider.ChunkProviderThreaded;
import net.minecraft.core.world.pos.ChunkPos;
import net.minecraft.core.world.pos.ChunkPosc;
import openhouse.mod.Deco;
import openhouse.mod.DecoSpread;
import openhouse.mod.WorldThread;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = ChunkProviderThreaded.class, remap = false)
public abstract class WorldThreadChunkMixin implements openhouse.mod.Deco.Host {
    @Shadow @Final protected Map<ChunkPos, Chunk> loadedChunks;
    @Shadow @Final protected Set<Chunk> positionsToCheckIfCanDecorate;
    @Shadow @Final protected Map<ChunkPos, Chunk> preparedUndecoratedChunks;
    @Shadow @Final protected World world;
    @Shadow @Final protected ChunkProviderThreaded.ChunkGenThread genThread;
    @Shadow protected abstract boolean isChunkValid(ChunkPosc p);
    @Shadow public abstract void decorate(Chunk c);
    @Unique private final List<Chunk> openhouse$wt_fresh = new ArrayList<>();
    @Shadow @Final protected Chunk empty;
    @Shadow protected Chunk lastQueriedChunk;
    @Shadow protected ChunkPos lastQueriedChunkPos;
    @Shadow @Final protected static ChunkPos MIN_POS;

    @WrapOperation(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/world/chunk/provider/ChunkProviderThreaded;isChunkValid(Lnet/minecraft/core/world/pos/ChunkPosc;)Z"))
    private boolean openhouse$wt_keep(ChunkProviderThreaded self, ChunkPosc p, Operation<Boolean> op) {
        return WorldThread.here() || op.call(self, p);
    }

    @Inject(method = "tick", at = @At("RETURN"))
    private void openhouse$wt_unload(CallbackInfoReturnable<Boolean> ci) {
        if (!WorldThread.here()) return;
        List<Chunk> go = new ArrayList<>();
        synchronized (loadedChunks) {
            for (Map.Entry<ChunkPos, Chunk> e : loadedChunks.entrySet()) if (!isChunkValid(e.getKey()) && !Deco.near(e.getKey().x, e.getKey().z)) { go.add(e.getValue()); if (go.size() > 4) break; }
        }
        if (go.isEmpty()) return;
        for (Chunk c : go) { ((WorldThreadChunkAccess) this).openhouse$wt_save(c); c.onUnload(); }
        synchronized (loadedChunks) {
            for (Chunk c : go) {
                if (loadedChunks.get(c.pos) == c) loadedChunks.remove(c.pos);
                if (lastQueriedChunk == c) { lastQueriedChunkPos = MIN_POS; lastQueriedChunk = empty; }
            }
        }
        openhouse$wt_cold();
    }

    @WrapOperation(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/world/chunk/provider/ChunkProviderThreaded;addChunk(Lnet/minecraft/core/world/chunk/Chunk;)V"))
    private void openhouse$wt_fresh(ChunkProviderThreaded self, Chunk c, Operation<Void> op) {
        if (WorldThread.here()) openhouse$wt_fresh.add(c); else op.call(self, c);
    }

    @Inject(method = "tick", at = @At(value = "FIELD", opcode = Opcodes.GETFIELD, target = "Lnet/minecraft/core/world/chunk/provider/ChunkProviderThreaded;positionsToCheckIfCanDecorate:Ljava/util/Set;", ordinal = 0))
    private void openhouse$wt_add_fresh(CallbackInfoReturnable<Boolean> ci) {
        if (openhouse$wt_fresh.isEmpty()) return;
        List<Chunk> l = new ArrayList<>(openhouse$wt_fresh);
        openhouse$wt_fresh.clear();
        for (Chunk c : l) ((WorldThreadChunkAccess) this).openhouse$wt_add(c);
    }

    @Inject(method = "handleDecoration", at = @At("HEAD"), cancellable = true)
    private void openhouse$wt_handle(Chunk c, CallbackInfoReturnable<Boolean> ci) {
        if (!WorldThread.here()) return;
        if (c.isTerrainPopulated || Deco.has(c) || !openhouse$deco_ok(c)) { ci.setReturnValue(false); return; }

        if (!Deco.off || Deco.loose()) { Deco.queue(this, c); ci.setReturnValue(false); return; }

        if (!DecoSpread.go(c)) { ci.setReturnValue(false); return; }
        DecoSpread.start();
        try { decorate(c); } finally { DecoSpread.end(); }
        ci.setReturnValue(true);
    }

    @Inject(method = "saveChunk", at = @At("HEAD"), cancellable = true)
    private void openhouse$wt_half(Chunk c, org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
        if (Deco.doing(c)) ci.cancel();
    }

    public boolean openhouse$deco_ok(Chunk c) {
        ChunkPos p = c.pos;
        if (c.isTerrainPopulated || !isChunkValid(p)) return false;
        synchronized (loadedChunks) {
            if (loadedChunks.get(p) != c) return false;
            ChunkPos q = new ChunkPos();
            for (int dz = -1; dz <= 1; dz++) for (int dx = -1; dx <= 1; dx++) if ((dx | dz) != 0 && !loadedChunks.containsKey(p.add(dx, dz, q))) return false;
        }
        return true;
    }
    public void openhouse$deco_go(Chunk c) { decorate(c); }

    @Unique private final Chunk[] openhouse$wt_hot = new Chunk[4];
    @Unique private long openhouse$wt_hot_job = -1;
    @Unique private Chunk openhouse$wt_hit(int x, int z) {
        if (openhouse$wt_hot_job != WorldThread.hot) { openhouse$wt_cold(); openhouse$wt_hot_job = WorldThread.hot; return null; }
        Chunk c = openhouse$wt_hot[(x & 1) | (z & 1) << 1];
        return c != null && c.isAtLocation(x, z) ? c : null;
    }
    @Unique private void openhouse$wt_cold() { for (int i = 0; i < 4; i++) openhouse$wt_hot[i] = null; }

    @Inject(method = "isChunkLoaded", at = @At("HEAD"), cancellable = true)
    private void openhouse$wt_loaded(ChunkPosc p, CallbackInfoReturnable<Boolean> ci) {
        if (!WorldThread.here()) return;
        if (openhouse$wt_hit(p.x(), p.z()) != null) { ci.setReturnValue(true); return; }
        synchronized (loadedChunks) { ci.setReturnValue(loadedChunks.containsKey(p)); }
    }

    @Inject(method = "provideChunk", at = @At("HEAD"), cancellable = true)
    private void openhouse$wt_provide(ChunkPosc p, boolean priority, CallbackInfoReturnable<Chunk> ci) {
        if (!WorldThread.here()) return;
        if (Deco.live) Deco.check();
        int x = p.x(), z = p.z();
        Chunk c = openhouse$wt_hit(x, z);
        if (c != null) { ci.setReturnValue(c); return; }
        synchronized (loadedChunks) { c = loadedChunks.get(p); }
        if (c == null) return;
        openhouse$wt_hot[(x & 1) | (z & 1) << 1] = c;
        if (!c.isTerrainPopulated) ((WorldThreadChunkAccess) this).openhouse$wt_deco(c);
        ci.setReturnValue(c);
    }

    @WrapOperation(method = "provideChunk", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/world/chunk/provider/ChunkProviderThreaded;loadChunk(Lnet/minecraft/core/world/pos/ChunkPosc;)Lnet/minecraft/core/world/chunk/Chunk;"))
    private Chunk openhouse$wt_make(ChunkProviderThreaded self, ChunkPosc p, Operation<Chunk> op) {
        if (!WorldThread.on(world)) return op.call(self, p);
        Chunk got = openhouse$wt_wait(p);
        Deco.hold(1);
        try {

            Chunk c = got;
            if (c == null) synchronized (preparedUndecoratedChunks) { c = preparedUndecoratedChunks.remove(p); }
            if (c != null) Deco.taken++; else { Deco.onspot++; c = op.call(self, p); }
            if (!c.isAtLocation(p.x(), p.z())) return c;
            ((WorldThreadChunkAccess) this).openhouse$wt_add(c);
            Chunk won;
            synchronized (loadedChunks) { won = loadedChunks.get(c.pos); }
            return won != null ? won : c;
        } finally { Deco.hold(-1); }
    }

    @Unique private Chunk openhouse$wt_wait(ChunkPosc p) {
        if (!Deco.can_wait()) return null;
        ChunkPos q = new ChunkPos(p);
        for (int i = 0; i < 10; i++) {
            Chunk c;
            synchronized (preparedUndecoratedChunks) { c = preparedUndecoratedChunks.remove(q); }
            if (c == null) synchronized (loadedChunks) { c = loadedChunks.get(q); }
            if (c != null) { if (i > 0) Deco.waited++; return c; }
            if (i == 0) genThread.queueChunk(q);
            java.util.ArrayList<ChunkPos> l = ((WorldThreadGenAccess) genThread).openhouse$wt_queue();
            synchronized (l) { int at = l.indexOf(q); if (at > 0) l.add(0, l.remove(at)); }
            if (!Deco.wait_here()) return null;
        }
        return null;
    }

    @WrapOperation(method = {"provideChunk", "addChunk"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/core/world/chunk/provider/ChunkProviderThreaded;handleDecoration(Lnet/minecraft/core/world/chunk/Chunk;)Z"))
    private boolean openhouse$wt_deco(ChunkProviderThreaded self, Chunk c, Operation<Boolean> op) {
        if (WorldThread.here() || !WorldThread.on(world)) return op.call(self, c);
        synchronized (positionsToCheckIfCanDecorate) { positionsToCheckIfCanDecorate.add(c); }
        return false;
    }
}
