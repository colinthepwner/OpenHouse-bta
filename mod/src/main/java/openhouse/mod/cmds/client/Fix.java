package openhouse.mod.cmds.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.net.command.ClientCommandSource;
import net.minecraft.core.net.command.TextFormatting;
import openhouse.mod.cmds.fuzz.Resolver;

public final class Fix {
	private Fix() {}

	private static String last_in;
	private static Resolver.Result last_out;
	private static Object last_world;
	public static boolean sending;

	static {
		Resolver.extra_names = () -> {
			Minecraft mc = Minecraft.getMinecraft();
			if (mc == null || !mc.isMultiplayerWorld() || mc.getSendQueue() == null || mc.getSendQueue().playerList == null) return java.util.Collections.emptyList();
			return new java.util.ArrayList<>(mc.getSendQueue().playerList.keySet());
		};
	}

	public static Resolver.Result get(String text) {
		Minecraft mc = Minecraft.getMinecraft();
		if (mc == null || mc.currentWorld == null || mc.thePlayer == null || text == null || !text.startsWith("/")) return null;
		if (text.equals(last_in) && last_world == mc.currentWorld) return last_out;
		Resolver.Result r;
		try {
			r = Resolver.resolve(mc.currentWorld.getCommandManager().getDispatcher(), new ClientCommandSource(mc), text, mc.isMultiplayerWorld() ? openhouse.mod.cmds.fuzz.ServerRoots.level() : -1);
		} catch (Throwable t) {
			r = null;
		}
		last_in = text; last_out = r; last_world = mc.currentWorld;
		return r;
	}

	public static String outgoing(String msg) {
		if (sending || msg == null || !msg.startsWith("/")) return msg;
		Resolver.Result r = get(msg.trim());
		if (r == null || !r.changed) return msg;
		Minecraft mc = Minecraft.getMinecraft();
		if (mc.hudIngame != null) mc.hudIngame.addChatMessage(TextFormatting.LIGHT_GRAY + "» /" + r.cmd);
		return "/" + r.cmd;
	}
}
