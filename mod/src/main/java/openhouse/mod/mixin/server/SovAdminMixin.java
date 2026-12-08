package openhouse.mod.mixin.server;

import net.minecraft.core.net.command.CommandSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import openhouse.mod.cmds.Hooks;

@Mixin(targets = "net.minecraft.server.net.command.ServerCommandSource", remap = false)
public abstract class SovAdminMixin {
	@Inject(method = "hasAdmin", at = @At("RETURN"), cancellable = true)
	private void openhouse$sov_temp_op(CallbackInfoReturnable<Boolean> cir) {
		if (Hooks.admin(cir.getReturnValueZ(), (CommandSource) this)) cir.setReturnValue(true);
	}
}
