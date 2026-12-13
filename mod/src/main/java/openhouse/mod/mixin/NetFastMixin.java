package openhouse.mod.mixin;

import java.net.Socket;
import net.minecraft.core.net.NetworkManager;
import net.minecraft.core.net.handler.PacketHandler;
import net.minecraft.core.net.packet.Packet;
import openhouse.mod.Solo;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = NetworkManager.class, remap = false)
public abstract class NetFastMixin {
    @Shadow @Final private Thread writeThread;
    @Unique private boolean openhouse$solo;

    @Inject(method = "<init>(Ljava/net/Socket;Ljava/lang/String;Lnet/minecraft/core/net/handler/PacketHandler;IZ)V", at = @At("RETURN"), require = 0)
    private void openhouse$nodelay(Socket s, String name, PacketHandler h, int tp, boolean silent, CallbackInfo ci) {
        try {
            if (s == null || s.getInetAddress() == null || !s.getInetAddress().isLoopbackAddress()) return;
            s.setTcpNoDelay(true);
            openhouse$solo = Solo.port != 0 && s.getPort() == Solo.port;
        } catch (Throwable ignored) { }
    }

    @Inject(method = "addToSendQueue", at = @At("TAIL"), require = 0)
    private void openhouse$wake(Packet p, CallbackInfo ci) {
        if (!openhouse$solo || !Solo.client()) return;
        Thread w = writeThread;
        if (w != null) w.interrupt();
    }
}
