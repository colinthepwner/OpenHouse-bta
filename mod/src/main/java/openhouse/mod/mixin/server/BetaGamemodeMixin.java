package openhouse.mod.mixin.server;

import net.minecraft.core.entity.player.Player;
import net.minecraft.core.net.command.TextFormatting;
import net.minecraft.core.player.gamemode.Gamemode;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.entity.player.PlayerServer;
import openhouse.mod.server.Say;
import openhouse.mod.server.ServerRoom;
import openhouse.mod.server.VoiceRelay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = Player.class, remap = false)
public abstract class BetaGamemodeMixin {
    @Inject(method = "setGamemode", at = @At("HEAD"), require = 0)
    private void openhouse$beta(Gamemode gm, CallbackInfo ci) {
        try {
            if (!((Object) this instanceof PlayerServer) || gm == null || "survival".equals(gm.getId())) return;
            PlayerServer p = (PlayerServer) (Object) this;
            if (!VoiceRelay.is_beta(p.playerNetServerHandler)) return;
            String mode = gm.getId();
            String to_host = TextFormatting.YELLOW + p.getDisplayName() + TextFormatting.YELLOW + " plays on Beta 1.7.3, which has no " + mode
                    + " mode: on their screen they stay in survival (no flying, no " + mode + " inventory).";
            Say.to(p, TextFormatting.YELLOW + "You were put in " + mode + " mode, which Beta 1.7.3 hasn't got: you play on in survival.");
            MinecraftServer s = MinecraftServer.getInstance();
            if (s == null || s.playerList == null) return;
            for (PlayerServer q : s.playerList.playerEntities) {
                if (q == p) continue;
                boolean boss = ServerRoom.LAN ? ServerRoom.isLanHostName(q.username) : q.uuid != null && s.playerList.isOp(q.uuid);
                if (boss) Say.to(q, to_host);
            }
            ServerRoom.LOG.info("{} plays on Beta 1.7.3: {} mode can't show on their side", p.username, mode);
        } catch (Throwable ignored) { }
    }
}
