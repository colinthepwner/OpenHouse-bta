package openhouse.mod.mixin.server;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.net.NetworkListenThread;
import openhouse.mod.Solo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = NetworkListenThread.class, remap = false)
public abstract class SoloFlushMixin {
    @Shadow public MinecraftServer mcServer;

    @Inject(method = "handleNetworkListenThread", at = @At("TAIL"), require = 0)
    private void openhouse$flush(CallbackInfo ci) {
        if (!Solo.SERVER || Solo.paused) return;
        try { MinecraftServer s = mcServer; if (s != null && s.playerList != null) s.playerList.onTick(); } catch (Throwable ignored) { }
    }
}
