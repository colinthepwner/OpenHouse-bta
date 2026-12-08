package openhouse.mod.mixin.server;

import net.minecraft.core.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import openhouse.mod.cmds.BackTracker;
import openhouse.mod.cmds.Perms;

@Mixin(targets = "net.minecraft.server.net.PlayerList", remap = false)
public abstract class SovPlayerListMixin {
	@Inject(method = "playerLoggedOut", at = @At("HEAD"))
	private void openhouse$sov_bye(@Coerce Player p, CallbackInfo ci) {
		Perms.logout(p);
		if (p != null && p.username != null) openhouse.mod.cmds.QolCmds.seen.put(p.username, System.currentTimeMillis());
		if (p != null && p.username != null) BackTracker.forget(p.username);
	}
}
