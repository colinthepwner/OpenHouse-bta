package openhouse.mod.mixin.server;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import openhouse.mod.server.LoginFlags;
import openhouse.mod.server.ServerRoom;
import net.minecraft.core.net.packet.PacketHandshake;
import net.minecraft.core.net.packet.PacketLogin;
import net.minecraft.core.util.helper.UUIDHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.net.handler.PacketHandlerLogin;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = PacketHandlerLogin.class, remap = false)
public abstract class PacketHandlerLoginMixin implements LoginFlags {

    @Unique private boolean openhouse$host;
    @Unique private volatile PacketLogin openhouse$checking;
    @Unique private volatile boolean openhouse$noAccount;

    @Unique private volatile String openhouse$proof;

    @Unique private static final long LOGIN_MS = 60000;
    @Unique private final long openhouse$born = System.currentTimeMillis();
    @Unique private volatile boolean openhouse$asked, openhouse$booted;

    @Inject(method = "handleLogin", at = @At("HEAD"), require = 0)
    private void openhouse$asked(PacketLogin packet, CallbackInfo ci) { openhouse$asked = true; }

    @Inject(method = "tryLogin", at = @At("HEAD"), cancellable = true, require = 0)
    private void openhouse$tooSlow(CallbackInfo ci) {
        if (openhouse$asked || openhouse$booted || System.currentTimeMillis() - openhouse$born < LOGIN_MS) return;
        openhouse$booted = true;
        try { ((PacketHandlerLogin) (Object) this).kickUser("Took too long to log in"); } catch (Throwable ignored) { }
        ci.cancel();
    }

    @Override public boolean openhouse$isHost() { return openhouse$host; }
    @Override public boolean openhouse$noAccount() { return openhouse$noAccount; }

    @Inject(method = "handleHandshake", at = @At("HEAD"), cancellable = true)
    private void openhouse$hostHandshake(PacketHandshake packet, CallbackInfo ci) {
        if (openhouse.RoomPassword.isProof(packet.username)) openhouse$proof = packet.username;
        if (!ServerRoom.isHostToken(packet.username)) return;
        openhouse$host = true;
        ((PacketHandlerLogin) (Object) this).netManager.addToSendQueue(new PacketHandshake("-"));
        ci.cancel();
    }

    @Inject(method = "handleHandshake", at = @At("HEAD"), require = 0)
    private void openhouse$betaAsk(PacketHandshake packet, CallbackInfo ci) {
        if (!ServerRoom.isHostToken(packet.username)) openhouse.mod.beta.server.Door.ask(((PacketHandlerLogin) (Object) this).netManager);
    }

    @ModifyExpressionValue(method = "handleLogin", at = @At(value = "FIELD", target = "Lnet/minecraft/server/MinecraftServer;onlineMode:Z", opcode = Opcodes.GETFIELD))
    private boolean openhouse$checkUnlessHost(boolean online) {
        return online && !openhouse$host;
    }

    @Inject(method = "lambda$handleLogin$0", at = @At("HEAD"), require = 0)
    private void openhouse$checking(PacketLogin packet, CallbackInfo ci) {
        openhouse$checking = packet;
    }

    @WrapOperation(method = "lambda$handleLogin$0", at = @At(value = "INVOKE", target = "Ljava/lang/String;equals(Ljava/lang/Object;)Z"), require = 0)
    private boolean openhouse$verifiedOrNoAccount(String answer, Object yes, Operation<Boolean> op) {
        if (answer != null && op.call(answer, yes)) return true;
        PacketLogin p = openhouse$checking;
        if (!ServerRoom.LAN || p == null || p.username == null) return false;
        Boolean account = ServerRoom.mojangAccount(p.username);
        if (account == null) return false;
        if (account && ServerRoom.playedHere(p.username)) return false;
        if (p.uuid == null) p.uuid = new java.util.UUID(0, 0);
        openhouse$noAccount = true;
        if (account) ServerRoom.LOG.info("{} is a Minecraft account that has never played in this world - letting this player in under the name, without the account", p.username);
        else ServerRoom.LOG.info("{} has no Minecraft account - letting them in without the account check", p.username);
        return true;
    }

    @WrapOperation(method = "lambda$handleLogin$0", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/util/helper/UUIDHelper;getUUIDFromName(Ljava/lang/String;)Ljava/util/UUID;"), require = 0)
    private java.util.UUID openhouse$idOfNoAccount(String name, Operation<java.util.UUID> op) {
        PacketLogin p = openhouse$checking;
        if (openhouse$noAccount && p != null) return p.uuid;
        return op.call(name);
    }

    @Inject(method = "doLogin", at = @At("HEAD"), cancellable = true)
    private void openhouse$idForNoAccount(PacketLogin packet, CallbackInfo ci) {
        java.util.UUID id = ServerRoom.playerId(packet.username, packet.uuid, openhouse$host);
        if (id != packet.uuid) {
            ServerRoom.LOG.info("{} has no Minecraft account id - keeping their stuff under {}", packet.username, id);
            packet.uuid = id;
        }
        String no = ServerRoom.loginRefusal(packet.username, packet.uuid, openhouse$proof, openhouse$host);
        if (no == null && !openhouse$host) no = openhouse.mod.beta.server.Door.refusal((PacketHandlerLogin) (Object) this, ((PacketHandlerLogin) (Object) this).netManager, packet.username);
        if (no != null) {
            ((PacketHandlerLogin) (Object) this).kickUser(no);
            ci.cancel();
            return;
        }

        try {
            java.net.SocketAddress a = ((PacketHandlerLogin) (Object) this).netManager.getRemoteAddress();
            if (a instanceof java.net.InetSocketAddress && openhouse.Host.WEB_PORTS.remove(((java.net.InetSocketAddress) a).getPort()))
                ServerRoom.LOG.info("{} is joining from MCRE (Minecraft in a web browser) - it's a different game underneath, so some things may look or act a little differently for them", packet.username);
        } catch (RuntimeException ignored) { }
    }

    @WrapOperation(method = "doLogin", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/net/PlayerList;sendPacketToAllPlayers(Lnet/minecraft/core/net/packet/Packet;)V", ordinal = 0), require = 0)
    private void openhouse$joinedQuietly(net.minecraft.server.net.PlayerList list, net.minecraft.core.net.packet.Packet p, Operation<Void> op) {
        try { openhouse.mod.server.Seamless.joined(list, p); } catch (Throwable t) { op.call(list, p); }
    }
}
