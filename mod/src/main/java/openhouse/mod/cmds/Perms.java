package openhouse.mod.cmds;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.ParseResults;
import com.mojang.brigadier.context.CommandContextBuilder;
import com.mojang.brigadier.context.ParsedArgument;
import com.mojang.brigadier.context.ParsedCommandNode;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import com.mojang.brigadier.tree.CommandNode;
import net.minecraft.core.entity.Entity;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.net.command.CommandSource;
import net.minecraft.core.net.command.helpers.EntitySelector;
import openhouse.mod.cmds.fuzz.Aliases;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public final class Perms {
	private Perms() {}

	private static final Set<String> temp = ConcurrentHashMap.newKeySet();
	private static String key(Player p) { return p.username == null ? null : p.username.toLowerCase(java.util.Locale.ROOT); }

	public static final ThreadLocal<Boolean> raw = ThreadLocal.withInitial(() -> false);

	private static final Set<String> SELF_OK = new HashSet<>(Arrays.asList(
		"gamemode", "teleport", "give", "clear", "heal", "kill", "spawn", "damage", "achievement",
		"back", "home", "sethome", "delhome", "homes", "top", "help", "seed", "message", "say",
		"repair", "more", "jump", "tpmark"
	));

	private static final Map<String, Set<String>> OTHERS_OK = Map.of("teleport", Set.of("target"));

	public static boolean is_temp(Player p) { String k = p == null ? null : key(p); return k != null && temp.contains(k); }
	public static void add_temp(Player p) { String k = key(p); if (k != null) temp.add(k); }
	public static boolean drop_temp(Player p) { String k = key(p); return k != null && temp.remove(k); }
	public static void logout(Player p) { if (p != null) drop_temp(p); }

	public static boolean is_super(CommandSource src) {
		boolean was = raw.get();
		raw.set(true);
		try { return src.hasAdmin(); }
		finally { raw.set(was); }
	}

	private static final SimpleCommandExceptionType SUPER_ONLY = new SimpleCommandExceptionType(() -> "Super op only. Ops can only control themselves.");
	private static final SimpleCommandExceptionType SELF_ONLY = new SimpleCommandExceptionType(() -> "Ops can only target themselves.");

	public static void check(CommandDispatcher<CommandSource> d, String cmd, CommandSource src) throws CommandSyntaxException {
		Player me = src.getSender();
		if (!is_temp(me) || is_super(src)) return;
		ParseResults<CommandSource> pr = d.parse(cmd, src);
		CommandContextBuilder<CommandSource> ctx = pr.getContext();
		List<ParsedCommandNode<CommandSource>> nodes = ctx.getNodes();
		if (nodes.isEmpty()) {

			int sp = cmd.indexOf(' ');
			CommandNode<CommandSource> r = d.getRoot().getChild(sp < 0 ? cmd : cmd.substring(0, sp));
			if (r != null && r.getRequirement() != null && !SELF_OK.contains(canon(r)) && !plain_ok(r, src)) throw SUPER_ONLY.create();
			return;
		}
		String root = canon(nodes.get(0).getNode());

		if (nodes.get(0).getNode().getRequirement() == null || plain_ok(nodes.get(0).getNode(), src)) return;
		if (!SELF_OK.contains(root)) throw SUPER_ONLY.create();
		Set<String> free = OTHERS_OK.getOrDefault(root, Set.of());
		for (CommandContextBuilder<CommandSource> c = ctx; c != null; c = c.getChild()) {
			for (Map.Entry<String, ParsedArgument<CommandSource, ?>> e : c.getArguments().entrySet()) {
				Object v = e.getValue().getResult();
				if (!(v instanceof EntitySelector) || free.contains(e.getKey())) continue;
				for (Entity ent : ((EntitySelector) v).get(src)) if (ent != me) throw SELF_ONLY.create();
			}
		}
	}

	private static boolean plain_ok(CommandNode<CommandSource> n, CommandSource src) {
		boolean was = raw.get();
		raw.set(true);
		try { return n.canUse(src); }
		catch (Throwable t) { return false; }
		finally { raw.set(was); }
	}

	@SuppressWarnings("unchecked")
	public static void lock(CommandDispatcher<CommandSource> d) {
		java.util.Set<CommandNode<CommandSource>> seen = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
		try {
			java.lang.reflect.Field req_f = CommandNode.class.getDeclaredField("requirement");
			req_f.setAccessible(true);
			for (CommandNode<CommandSource> n : d.getRoot().getChildren()) if (!SELF_OK.contains(canon(n))) lock(n, req_f, seen);
		} catch (ReflectiveOperationException | RuntimeException e) {
			Sovryn.LOG.warn("couldnt lock temp ops out of admin commands, they get the vanilla gates", e);
		}
	}

	@SuppressWarnings("unchecked")
	private static void lock(CommandNode<CommandSource> n, java.lang.reflect.Field req_f, java.util.Set<CommandNode<CommandSource>> seen) throws ReflectiveOperationException {
		if (!seen.add(n)) return;
		java.util.function.Predicate<CommandSource> req = (java.util.function.Predicate<CommandSource>) req_f.get(n);
		if (req != null) req_f.set(n, (java.util.function.Predicate<CommandSource>) s -> {
			if (raw.get() || !is_temp(sender(s)) || is_super(s)) return req.test(s);
			boolean was = raw.get();
			raw.set(true);
			try { return req.test(s); }
			finally { raw.set(was); }
		});
		for (CommandNode<CommandSource> k : n.getChildren()) lock(k, req_f, seen);
	}

	public static boolean self_ok(String root) { return SELF_OK.contains(root); }

	private static Player sender(CommandSource s) { try { return s.getSender(); } catch (Throwable t) { return null; } }

	private static String canon(CommandNode<CommandSource> n) {
		String a = Aliases.target_of(n.getName());
		if (a != null) return a;
		if (n.getRedirect() != null && n.getRedirect().getName() != null && !n.getRedirect().getName().isEmpty()) return n.getRedirect().getName();
		return n.getName();
	}
}
