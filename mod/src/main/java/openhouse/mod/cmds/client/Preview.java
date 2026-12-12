package openhouse.mod.cmds.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Screen;
import net.minecraft.client.gui.hud.component.HudComponent;
import net.minecraft.client.gui.hud.component.HudComponents;
import net.minecraft.core.net.command.TextFormatting;
import openhouse.mod.cmds.fuzz.Resolver;

public final class Preview {
	private Preview() {}

	public static boolean active;
	public static int sugg_rows;

	public static String unred(String text, String colored) {
		if (text == null || colored == null) return null;
		String red = TextFormatting.RED.toString();
		if (!colored.contains(red)) return null;
		Resolver.Result r = Fix.peek(text.trim());
		return r == null || !r.changed ? null : colored.replace(red, TextFormatting.YELLOW.toString());
	}

	public static void draw(Screen scr, String text) {
		active = false;
		Resolver.Result r = Fix.peek(text == null ? null : text.trim());
		if (r == null || !r.changed) return;
		active = true;
		Minecraft mc = scr.mc;

		int x = 4, y = scr.height - 28;
		try {
			HudComponent in = HudComponents.CHAT_INPUT;
			x = in.getLayout().getComponentX(in, scr.width) + 2;
			y = in.getLayout().getComponentY(in, scr.height) - 14;
		} catch (Throwable ignored) { }
		String s = TextFormatting.YELLOW + "▶ /" + r.cmd;
		int w = mc.font.stringWidth(s);
		scr.drawRect(x - 2, y - 1, x + w + 2, y + 11, 0xE0000000);
		mc.font.render(s, x, y + 1).setShadow().call();
		String hint = TextFormatting.LIGHT_GRAY + "tab";
		mc.font.render(hint, x + w + 6, y + 1).setShadow().call();
	}
}
