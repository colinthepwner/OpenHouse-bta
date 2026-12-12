package openhouse.mod.cmds.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.net.command.ClientCommandSource;
import net.minecraft.core.net.command.TextFormatting;
import openhouse.mod.cmds.fuzz.Resolver;

public final class Fix {
	private Fix() {}

	private static volatile String last_in;
	private static volatile Resolver.Result last_out;
	private static volatile Object last_world;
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
		synchronized (Fix.class) { if (text.equals(last_in) && last_world == mc.currentWorld) return last_out; }
		Object w = mc.currentWorld;
		Resolver.Result r = work(mc, text, src(mc));
		synchronized (Fix.class) { last_in = text; last_out = r; last_world = w; }
		return r;
	}

	private static final java.util.concurrent.atomic.AtomicReference<String> want = new java.util.concurrent.atomic.AtomicReference<>();
	private static volatile Thread worker;

	public static Resolver.Result peek(String text) {
		Minecraft mc = Minecraft.getMinecraft();
		if (mc == null || mc.currentWorld == null || mc.thePlayer == null || text == null || !text.startsWith("/")) return null;
		synchronized (Fix.class) {
			if (text.equals(last_in) && last_world == mc.currentWorld) return last_out;
			if (!text.equals(want.get())) {

				want_src = src(mc);
				want.set(text);
				if (worker == null || !worker.isAlive()) start(mc);
				Fix.class.notifyAll();
			}
		}
		return null;
	}

	private static volatile net.minecraft.core.net.command.CommandSource want_src;

	private static void start(Minecraft mc) {
		worker = new Thread(() -> {
			String done = null;
			long idle = System.currentTimeMillis();
			while (true) {
				String text; net.minecraft.core.net.command.CommandSource src;
				synchronized (Fix.class) {
					while ((text = want.get()) == null || text.equals(done)) {
						if (System.currentTimeMillis() - idle > 30_000) { worker = null; return; }
						try { Fix.class.wait(1000); } catch (InterruptedException e) { worker = null; return; }
					}
					src = want_src;
				}
				Object w = mc.currentWorld;
				Resolver.Result r = w == null ? null : work(mc, text, src);
				synchronized (Fix.class) { if (w != null && text.equals(want.get())) { last_in = text; last_out = r; last_world = w; } }
				done = text;
				idle = System.currentTimeMillis();
			}
		}, "OpenHouse command preview");
		worker.setDaemon(true);
		worker.start();
	}

	static net.minecraft.core.net.command.CommandSource src(Minecraft mc) {
		net.minecraft.core.net.command.CommandSource real = new ClientCommandSource(mc);
		java.util.List<String> names;
		try { names = new java.util.ArrayList<>(real.getPlayerUsernames()); } catch (Throwable t) { names = java.util.Collections.emptyList(); }
		final java.util.List<String> nm = names;
		return (net.minecraft.core.net.command.CommandSource) java.lang.reflect.Proxy.newProxyInstance(Fix.class.getClassLoader(),
			new Class<?>[]{net.minecraft.core.net.command.CommandSource.class},
			(p, m, a) -> m.getName().equals("getPlayerUsernames") && (a == null || a.length == 0) ? nm : m.invoke(real, a));
	}

	static Resolver.Result work(Minecraft mc, String text, net.minecraft.core.net.command.CommandSource src) {
		try {
			if (src == null) src = new ClientCommandSource(mc);
			return Resolver.resolve(mc.currentWorld.getCommandManager().getDispatcher(), src, text, mc.isMultiplayerWorld() ? openhouse.mod.cmds.fuzz.ServerRoots.level() : -1);
		} catch (Throwable t) {
			return null;
		}
	}

	private static java.util.List<String> hist_was;
	public static void say_in() {
		Minecraft mc = Minecraft.getMinecraft();
		hist_was = mc == null || mc.thePlayer == null ? null : new java.util.ArrayList<>(mc.thePlayer.messageHistory);
	}
	public static void say_out() {
		Minecraft mc = Minecraft.getMinecraft();
		java.util.List<String> was = hist_was;
		hist_was = null;
		if (was == null || mc == null || mc.thePlayer == null) return;
		mc.thePlayer.messageHistory.clear();
		mc.thePlayer.messageHistory.addAll(was);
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
