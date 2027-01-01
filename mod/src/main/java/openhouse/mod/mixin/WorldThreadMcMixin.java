package openhouse.mod.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.world.WorldClient;
import net.minecraft.client.gui.error.ScreenConflictWarning;
import net.minecraft.core.MinecraftException;
import openhouse.mod.WorldThread;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = Minecraft.class, remap = false)
public abstract class WorldThreadMcMixin {
    @Inject(method = "runTick", at = @At("HEAD"))
    private void openhouse$wt_head(CallbackInfo ci) { WorldThread.await(); }

    @WrapOperation(method = "runTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/world/WorldClient;updateEntities()V"))
    private void openhouse$wt_ents(WorldClient w, Operation<Void> op) {
        if (!WorldThread.use((Minecraft) (Object) this, w)) { op.call(w); return; }
        WorldThread.arm((Minecraft) (Object) this, w);
    }

    @WrapOperation(method = "runTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/world/WorldClient;tick()V"))
    private void openhouse$wt_tick(WorldClient w, Operation<Void> op) {
        if (!WorldThread.use((Minecraft) (Object) this, w)) { WorldThread.unarm(w); op.call(w); return; }
        ((WorldThreadWorldAccess) w).openhouse$wt_sleep();
        WorldThread.submit(w, () -> op.call(w));
    }

    @WrapOperation(method = "run", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;runTick()V"))
    private void openhouse$wt_due(Minecraft mc, Operation<Void> op) {
        if (WorldThread.owe(mc.currentWorld)) return;
        op.call(mc);
    }

    @WrapOperation(method = "run", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/world/WorldClient;updatingLighting()Z"))
    private boolean openhouse$wt_light(WorldClient w, Operation<Boolean> op) {
        openhouse$pay();
        return WorldThread.busy() ? false : op.call(w);
    }

    @Unique private void openhouse$pay() {
        Minecraft mc = (Minecraft) (Object) this;
        while (WorldThread.pay(mc.currentWorld)) {
            try { mc.runTick(); }
            catch (MinecraftException e) {
                mc.currentWorld = null;
                openhouse.mod.OpenHouseMod.LOG.error("MinecraftException occurred while attempting to run tick, exiting world!", e);
                mc.changeWorld(null);
                mc.displayScreen(new ScreenConflictWarning());
                WorldThread.owed = 0;
                return;
            }
        }
        if (WorldThread.owed > 0) mc.timer.partialTicks = 1F;
    }

    @Inject(method = "run", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/WorldRenderer;updateCameraAndRender(F)V"))
    private void openhouse$wt_soon(CallbackInfo ci) { WorldThread.drain_soon(); openhouse.mod.Held.frame((Minecraft) (Object) this); }

    @Inject(method = "changeWorld(Lnet/minecraft/client/world/WorldClient;Ljava/lang/String;Lnet/minecraft/core/entity/player/Player;)V", at = @At("HEAD"))
    private void openhouse$wt_change(CallbackInfo ci) { WorldThread.left(); }
}
