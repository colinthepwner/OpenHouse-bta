package openhouse.mod.mixin;

import net.minecraft.client.gui.Screen;
import net.minecraft.client.gui.chat.ScreenChat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import net.minecraft.client.gui.text.TextFieldEditor;
import org.lwjgl.input.Keyboard;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Shadow;
import openhouse.mod.cmds.client.ChatProbe;
import openhouse.mod.cmds.client.Fix;
import openhouse.mod.cmds.fuzz.Resolver;
import openhouse.mod.cmds.client.Preview;

@Mixin(value = ScreenChat.class, remap = false)
public abstract class SovScreenChatMixin {
	@Shadow @Final private TextFieldEditor editor;

	@Inject(method = "init", at = @At("TAIL"))
	private void openhouse$sov_probe(CallbackInfo ci) { try { ChatProbe.maybe_ask(); } catch (Throwable ignored) { } }

	@Inject(method = "render", at = @At("TAIL"))
	private void openhouse$sov_preview(int mx, int my, float pt, CallbackInfo ci) {
		ScreenChat self = (ScreenChat) (Object) this;
		try { Preview.draw((Screen) self, self.message); } catch (Throwable t) { Preview.active = false; }
	}

	@Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
	private void openhouse$sov_tab(char ch, int key, int mx, int my, CallbackInfo ci) {
		if (key != Keyboard.KEY_TAB) return;
		ScreenChat self = (ScreenChat) (Object) this;
		try {
			Resolver.Result r = Fix.get(self.message == null ? null : self.message.trim());
			if (r == null || !r.changed) return;
			self.setText("/" + r.cmd + " ");
			editor.setCursor(10000);
			ci.cancel();
		} catch (Throwable ignored) { }
	}

	@Inject(method = "removed", at = @At("HEAD"))
	private void openhouse$sov_gone(CallbackInfo ci) { Preview.active = false; Preview.sugg_rows = 0; }
}
