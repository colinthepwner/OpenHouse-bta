package openhouse.mod.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.block.entity.TileEntity;
import net.minecraft.core.entity.Entity;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.enums.LightLayer;
import net.minecraft.core.sound.SoundCategory;
import net.minecraft.core.util.helper.MathHelper;
import net.minecraft.core.world.LevelListener;
import net.minecraft.core.world.ProgressListener;
import net.minecraft.core.world.World;
import net.minecraft.core.world.lighting.LightingEngine;
import openhouse.mod.WorldThread;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = World.class, remap = false)
public abstract class WorldThreadWorldMixin {
    @Shadow public abstract boolean isChunkLoaded(int x, int z);

    private boolean openhouse$wt_lists() { World w = (World) (Object) this; return WorldThread.here() ? !WorldThread.pass_now() : WorldThread.on(w) && WorldThread.busy(); }

    @Inject(method = "entityJoinedWorld", at = @At("HEAD"), cancellable = true)
    private void openhouse$wt_join(Entity e, CallbackInfoReturnable<Boolean> ci) {
        if (!openhouse$wt_lists()) return;

        if (!(e instanceof Player) && !isChunkLoaded(MathHelper.floor(e.x / 16.0), MathHelper.floor(e.z / 16.0))) { ci.setReturnValue(false); return; }
        World w = (World) (Object) this;
        WorldThread.later(() -> w.entityJoinedWorld(e));
        ci.setReturnValue(true);
    }

    @Inject(method = "addLoadedEntities", at = @At("HEAD"), cancellable = true)
    private void openhouse$wt_loaded(List<Entity> list, CallbackInfo ci) {
        if (!openhouse$wt_lists()) return;
        World w = (World) (Object) this;

        List<Entity> copy;
        if (WorldThread.here() || !WorldThread.locks(w)) copy = new ArrayList<>(list);
        else { WorldThread.ents.lock(); try { copy = new ArrayList<>(list); } finally { WorldThread.ents.unlock(); } }
        WorldThread.later(() -> w.addLoadedEntities(copy));
        ci.cancel();
    }

    @Inject(method = "addWeatherEffect", at = @At("HEAD"), cancellable = true)
    private void openhouse$wt_bolt(Entity e, CallbackInfoReturnable<Boolean> ci) {
        if (!openhouse$wt_lists()) return;
        World w = (World) (Object) this;
        WorldThread.later(() -> w.addWeatherEffect(e));
        ci.setReturnValue(true);
    }

    @Inject(method = "saveWorld", at = @At("HEAD"), cancellable = true)
    private void openhouse$wt_save(boolean now, ProgressListener pl, boolean level, CallbackInfo ci) {
        World w = (World) (Object) this;
        if (WorldThread.here()) { WorldThread.later(() -> w.saveWorld(now, pl, level)); ci.cancel(); }

        else if (WorldThread.on(w)) {
            WorldThread.await();
            if (now) try { openhouse.mod.Deco.finish(w); } catch (Throwable t) { openhouse.mod.OpenHouseMod.LOG.warn("single player: the decoration finished for a save threw", t); }
        }
    }

