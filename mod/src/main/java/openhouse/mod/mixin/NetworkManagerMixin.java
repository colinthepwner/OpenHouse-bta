package openhouse.mod.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.List;
import net.minecraft.core.net.NetworkManager;
import net.minecraft.core.net.handler.PacketHandler;
import net.minecraft.core.net.packet.Packet;
import net.minecraft.core.net.packet.PacketCustomPayload;
import openhouse.mod.ModWrap;
import openhouse.mod.voice.VoiceWire;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(value = NetworkManager.class, remap = false)
public abstract class NetworkManagerMixin implements openhouse.mod.LastRead {
    @Shadow private PacketHandler packetListener;
    @org.spongepowered.asm.mixin.Unique private volatile long openhouse$read = System.currentTimeMillis();
    @Override public long openhouse$lastRead() { return openhouse$read; }

    @WrapOperation(method = "readPacket", at = @At(value = "INVOKE", target = "Ljava/util/List;add(Ljava/lang/Object;)Z"), require = 0)
    private boolean openhouse$voice(List<Object> list, Object p, Operation<Boolean> op) {
        openhouse.mod.PacketTrail.seen(p);
        openhouse$read = System.currentTimeMillis();
        if (p instanceof PacketCustomPayload && openhouse.bridge.Bridge.BRIDGED.equals(((PacketCustomPayload) p).channel)) {
            ModWrap.mark((NetworkManager) (Object) this);
            return true;
        }
        if (p instanceof PacketCustomPayload && VoiceWire.CHANNEL.equals(((PacketCustomPayload) p).channel)) {
            byte[] d = ((PacketCustomPayload) p).data;
            PacketHandler h = packetListener;
            VoiceWire.Sink s = h == null ? null : h.isServerHandler() ? VoiceWire.server : VoiceWire.client;
            if (d != null && s != null) {
                try { s.got(h, d); } catch (Throwable ignored) { }
            }
            return true;
        }
        return op.call(list, p);
    }

    @org.spongepowered.asm.mixin.injection.Inject(method = "onNetworkError", at = @At("HEAD"), require = 0)
    private void openhouse$trail(Exception e, org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
        if (e instanceof java.io.IOException) System.out.println("[openhouse] connection broke reading (" + e.getMessage() + "); last packets read: " + openhouse.mod.PacketTrail.dump());
    }

    @WrapOperation(method = "processReadPackets", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/net/packet/Packet;handlePacket(Lnet/minecraft/core/net/handler/PacketHandler;)V"), require = 0)
    private void openhouse$payload_guard(Packet p, PacketHandler h, Operation<Void> op) {
        if (!(p instanceof PacketCustomPayload)) { if (openhouse.mod.StrangeItems.pass(p)) op.call(p, h); return; }
        try { op.call(p, h); }
        catch (RuntimeException e) {
            PacketCustomPayload c = (PacketCustomPayload) p;
            String ch = String.valueOf(c.channel);
            if (!openhouse.mod.PacketTrail.FAILED_CH.add(ch)) return;
            StackTraceElement[] st = e.getStackTrace();
            String line = "a mod's handler for channel " + ch + " (" + (c.data == null ? "no" : String.valueOf(c.data.length)) + " bytes) failed: " + e + (st.length > 0 ? " at " + st[0] : "");
            System.out.println("[openhouse] " + line + " - packet dropped, the game goes on");
            e.printStackTrace();
            try { openhouse.OhCrash.soft(line); } catch (Throwable ignored) { }
        }
    }

    @ModifyVariable(method = "addToSendQueue", at = @At("HEAD"), argsOnly = true, require = 0)
    private Packet openhouse$wrap(Packet p) {
        return ModWrap.out((NetworkManager) (Object) this, p);
    }
}
