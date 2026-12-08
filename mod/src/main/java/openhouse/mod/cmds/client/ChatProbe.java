package openhouse.mod.cmds.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.client.Minecraft;
import net.minecraft.core.net.packet.PacketRequestCommandManager;
import openhouse.mod.cmds.fuzz.ServerRoots;

import java.util.HashSet;
import java.util.Set;

public final class ChatProbe {
	private ChatProbe() {}

	private static Object asked_on;

	public static void maybe_ask() {
		Minecraft mc = Minecraft.getMinecraft();
		if (mc == null || !mc.isMultiplayerWorld() || mc.thePlayer == null) { ServerRoots.clear(); asked_on = null; return; }
		Object conn = mc.getSendQueue();
		if (conn == null || conn == asked_on) return;
		asked_on = conn;
		ServerRoots.clear();
		mc.getSendQueue().addToSendQueue(new PacketRequestCommandManager(mc.thePlayer.username, "/", 1));
	}

	public static void got(JsonObject js) {
		try {
			if (js == null || !js.has("e") || !"/".equals(js.getAsJsonObject("e").get("d").getAsString())) return;
			JsonArray m = js.getAsJsonArray("m");
			if (m == null) return;
			Set<String> s = new HashSet<>();
			for (JsonElement e : m) s.add(e.getAsJsonObject().get("f").getAsString().toLowerCase());
			ServerRoots.set(s);
		} catch (Throwable ignored) {}
	}
}