    @WrapOperation(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/world/World;updateSleepingPlayers()V"))
    private void openhouse$wt_sleep(World w, Operation<Void> op) { if (!WorldThread.here()) op.call(w); }

    @WrapOperation(method = "updatingLighting", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/world/lighting/LightingEngine;updatingLighting()Z"))
    private boolean openhouse$wt_light(LightingEngine le, Operation<Boolean> op) {

        boolean wt = WorldThread.here() && !openhouse.mod.Deco.beside();
        if (!wt && !WorldThread.light.tryLock()) return false;
        if (wt) WorldThread.light.lock();
        try { return op.call(le); } finally { WorldThread.light.unlock(); }
    }

    @WrapOperation(method = "scheduleLightingUpdate(Lnet/minecraft/core/enums/LightLayer;Lnet/minecraft/core/world/pos/TilePos;Lnet/minecraft/core/world/pos/TilePos;)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/world/lighting/LightingEngine;scheduleLightingUpdate(Lnet/minecraft/core/enums/LightLayer;IIIIII)V"))
    private void openhouse$wt_sched(LightingEngine le, LightLayer l, int a, int b, int c, int d, int e, int f, Operation<Void> op) {
        boolean wt = WorldThread.here() && !openhouse.mod.Deco.beside();
        if (!wt && !WorldThread.light.tryLock()) {
            WorldThread.later(() -> { WorldThread.light.lock(); try { op.call(le, l, a, b, c, d, e, f); } finally { WorldThread.light.unlock(); } });
            return;
        }
        if (wt) WorldThread.light.lock();
        try { op.call(le, l, a, b, c, d, e, f); } finally { WorldThread.light.unlock(); }
    }

    @WrapOperation(method = "*", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/world/LevelListener;blockChanged(III)V"), require = 0)
    private void openhouse$wt_l0(LevelListener l, int x, int y, int z, Operation<Void> op) {
        if (WorldThread.here()) WorldThread.soon(() -> op.call(l, x, y, z)); else op.call(l, x, y, z);
    }
    @WrapOperation(method = "*", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/world/LevelListener;setBlocksDirty(IIIIII)V"), require = 0)
    private void openhouse$wt_l1(LevelListener l, int a, int b, int c, int d, int e, int f, Operation<Void> op) {
        if (WorldThread.here()) WorldThread.soon(() -> op.call(l, a, b, c, d, e, f)); else op.call(l, a, b, c, d, e, f);
    }
    @WrapOperation(method = "*", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/world/LevelListener;playSound(Lnet/minecraft/core/entity/Entity;Ljava/lang/String;Lnet/minecraft/core/sound/SoundCategory;DDDFF)V"), require = 0)
    private void openhouse$wt_l2(LevelListener l, Entity en, String s, SoundCategory sc, double x, double y, double z, float v, float p, Operation<Void> op) {
        if (WorldThread.here()) WorldThread.soon(() -> op.call(l, en, s, sc, x, y, z, v, p)); else op.call(l, en, s, sc, x, y, z, v, p);
    }
    @WrapOperation(method = "*", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/world/LevelListener;addParticle(Ljava/lang/String;DDDDDDIDZ)V"), require = 0)
    private void openhouse$wt_l3(LevelListener l, String s, double a, double b, double c, double d, double e, double f, int g, double h, boolean i, Operation<Void> op) {
        if (WorldThread.here()) WorldThread.soon(() -> op.call(l, s, a, b, c, d, e, f, g, h, i)); else op.call(l, s, a, b, c, d, e, f, g, h, i);
    }
    @WrapOperation(method = "*", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/world/LevelListener;addParticle(Ljava/lang/String;DDDDDDIZ)V"), require = 0)
    private void openhouse$wt_l4(LevelListener l, String s, double a, double b, double c, double d, double e, double f, int g, boolean i, Operation<Void> op) {
        if (WorldThread.here()) WorldThread.soon(() -> op.call(l, s, a, b, c, d, e, f, g, i)); else op.call(l, s, a, b, c, d, e, f, g, i);
    }
    @WrapOperation(method = "*", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/world/LevelListener;entityAdded(Lnet/minecraft/core/entity/Entity;)V"), require = 0)
    private void openhouse$wt_l5(LevelListener l, Entity e, Operation<Void> op) {
        if (WorldThread.here()) WorldThread.soon(() -> op.call(l, e)); else op.call(l, e);
    }
    @WrapOperation(method = "*", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/world/LevelListener;entityRemoved(Lnet/minecraft/core/entity/Entity;)V"), require = 0)
    private void openhouse$wt_l6(LevelListener l, Entity e, Operation<Void> op) {
        if (WorldThread.here()) WorldThread.soon(() -> op.call(l, e)); else op.call(l, e);
    }
    @WrapOperation(method = "*", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/world/LevelListener;allChanged(ZZ)V"), require = 0)
    private void openhouse$wt_l7(LevelListener l, boolean a, boolean b, Operation<Void> op) {
        if (WorldThread.here()) WorldThread.soon(() -> op.call(l, a, b)); else op.call(l, a, b);
    }
    @WrapOperation(method = "*", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/world/LevelListener;playStreamingMusic(Ljava/lang/String;Ljava/lang/String;III)V"), require = 0)
    private void openhouse$wt_l8(LevelListener l, String a, String b, int x, int y, int z, Operation<Void> op) {
        if (WorldThread.here()) WorldThread.soon(() -> op.call(l, a, b, x, y, z)); else op.call(l, a, b, x, y, z);
    }
    @WrapOperation(method = "*", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/world/LevelListener;tileEntityChanged(IIILnet/minecraft/core/block/entity/TileEntity;)V"), require = 0)
    private void openhouse$wt_l9(LevelListener l, int x, int y, int z, TileEntity te, Operation<Void> op) {
        if (WorldThread.here()) WorldThread.soon(() -> op.call(l, x, y, z, te)); else op.call(l, x, y, z, te);
    }
    @WrapOperation(method = "*", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/world/LevelListener;levelEvent(Lnet/minecraft/core/entity/player/Player;IIIII)V"), require = 0)
    private void openhouse$wt_l10(LevelListener l, Player p, int a, int b, int c, int d, int e, Operation<Void> op) {
        if (WorldThread.here()) WorldThread.soon(() -> op.call(l, p, a, b, c, d, e)); else op.call(l, p, a, b, c, d, e);
    }
}
