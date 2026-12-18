package openhouse.mod.mixin.server;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import openhouse.mod.server.ServerRoom;
import net.minecraft.core.world.chunk.Chunk;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.chunk.provider.ChunkProviderServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.slf4j.Logger;

@Mixin(value = MinecraftServer.class, remap = false)
public abstract class MinecraftServerMixin {
    @Inject(method = "startServer", at = @At("RETURN"))
    private void openhouse$started(CallbackInfoReturnable<Boolean> cir) {
        if (Boolean.TRUE.equals(cir.getReturnValue())) {
            if (ServerRoom.LAN) System.out.println(ServerRoom.UP_MARKER);
            try {
                ServerRoom.get().serverStarted((MinecraftServer) (Object) this);
            } catch (Throwable t) {

                ServerRoom.LOG.warn("room codes failed to start", t);
            }
        }
    }

    @Inject(method = "doTick", at = @At("HEAD"), require = 0)
    private void openhouse$tick(CallbackInfo ci) {

        try { if (ServerRoom.OPENHOST) openhouse.mod.server.HostWindow.TICKS.incrementAndGet(); } catch (Throwable ignored) { }
        try { openhouse.mod.server.ServerBackups.tick((MinecraftServer) (Object) this); } catch (Throwable ignored) { }
        try { openhouse.mod.server.OwnerLeave.tick((MinecraftServer) (Object) this); } catch (Throwable ignored) { }
        try { openhouse.mod.server.Seamless.tick((MinecraftServer) (Object) this); } catch (Throwable ignored) { }
        try { openhouse.mod.server.NetTags.tick((MinecraftServer) (Object) this); } catch (Throwable ignored) { }
        try { openhouse.mod.MissingKeep.revive(); } catch (Throwable ignored) { }
        try { ServerRoom.lobby_tick(); } catch (Throwable ignored) { }
        try { openhouse.mod.server.EmptySeasons.tick((MinecraftServer) (Object) this); } catch (Throwable ignored) { }
        try { openhouse.mod.server.Nicks.tick((MinecraftServer) (Object) this); } catch (Throwable ignored) { }
        try { openhouse.mod.server.DigShare.tick((MinecraftServer) (Object) this); } catch (Throwable ignored) { }
        try { openhouse.mod.server.FxShare.tick((MinecraftServer) (Object) this); } catch (Throwable ignored) { }
        try { openhouse.mod.server.FarShare.tick((MinecraftServer) (Object) this); } catch (Throwable ignored) { }
        try { openhouse.mod.server.SameDataTest.tick((MinecraftServer) (Object) this); } catch (Throwable ignored) { }
        try { openhouse.mod.server.Addons.tick((MinecraftServer) (Object) this); } catch (Throwable ignored) { }
        try { if (openhouse.mod.beta.ml.ModLoader.any()) openhouse.mod.beta.ml.ModLoader.tick_server(new java.util.ArrayList<>(((MinecraftServer) (Object) this).playerList.playerEntities)); } catch (Throwable ignored) { }
        openhouse.mod.server.Stall.tick();
        if (ServerRoom.STATS_MS > 0) ServerRoom.statsTickStart();
    }

    @Inject(method = "doTick", at = @At("RETURN"), require = 0)
    private void openhouse$tickEnd(CallbackInfo ci) {
        try { openhouse.mod.server.FairReach.tick((MinecraftServer) (Object) this); } catch (Throwable ignored) { }
        if (ServerRoom.STATS_MS > 0) ServerRoom.statsTickEnd((MinecraftServer) (Object) this);
    }

    @WrapOperation(method = "commandLineParser", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/net/command/CommandManager;execute(Ljava/lang/String;Lnet/minecraft/core/net/command/CommandSource;)I"), require = 0)
    private int openhouse$lazy(net.minecraft.core.net.command.CommandManager commands, String command, net.minecraft.core.net.command.CommandSource source, Operation<Integer> op) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        if (ServerRoom.OPENHOST) {
            try {
                openhouse.mod.server.LazyCommands.Result r = openhouse.mod.server.LazyCommands.resolve((MinecraftServer) (Object) this, command);
                if (r != null && !r.command.equals(command)) {
                    ServerRoom.LOG.info("{}  →  {}", ServerRoom.hideSecret(command.trim()), ServerRoom.hideSecret(r.command));
                    command = r.command;
                }
            } catch (Throwable ignored) { }
        }
        return op.call(commands, command, source);
    }

    @WrapOperation(method = "run", at = @At(value = "INVOKE", target = "Ljava/lang/System;exit(I)V"), require = 0)
    private void openhouse$exitCode(int code, Operation<Void> op) {

        try { openhouse.mod.server.ServerBackups.atStop((MinecraftServer) (Object) this); } catch (Throwable ignored) { }
        op.call(!ServerRoom.OPENHOST ? code : ServerRoom.updateRequested ? openhouse.mod.OpenHost.UPDATE_EXIT
                : ServerRoom.restartRequested ? openhouse.mod.OpenHost.RESTART_EXIT : code);
    }

    @Inject(method = "stopServer", at = @At("HEAD"))
    private void openhouse$stopping(CallbackInfo ci) {
        try {
            ServerRoom.get().serverStopping();
        } catch (Throwable ignored) { }
        try { openhouse.mod.server.Addons.stopping((MinecraftServer) (Object) this); } catch (Throwable ignored) { }
    }

    @Inject(method = "initWorld", at = @At("HEAD"), require = 0)
    private void openhouse$waitForWorld(CallbackInfo ci) {
        ServerRoom.waitForWorld();
        try { openhouse.mod.server.ServerBackups.atStart((MinecraftServer) (Object) this); } catch (Throwable ignored) { }
    }

    @WrapOperation(method = "initWorld", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/world/chunk/provider/ChunkProviderServer;prepareChunk(II)Lnet/minecraft/core/world/chunk/Chunk;"), require = 0)
    private Chunk openhouse$spawnArea(ChunkProviderServer chunks, int x, int z, Operation<Chunk> op) {

        return ServerRoom.LAN && !"173".equals(openhouse.gate.Gate.copy()) ? null : op.call(chunks, x, z);
    }

    @WrapOperation(method = "doTick", at = @At(value = "INVOKE", target = "Lorg/slf4j/Logger;error(Ljava/lang/String;Ljava/lang/Object;Ljava/lang/Object;)V"), require = 0)
    private void openhouse$tickError(Logger log, String msg, Object a, Object b, Operation<Void> op) {
        op.call(log, msg, a, b);
        if (b instanceof Throwable) ServerRoom.lastTickError = (Throwable) b;
    }

    @WrapOperation(method = "doTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/MinecraftServer;initiateShutdown()V"), require = 0)
    private void openhouse$tickCrash(MinecraftServer self, Operation<Void> op) {
        try {
            ServerRoom.get().crashed(ServerRoom.lastTickError);
        } catch (Throwable ignored) { }
        op.call(self);
    }

    @WrapOperation(method = "run", at = @At(value = "INVOKE", target = "Lorg/slf4j/Logger;error(Ljava/lang/String;Ljava/lang/Throwable;)V"), require = 0)
    private void openhouse$unexpected(Logger log, String msg, Throwable t, Operation<Void> op) {
        op.call(log, msg, t);
        if (!ServerRoom.LAN || !"Unexpected exception".equals(msg)) return;
        try {
            ServerRoom.get().crashed(t);
        } catch (Throwable ignored) { }
        ((MinecraftServer) (Object) this).initiateShutdown();
    }
}
