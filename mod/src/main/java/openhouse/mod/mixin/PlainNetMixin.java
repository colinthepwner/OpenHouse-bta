package openhouse.mod.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.net.handler.PacketHandlerClient;
import net.minecraft.core.net.packet.PacketPlaySoundDirect;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = PacketHandlerClient.class, remap = false)
public abstract class PlainNetMixin {
	@Inject(method = "<init>(Lnet/minecraft/client/Minecraft;Ljava/lang/String;I)V", at = @At("RETURN"), require = 0)
	private void openhouse$where(Minecraft mc, String host, int port, CallbackInfo ci) { openhouse.mod.PlainServer.connected(host, port); }

	@Inject(method = "handlePlaySoundDirectly", at = @At("HEAD"), cancellable = true, require = 0)
	private void openhouse$hurt(PacketPlaySoundDirect p, CallbackInfo ci) {
		if (openhouse.mod.PlainServer.sound(p.soundId, p.x, p.y, p.z, p.pitch)) ci.cancel();
	}
}
