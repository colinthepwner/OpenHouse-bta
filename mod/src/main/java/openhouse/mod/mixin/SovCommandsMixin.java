package openhouse.mod.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.core.net.command.CommandManager;
import net.minecraft.core.net.command.CommandSource;
import openhouse.mod.cmds.Hooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = CommandManager.class, remap = false)
public abstract class SovCommandsMixin {
	@Shadow private CommandDispatcher<CommandSource> DISPATCHER;

	@WrapOperation(method = "init", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/net/command/CommandManager$CommandRegistry;register(Lcom/mojang/brigadier/CommandDispatcher;)V"))
	private void openhouse$sov_tag(CommandManager.CommandRegistry reg, CommandDispatcher<CommandSource> d, Operation<Void> op) {
		Hooks.registering(reg, d, () -> op.call(reg, d));
	}

	@Inject(method = "init", at = @At("TAIL"))
	private void openhouse$sov_aliases(CallbackInfo ci) { Hooks.registered(DISPATCHER); }

	@ModifyVariable(method = "execute", at = @At("HEAD"), argsOnly = true)
	private String openhouse$sov_fix_and_check(String cmd, String same, CommandSource src) throws CommandSyntaxException {
		return Hooks.running(DISPATCHER, cmd, src);
	}
}
