package openhouse.mod.mixin;

import net.minecraft.core.entity.Entity;
import net.minecraft.core.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import openhouse.mod.cmds.BackTracker;

@Mixin(value = Player.class, remap = false)
public abstract class SovPlayerMixin {
	@Inject(method = "tick", at = @At("TAIL"))
	private void openhouse$sov_track(CallbackInfo ci) {
		Player p = (Player) (Object) this;
		if (p.world != null && !p.world.isClientSide && !BackTracker.server_driven) BackTracker.tick(p);
	}

	@Inject(method = "onDeath", at = @At("HEAD"))
	private void openhouse$sov_died(Entity killer, CallbackInfo ci) {
		Player p = (Player) (Object) this;
		if (p.world != null && !p.world.isClientSide) BackTracker.died(p);
	}
}
