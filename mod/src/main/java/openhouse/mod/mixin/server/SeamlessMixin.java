package openhouse.mod.mixin.server;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.net.packet.Packet;
import net.minecraft.core.net.packet.PacketPlayerAction;
import net.minecraft.server.entity.player.PlayerServer;
import net.minecraft.server.net.PlayerList;
import net.minecraft.server.net.handler.PacketHandlerServer;
import openhouse.mod.server.Seamless;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = PacketHandlerServer.class, remap = false)
public abstract class SeamlessMixin {
    @Shadow private PlayerServer playerEntity;
    @Unique private int openhouse$dx, openhouse$dy, openhouse$dz;
    @Unique private net.minecraft.core.util.helper.Side openhouse$dside;
    @Unique private long openhouse$digAt;

    @Inject(method = "handlePlayerAction", at = @At("HEAD"), require = 0)
    private void openhouse$dig(PacketPlayerAction a, CallbackInfo ci) {

        if (a.action <= 2 && playerEntity != null) {
            double dx = playerEntity.x - (a.xPosition + 0.5), dy = playerEntity.y - (a.yPosition + 0.5), dz = playerEntity.z - (a.zPosition + 0.5);
            openhouse.mod.server.DigShare.dbg("action " + a.action + " at " + a.xPosition + " " + a.yPosition + " " + a.zPosition + " from " + playerEntity.username
                    + " at " + String.format("%.2f %.2f %.2f", playerEntity.x, playerEntity.y, playerEntity.z) + " dist " + String.format("%.2f", Math.sqrt(dx * dx + dy * dy + dz * dz))
                    + " reach " + playerEntity.getGamemode().getBlockReachDistance() + " canInteract " + playerEntity.canInteract() + " held " + playerEntity.getHeldObject()
                    + " mode " + playerEntity.getGamemode().getId() + " modeCanInteract " + playerEntity.getGamemode().canInteract() + " alive " + playerEntity.isAlive() + " hp " + playerEntity.getHealth() + " spawnProt " + net.minecraft.server.MinecraftServer.getInstance().spawnProtectionRange);
        }
        if (a.action == 0 || a.action == 1) {
            openhouse$dx = a.xPosition; openhouse$dy = a.yPosition; openhouse$dz = a.zPosition; openhouse$dside = a.side;
            openhouse$digAt = System.currentTimeMillis();
        } else if (a.action == 2) openhouse$digAt = 0;
    }

    @Inject(method = "handleErrorMessage", at = @At("HEAD"), require = 0)
    private void openhouse$dropped(String msg, Object[] args, CallbackInfo ci) {
        try {

            if (openhouse$digAt > 0 && System.currentTimeMillis() - openhouse$digAt < 500 && playerEntity != null)
                Seamless.finishDig(playerEntity.playerController, openhouse$dx, openhouse$dy, openhouse$dz, openhouse$dside);
        } catch (Throwable ignored) { }
    }

    @WrapOperation(method = "handleErrorMessage", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/net/PlayerList;sendPacketToAllPlayers(Lnet/minecraft/core/net/packet/Packet;)V"), require = 0)
    private void openhouse$leaveLater(PlayerList list, Packet p, Operation<Void> op) {
        try { Seamless.lost(list, p); } catch (Throwable t) { op.call(list, p); }
    }
}
