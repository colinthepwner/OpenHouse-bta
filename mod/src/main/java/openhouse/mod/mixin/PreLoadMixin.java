package openhouse.mod.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Screen;
import net.minecraft.client.world.WorldClient;
import net.minecraft.core.entity.player.Player;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.world.pos.TilePos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = Minecraft.class, remap = false)
public abstract class PreLoadMixin {
    @Inject(method = "changeWorld(Lnet/minecraft/client/world/WorldClient;Ljava/lang/String;Lnet/minecraft/core/entity/player/Player;)V", at = @At("RETURN"), require = 0)
    private void openhouse$entered(WorldClient w, String title, Player p, CallbackInfo ci) {
        openhouse.mod.PreLoad.prep_done();
        try { openhouse.mod.PreLoad.entered((Minecraft) (Object) this, w); } catch (Throwable ignored) { }
    }

    @ModifyVariable(method = "displayScreen", at = @At("HEAD"), argsOnly = true, require = 0)
    private Screen openhouse$hold(Screen s) {
        try { s = openhouse.mod.IdSync.screen((Minecraft) (Object) this, s); } catch (Throwable ignored) { }
        try { s = openhouse.mod.BetaIds.screen(s); } catch (Throwable ignored) { }
        try { return openhouse.mod.PreLoad.screen((Minecraft) (Object) this, s); } catch (Throwable t) { return s; }
    }

    @WrapOperation(method = "prepareLevel", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/world/WorldClient;getSpawnPoint()Lnet/minecraft/core/world/pos/TilePos;"), require = 0)
    private TilePos openhouse$around(WorldClient w, Operation<TilePos> op) {
        TilePos sp = op.call(w);
        TilePos r = sp;
        try { r = openhouse.mod.PreLoad.spawn((Minecraft) (Object) this, w, sp); openhouse.mod.PreLoad.prep(r); } catch (Throwable t) { }
        return r;
    }

    @Inject(method = "prepareLevel", at = @At("RETURN"), require = 0)
    private void openhouse$prepped(String title, CallbackInfo ci) { openhouse.mod.PreLoad.prep_done(); }
}
