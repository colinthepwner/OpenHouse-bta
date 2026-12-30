package openhouse.mod.mixin;

import openhouse.mod.OpenHouseMod;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = Minecraft.class, remap = false)
public abstract class MinecraftMixin {

    @Inject(method = "startGame", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/block/Block;initializeBlocks()V", shift = At.Shift.AFTER), require = 0)
    private void openhouse$layer_init(CallbackInfo ci) { OpenHouseMod.layer_init(); }

    @Inject(method = "startGame", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/lang/I18n;initialize(Ljava/lang/String;)V", shift = At.Shift.AFTER), require = 0)
    private void openhouse$layer_init71(CallbackInfo ci) { OpenHouseMod.layer_init(); }

    @Inject(method = "run", at = @At("HEAD"), require = 0)
    private void openhouse$start_mods(CallbackInfo ci) { OpenHouseMod.start_mods(); }

    @Inject(method = "onMinecraftCrash", at = @At("HEAD"), require = 0)
    private void openhouse$crash(net.minecraft.core.UnexpectedThrowable t, CallbackInfo ci) {
        try { if (!((Minecraft) (Object) this).hasCrashed) openhouse.mod.CrashReports.crash(t.description, t.exception); } catch (Throwable ignored) { }
    }

    @Inject(method = "startWorld", at = @At("HEAD"), cancellable = true)
    private void openhouse$startWorld(String worldDirName, CallbackInfo ci) {
        OpenHouseMod.singlePlayerWorld = worldDirName;
        if (openhouse.mod.SoloGame.held((Minecraft) (Object) this, worldDirName)) { ci.cancel(); return; }

        if (openhouse.mod.SoloGame.wanted((Minecraft) (Object) this, worldDirName)) {
            ci.cancel();
            openhouse.mod.SoloGame.open((Minecraft) (Object) this, worldDirName);
        }
    }

    @Inject(method = "createAndStartWorld", at = @At("RETURN"), require = 0)
    private void openhouse$made(net.minecraft.core.world.settings.WorldConfiguration cfg, CallbackInfo ci) {
        openhouse.mod.SoloGame.made((Minecraft) (Object) this);
    }

    @org.spongepowered.asm.mixin.injection.ModifyVariable(method = "displayScreen", at = @At("HEAD"), argsOnly = true, require = 0)
    private net.minecraft.client.gui.Screen openhouse$keep_solo_screen(net.minecraft.client.gui.Screen s) {
        return openhouse.mod.SoloGame.keep_screen((Minecraft) (Object) this, s);
    }

    @Inject(method = "startWorld", at = @At(value = "INVOKE", target = "Ljava/lang/System;gc()V"))
    private void openhouse$freshRegions(String worldDirName, CallbackInfo ci) {
        openhouse.mod.RegionFiles.release();

        openhouse.mod.WorldGuard.beforeOpen((Minecraft) (Object) this, worldDirName);
    }

    @org.spongepowered.asm.mixin.Unique private String openhouse$leaving;

    @Inject(method = "changeWorld(Lnet/minecraft/client/world/WorldClient;Ljava/lang/String;Lnet/minecraft/core/entity/player/Player;)V", at = @At("HEAD"), require = 0)
    private void openhouse$leave_head(net.minecraft.client.world.WorldClient w, String title, net.minecraft.core.entity.player.Player p, CallbackInfo ci) {
        Minecraft mc = (Minecraft) (Object) this;
        if (w == null) OpenHouseMod.on_server(mc, null, 0);
        openhouse$leaving = w == null && mc.currentWorld != null && !mc.currentWorld.isClientSide && !openhouse.mod.LocalServer.hosting()
                ? OpenHouseMod.singlePlayerWorld : null;

        if (w != null && !w.isClientSide) openhouse.mod.OwnRecipes.back();
        if (w != null && !w.isClientSide) {
            String f = OpenHouseMod.folder_of(w);
            if (f != null) OpenHouseMod.singlePlayerWorld = f;
        }
    }

    @Inject(method = "changeWorld(Lnet/minecraft/client/world/WorldClient;Ljava/lang/String;Lnet/minecraft/core/entity/player/Player;)V", at = @At("RETURN"), require = 0)
    private void openhouse$leave_done(net.minecraft.client.world.WorldClient w, String title, net.minecraft.core.entity.player.Player p, CallbackInfo ci) {
        String left = openhouse$leaving;
        openhouse$leaving = null;
        if (left != null) openhouse.mod.WorldGuard.left(left);
    }

    @Inject(method = "runTick", at = @At("HEAD"))
    private void openhouse$tick(CallbackInfo ci) {
        OpenHouseMod.clientTick((Minecraft) (Object) this);
    }
}
