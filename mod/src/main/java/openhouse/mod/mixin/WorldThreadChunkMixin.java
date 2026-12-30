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
public abstract class WorldThreadChunkMixin {
    @Shadow @Final protected Map<ChunkPos, Chunk> loadedChunks;
    @Shadow @Final protected Set<Chunk> positionsToCheckIfCanDecorate;
    @Shadow @Final protected World world;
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
            for (Map.Entry<ChunkPos, Chunk> e : loadedChunks.entrySet()) if (!isChunkValid(e.getKey())) { go.add(e.getValue()); if (go.size() > 4) break; }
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
        ChunkPos p = c.pos;
        if (c.isTerrainPopulated || !isChunkValid(p)) { ci.setReturnValue(false); return; }
        boolean all = true;
        synchronized (loadedChunks) {
            ChunkPos q = new ChunkPos();
            for (int dz = -1; dz <= 1 && all; dz++) for (int dx = -1; dx <= 1; dx++) if ((dx | dz) != 0 && !loadedChunks.containsKey(p.add(dx, dz, q))) { all = false; break; }
        }
        if (!all) { ci.setReturnValue(false); return; }

        if (!DecoSpread.go(c)) { ci.setReturnValue(false); return; }
        DecoSpread.start();
        try { decorate(c); } finally { DecoSpread.end(); }
        ci.setReturnValue(true);
    }

    @Unique private final Chunk[] openhouse$wt_hot = new Chunk[4];
    @Unique private long openhouse$wt_hot_job = -1;
    @Unique private Chunk openhouse$wt_hit(int x, int z) {
        if (openhouse$wt_hot_job != WorldThread.jobs) { openhouse$wt_cold(); openhouse$wt_hot_job = WorldThread.jobs; return null; }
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
        Chunk c = op.call(self, p);
        if (!c.isAtLocation(p.x(), p.z())) return c;
        ((WorldThreadChunkAccess) this).openhouse$wt_add(c);
        Chunk won;
        synchronized (loadedChunks) { won = loadedChunks.get(c.pos); }
        return won != null ? won : c;
    }

    @WrapOperation(method = {"provideChunk", "addChunk"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/core/world/chunk/provider/ChunkProviderThreaded;handleDecoration(Lnet/minecraft/core/world/chunk/Chunk;)Z"))
    private boolean openhouse$wt_deco(ChunkProviderThreaded self, Chunk c, Operation<Boolean> op) {
        if (WorldThread.here() || !WorldThread.on(world)) return op.call(self, c);
        synchronized (positionsToCheckIfCanDecorate) { positionsToCheckIfCanDecorate.add(c); }
        return false;
    }
}
