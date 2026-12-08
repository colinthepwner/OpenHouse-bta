package openhouse.mod.mesh.mixin;

import java.util.List;
import net.minecraft.client.render.terrain.ChunkRenderer;
import net.minecraft.core.block.entity.TileEntity;
import net.minecraft.core.world.pos.TilePos;
import openhouse.mod.mesh.Mesh;
import org.joml.Vector3i;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ChunkRenderer.class, remap = false)
public abstract class MeshChunkMixin implements Mesh.Slot, Mesh.Cr {
    @Shadow @Final protected TilePos pos;
    @Shadow @Final protected Vector3i size;
    @Shadow @Final protected List<TileEntity> renderableBlockEntities;
    @Shadow @Final protected List<TileEntity> globalRenderableBlockEntities;
    @Shadow protected boolean compiled;
    @Unique private Object openhouse$j;
    @Unique private int openhouse$g, openhouse$nf = -1000;

    @Override public Object openhouse$job() { return openhouse$j; }
    @Override public void openhouse$job(Object j) { openhouse$j = j; }
    @Override public int openhouse$gen() { return openhouse$g; }
    @Override public void openhouse$bump() { openhouse$g++; }
    @Override public int openhouse$nofill() { return openhouse$nf; }
    @Override public void openhouse$nofill(int f) { openhouse$nf = f; }
    @Override public TilePos openhouse$mpos() { return pos; }
    @Override public Vector3i openhouse$msize() { return size; }
    @Override public List<TileEntity> openhouse$tes() { return renderableBlockEntities; }
    @Override public List<TileEntity> openhouse$gtes() { return globalRenderableBlockEntities; }
    @Override public void openhouse$compiled(boolean c) { compiled = c; }
    @Override public boolean openhouse$compiled_get() { return compiled; }

    @Inject(method = "setDirty", at = @At("HEAD"), require = 0)
    private void openhouse$dirty(boolean dirty, CallbackInfo ci) {
        if (dirty) openhouse$g++;
    }
    @Inject(method = "reset", at = @At("HEAD"), require = 0)
    private void openhouse$moved(CallbackInfo ci) {
        openhouse$g++;
        if (openhouse$j != null) Mesh.moved((ChunkRenderer) (Object) this);
    }
}
