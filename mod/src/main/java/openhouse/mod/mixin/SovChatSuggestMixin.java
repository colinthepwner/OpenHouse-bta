package openhouse.mod.mixin;

import com.mojang.brigadier.suggestion.Suggestion;
import net.minecraft.client.gui.chat.GuiElementChatSuggestions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import openhouse.mod.cmds.client.Preview;

import java.util.List;

@Mixin(value = GuiElementChatSuggestions.class, remap = false)
public abstract class SovChatSuggestMixin {
	@Shadow public boolean hidden;
	@Shadow private List<Suggestion> suggestions;

	@Inject(method = "drawScreen", at = @At("HEAD"), cancellable = true)
	private void openhouse$sov_quiet(CallbackInfo ci) {
		Preview.sugg_rows = hidden || suggestions == null ? 0 : suggestions.size();
		if (Preview.active) ci.cancel();
	}

	@Inject(method = "colorCodeText", at = @At("RETURN"), cancellable = true)
	private void openhouse$sov_not_red(String text, boolean slash, CallbackInfoReturnable<String> cir) {
		try { String s = Preview.unred(text, cir.getReturnValue()); if (s != null) cir.setReturnValue(s); } catch (Throwable ignored) { }
	}
}
