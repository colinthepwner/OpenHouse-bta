package openhouse.mod.mixin;

import net.minecraft.client.net.handler.PacketHandlerClient;
import net.minecraft.core.net.packet.PacketCommandManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import openhouse.mod.cmds.client.ChatProbe;

@Mixin(value = PacketHandlerClient.class, remap = false)
public abstract class SovRootsMixin {
	@Inject(method = "handleCommandManager", at = @At("HEAD"))
	private void openhouse$sov_roots(PacketCommandManager pkt, CallbackInfo ci) { try { ChatProbe.got(pkt.suggestions); } catch (Throwable ignored) { } }
}
