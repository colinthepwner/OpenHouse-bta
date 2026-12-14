package openhouse.mod.mixin.server;

import net.minecraft.core.net.ICommandListener;
import net.minecraft.server.MinecraftServer;
import openhouse.mod.Solo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = MinecraftServer.class, remap = false, priority = 500)
public abstract class SoloServerMixin {
    private int openhouse$alive;

    @Inject(method = "addCommand", at = @At("HEAD"), cancellable = true, require = 0)
    private void openhouse$cmd(String line, ICommandListener l, CallbackInfo ci) {
        if (!Solo.SERVER || line == null || !line.startsWith(Solo.CMD)) return;
        ci.cancel();
        String a = line.substring(Solo.CMD.length()).trim();
        if (a.equals("pause 1")) Solo.paused = true;
        else if (a.equals("pause 0")) Solo.paused = false;
        else if (a.equals("open")) { Solo.paused = false; Solo.open_req = true; }
    }

    @Inject(method = "doTick", at = @At("HEAD"), cancellable = true, require = 0)
    private void openhouse$paused(CallbackInfo ci) {
        if (!Solo.SERVER) return;
        if (Solo.open_req) { Solo.open_req = false; try { openhouse.mod.server.ServerRoom.open_solo(); } catch (Throwable t) { openhouse.mod.server.ServerRoom.LOG.warn("Open to Friends from single player failed", t); } }
        if (!Solo.paused) return;
        ci.cancel();

        if (++openhouse$alive % 20 == 0) try { ((MinecraftServer) (Object) this).playerList.sendPacketToAllPlayers(new net.minecraft.core.net.packet.PacketKeepAlive()); } catch (Throwable ignored) { }
    }
}
