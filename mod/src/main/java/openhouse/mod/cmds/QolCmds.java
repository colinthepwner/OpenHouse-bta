package openhouse.mod.cmds;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.ParseResults;
import com.mojang.brigadier.arguments.ArgumentTypeInteger;
import com.mojang.brigadier.arguments.ArgumentTypeString;
import com.mojang.brigadier.builder.ArgumentBuilderLiteral;
import com.mojang.brigadier.builder.ArgumentBuilderRequired;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.context.CommandContextBuilder;
import com.mojang.brigadier.context.ParsedArgument;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.tree.LiteralCommandNode;
import net.minecraft.core.entity.Entity;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.net.command.CommandSource;
import net.minecraft.core.net.command.TextFormatting;
import net.minecraft.core.net.command.arguments.ArgumentTypeEntity;
import net.minecraft.core.net.command.exceptions.CommandExceptions;
import net.minecraft.core.net.command.helpers.EntitySelector;
import net.minecraft.core.player.inventory.container.ContainerInventory;
import net.minecraft.core.world.Dimension;
import net.minecraft.core.world.World;
import net.minecraft.core.world.biome.Biome;
import net.minecraft.core.world.pos.TilePos;
import openhouse.mod.cmds.fuzz.Aliases;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public final class QolCmds implements net.minecraft.core.net.command.CommandManager.CommandRegistry {

	static final String Y = TextFormatting.YELLOW.toString(), G = TextFormatting.LIGHT_GRAY.toString(),
		R = TextFormatting.RED.toString(), W = TextFormatting.WHITE.toString();

	@Override
	public void register(CommandDispatcher<CommandSource> d) {
		coords(d); dist(d); marks(d); tp_mark(d); tpa(d); reply(d); afk(d); seen(d); clock(d); hat(d); trash(d);
	}

	static Player me(CommandContext<CommandSource> c) throws CommandSyntaxException {
		Player p = c.getSource().getSender();
		if (p == null) throw CommandExceptions.notInWorld().create();
		return p;
	}

	static Player one(CommandContext<CommandSource> c, String arg) throws CommandSyntaxException {
		List<? extends Entity> l = c.getArgument(arg, EntitySelector.class).get(c.getSource());
		for (Entity e : l) if (e instanceof Player) return (Player) e;
		return null;
	}

	static void names(CommandDispatcher<CommandSource> d, LiteralCommandNode<CommandSource> n, String... al) {
		for (String a : al) Aliases.alias(d, a, n);
	}

	static String nice(String key) {
		String t = key.substring(key.lastIndexOf('.') + 1).replace('_', ' ');
		StringBuilder sb = new StringBuilder();
		for (String w : t.split(" ")) if (!w.isEmpty()) sb.append(sb.length() > 0 ? " " : "").append(Character.toUpperCase(w.charAt(0))).append(w.substring(1));
		return sb.toString();
	}

	static String dim_name(int id) {
		try {
			Dimension dm = Dimension.getDimensionList().get(id);
			return nice(dm.languageKey);
		} catch (Throwable t) { return "dim " + id; }
	}

	static String facing(float yaw) {
		String[] d = {"South", "South-West", "West", "North-West", "North", "North-East", "East", "South-East"};
		int i = Math.floorMod(Math.round(yaw / 45f), 8);
		return d[i];
	}

	static String toward(double ax, double az, double bx, double bz) {
		double yaw = Math.toDegrees(Math.atan2(-(bx - ax), bz - az));
		return facing((float) yaw);
	}

	private void coords(CommandDispatcher<CommandSource> d) {
		LiteralCommandNode<CommandSource> n = d.register(ArgumentBuilderLiteral.<CommandSource>literal("coords")
			.executes(c -> { c.getSource().sendMessage(where(me(c))); return 1; })
			.then(ArgumentBuilderLiteral.<CommandSource>literal("share").executes(c -> {
				Player p = me(c);
				c.getSource().sendMessageToAllPlayers(Y + p.getDisplayName() + Y + " is at " + W + Spot.of(p).pretty() + G + " (" + dim_name(p.dimension) + ")");
				return 1;
			})));
		names(d, n, "pos", "where", "whereami", "loc", "location", "xyz");
	}

	static String where(Player p) {
		String biome = "";
		try {
			Biome b = p.world.getBlockBiome(new TilePos(p.x, p.y - p.heightOffset, p.z));
			if (b != null) {
				biome = G + ", " + W + nice(b.translationKey);
			}
		} catch (Throwable ignored) {}
		return Y + "You're at " + W + Spot.of(p).pretty() + G + " in " + W + dim_name(p.dimension) + biome + G + ", facing " + W + facing(p.yRot);
	}

	private void dist(CommandDispatcher<CommandSource> d) {
		LiteralCommandNode<CommandSource> n = d.register(ArgumentBuilderLiteral.<CommandSource>literal("dist")
			.then(ArgumentBuilderRequired.<CommandSource, Integer>argument("x", ArgumentTypeInteger.integer())
				.then(ArgumentBuilderRequired.<CommandSource, Integer>argument("z", ArgumentTypeInteger.integer())
					.executes(c -> dist_to(c, c.getArgument("x", Integer.class), null, c.getArgument("z", Integer.class)))
					.then(ArgumentBuilderRequired.<CommandSource, Integer>argument("z2", ArgumentTypeInteger.integer())

						.executes(c -> dist_to(c, c.getArgument("x", Integer.class), c.getArgument("z", Integer.class), c.getArgument("z2", Integer.class)))))));
		names(d, n, "distance", "howfar", "far");
	}

	private static int dist_to(CommandContext<CommandSource> c, int x, Integer y, int z) throws CommandSyntaxException {
		Player p = me(c);
		double px = p.x, py = p.y - p.heightOffset, pz = p.z;
		double dx = x + 0.5 - px, dz = z + 0.5 - pz, dy = y == null ? 0 : y - py;
		double flat = Math.sqrt(dx * dx + dz * dz), full = Math.sqrt(flat * flat + dy * dy);
		c.getSource().sendMessage(Y + (int) Math.round(y == null ? flat : full) + " blocks " + W + toward(px, pz, x + 0.5, z + 0.5)
			+ (y == null ? "" : G + (dy > 2 ? " (up " + (int) dy + ")" : dy < -2 ? " (down " + (int) -dy + ")" : "")));
		return 1;
	}

	private static final String MARKS = "#marks";
	private static final SuggestionProvider<CommandSource> MARK_NAMES = (c, b) -> {
		Player p = c.getSource().getSender();
		if (p != null && !p.world.isClientSide) {
			String rem = b.getRemainingLowerCase();
			for (String h : Homes.of(p, MARKS).keySet()) if (h.toLowerCase().startsWith(rem)) b.suggest(h);
		}
		return b.buildFuture();
	};

	private void marks(CommandDispatcher<CommandSource> d) {

		ArgumentBuilderRequired<CommandSource, String> name_arg = ArgumentBuilderRequired.<CommandSource, String>argument("name", ArgumentTypeString.word()).suggests(MARK_NAMES)
			.executes(c -> mark(c, null, null));
		for (String v : new String[] { "public", "private" }) {
			Boolean pub = v.equals("public");
			ArgumentBuilderLiteral<CommandSource> vl = ArgumentBuilderLiteral.<CommandSource>literal(v).executes(c -> mark(c, pub, null));
			for (String ic : Spot.ICONS) vl.then(ArgumentBuilderLiteral.<CommandSource>literal(ic).executes(c -> mark(c, pub, ic)));
			name_arg.then(vl);
		}
		for (String ic : Spot.ICONS) {
			ArgumentBuilderLiteral<CommandSource> il = ArgumentBuilderLiteral.<CommandSource>literal(ic).executes(c -> mark(c, null, ic));
			for (String v : new String[] { "public", "private" }) { Boolean pub = v.equals("public"); il.then(ArgumentBuilderLiteral.<CommandSource>literal(v).executes(c -> mark(c, pub, ic))); }
			name_arg.then(il);
		}

		ArgumentBuilderLiteral<CommandSource> mk = ArgumentBuilderLiteral.<CommandSource>literal("mark").executes(QolCmds::mark_help);
		for (String w : new String[] { "remove", "delete", "del", "rm", "unmark", "clear" })
			mk.then(ArgumentBuilderLiteral.<CommandSource>literal(w).then(ArgumentBuilderRequired.<CommandSource, String>argument("name", ArgumentTypeString.word()).suggests(MARK_NAMES).executes(QolCmds::unmark)));
		for (String w : new String[] { "list", "all" }) mk.then(ArgumentBuilderLiteral.<CommandSource>literal(w).executes(QolCmds::list_marks));
		mk.then(ArgumentBuilderLiteral.<CommandSource>literal("help").executes(QolCmds::mark_help));
		LiteralCommandNode<CommandSource> mark = d.register(mk.then(name_arg));
		names(d, mark, "waypoint", "setmark", "addmark", "wp", "setwaypoint");

		ArgumentBuilderRequired<CommandSource, String> icon_arg = ArgumentBuilderRequired.<CommandSource, String>argument("name", ArgumentTypeString.word()).suggests(MARK_NAMES);
		for (String ic : Spot.ICONS) icon_arg.then(ArgumentBuilderLiteral.<CommandSource>literal(ic).executes(c -> icon(c, ic)));
		LiteralCommandNode<CommandSource> mi = d.register(ArgumentBuilderLiteral.<CommandSource>literal("markicon").then(icon_arg));
		names(d, mi, "seticon", "wpicon", "waypointicon");

		LiteralCommandNode<CommandSource> share = d.register(ArgumentBuilderLiteral.<CommandSource>literal("sharemark")
			.then(ArgumentBuilderRequired.<CommandSource, String>argument("name", ArgumentTypeString.word()).suggests(MARK_NAMES).executes(c -> vis(c, true))));
		names(d, share, "publicmark", "pubmark");
		LiteralCommandNode<CommandSource> hide = d.register(ArgumentBuilderLiteral.<CommandSource>literal("hidemark")
			.then(ArgumentBuilderRequired.<CommandSource, String>argument("name", ArgumentTypeString.word()).suggests(MARK_NAMES).executes(c -> vis(c, false))));
		names(d, hide, "privatemark", "privmark");

		LiteralCommandNode<CommandSource> way = d.register(ArgumentBuilderLiteral.<CommandSource>literal("way")
			.then(ArgumentBuilderRequired.<CommandSource, String>argument("name", ArgumentTypeString.word()).suggests(MARK_NAMES).executes(c -> {
				Player p = me(c);

				Map<String, Spot> m = new java.util.TreeMap<>();
				for (Object[] o : Homes.public_marks(p)) m.putIfAbsent((String) o[1], (Spot) o[2]);
				m.putAll(Homes.of(p, MARKS));
				String nm = closest(m.keySet(), c.getArgument("name", String.class));
				if (nm == null) { c.getSource().sendMessage(R + "No waypoint like that." + (m.isEmpty() ? "" : G + " You have: " + String.join(", ", m.keySet()))); return 0; }
				Spot s = m.get(nm);
				if (s.dim != p.dimension) { c.getSource().sendMessage(Y + nm + G + " is in " + W + dim_name(s.dim)); return 1; }
				c.getSource().sendMessage(Y + nm + ": " + W + (int) Math.round(Math.sqrt(Math.pow(s.x - p.x, 2) + Math.pow(s.z - p.z, 2))) + " blocks "
					+ toward(p.x, p.z, s.x, s.z) + G + " [" + s.pretty() + "]");
				return 1;
			})));
		names(d, way, "goto", "findmark", "whereis", "navigate", "nav");

		LiteralCommandNode<CommandSource> list = d.register(ArgumentBuilderLiteral.<CommandSource>literal("marks").executes(QolCmds::list_marks));
		names(d, list, "waypoints", "listmarks", "wps");

		LiteralCommandNode<CommandSource> del = d.register(ArgumentBuilderLiteral.<CommandSource>literal("unmark")
			.then(ArgumentBuilderRequired.<CommandSource, String>argument("name", ArgumentTypeString.word()).suggests(MARK_NAMES).executes(QolCmds::unmark)));
		names(d, del, "delmark", "removemark", "delwaypoint", "rmmark", "removewaypoint", "deletewaypoint", "deletemark", "delwp", "rmwp", "unwaypoint");
	}

	private static int list_marks(CommandContext<CommandSource> c) throws CommandSyntaxException {
			Player p = me(c);
			Map<String, Spot> m = Homes.of(p, MARKS);
			if (m.isEmpty()) { c.getSource().sendMessage(G + "No waypoints. " + Y + "/mark <name>"); return 0; }
			StringBuilder sb = new StringBuilder(Y + "Waypoints: ");
			boolean first = true;
			for (Map.Entry<String, Spot> e : m.entrySet()) {
				if (!first) sb.append(G).append(", ");
				sb.append(W).append(e.getKey()).append(G).append(" (").append(Spot.ICONS[Spot.icon_id(e.getValue().icon)]).append(") [").append(e.getValue().pretty()).append("]").append(e.getValue().pub ? Y + " public" : "");
				first = false;
			}
			c.getSource().sendMessage(sb.toString());
			return m.size();
	}

	private static int unmark(CommandContext<CommandSource> c) throws CommandSyntaxException {
		Player p = me(c);
		Map<String, Spot> m = Homes.of(p, MARKS);
		String typed = c.getArgument("name", String.class);
		openhouse.mod.cmds.fuzz.Who.Pick k = openhouse.mod.cmds.fuzz.Who.pick(m.keySet(), typed);
		if (k.unclear()) { c.getSource().sendMessage(Y + "Which one? " + G + "Could be " + W + k.which()); return 0; }
		if (k.name == null) { c.getSource().sendMessage(R + "No waypoint called " + W + typed + (m.isEmpty() ? "" : G + ". You have: " + W + String.join(", ", m.keySet()))); return 0; }
		Homes.del(p, k.name, MARKS);
		c.getSource().sendMessage(Y + "Removed waypoint " + W + k.name);
		return 1;
	}

	private static int mark_help(CommandContext<CommandSource> c) {
		c.getSource().sendMessage(Y + "Waypoints:");
		c.getSource().sendMessage(W + "/wp <name>" + G + " marks where you stand " + W + "/wp list" + G + " shows yours " + W + "/wp remove <name>" + G + " deletes one");
		c.getSource().sendMessage(W + "/way <name>" + G + " points you to one " + W + "/markicon <name> <icon> /sharemark <name> /hidemark <name>");
		return 1;
	}

	private static int mark(CommandContext<CommandSource> c, Boolean vis, String icon) throws CommandSyntaxException {
		Player p = me(c);
		String nm = c.getArgument("name", String.class);
		Spot was = Homes.of(p, MARKS).get(nm), s = Spot.of(p);
		s.pub = vis != null ? vis : was != null && was.pub;
		s.icon = icon != null ? icon : was != null ? was.icon : auto_icon(p, s);
		if (!Homes.set(p, nm, s, MARKS)) { c.getSource().sendMessage(R + "Too many waypoints (max " + Homes.MAX + ")."); return 0; }
		String ic = Spot.ICONS[Spot.icon_id(s.icon)];
		c.getSource().sendMessage(Y + "Marked " + W + nm + G + " (" + ic + ")" + Y + " at " + W + s.pretty() + G + (was == null ? " /wp remove " + nm + " takes it off." : "") + (p.world.isClientSide ? " (only you see it)" : s.pub ? " (public: everyone sees it. /hidemark " + nm + " makes it yours only)" : " (only you see it. /sharemark " + nm + " shows everyone)"));
		return 1;
	}

	private static int icon(CommandContext<CommandSource> c, String icon) throws CommandSyntaxException {
		Player p = me(c);
		Map<String, Spot> m = Homes.of(p, MARKS);
		String nm = closest(m.keySet(), c.getArgument("name", String.class));
		if (nm == null) { c.getSource().sendMessage(R + "No waypoint like that." + (m.isEmpty() ? "" : G + " You have: " + String.join(", ", m.keySet()))); return 0; }
		Homes.set_icon(p, nm, icon, MARKS);
		c.getSource().sendMessage(Y + nm + G + " shows a " + W + icon + G + " now.");
		return 1;
	}

	static final double BED_NEAR = 8, SPAWN_NEAR = 16;
	static final int DEEP = 50;
	static String auto_icon(Player p, Spot s) {
		if (s.dim != 0) return null;
		try {
			net.minecraft.core.world.pos.TilePos b = p.getPlayerSpawnPoint();
			if (b != null && sq(s.x - b.x - 0.5) + sq(s.y - b.y) + sq(s.z - b.z - 0.5) <= BED_NEAR * BED_NEAR) return "house";
		} catch (Throwable ignored) { }
		try {
			net.minecraft.core.world.pos.TilePos w = p.world.getSpawnPoint();
			if (w != null && sq(s.x - w.x - 0.5) + sq(s.z - w.z - 0.5) <= SPAWN_NEAR * SPAWN_NEAR) return "star";
		} catch (Throwable ignored) { }
		return s.y < DEEP ? "pick" : null;
	}

	static double sq(double v) { return v * v; }

	private void tp_mark(CommandDispatcher<CommandSource> d) {
		LiteralCommandNode<CommandSource> n = d.register(ArgumentBuilderLiteral.<CommandSource>literal("tpmark").requires(CommandSource::hasAdmin)
			.then(ArgumentBuilderRequired.<CommandSource, String>argument("name", ArgumentTypeString.word()).suggests(MARK_NAMES)
				.executes(c -> go_mark(c, false))
				.then(ArgumentBuilderRequired.<CommandSource, EntitySelector>argument("player", ArgumentTypeEntity.username()).executes(c -> go_mark(c, true)))));
		names(d, n, "tpwaypoint", "tpwp");
	}

	static Map<String, Spot> reach(Player p) {
		Map<String, Spot> m = new java.util.TreeMap<>();
		for (Object[] o : Homes.public_marks(p)) m.putIfAbsent((String) o[1], (Spot) o[2]);
		m.putAll(Homes.peek(p, MARKS));
		return m;
	}

	private static int go_mark(CommandContext<CommandSource> c, boolean other) throws CommandSyntaxException {
		Player me = c.getSource().getSender(), t = other ? one(c, "player") : me(c);
		if (t == null) { c.getSource().sendMessage(R + "Not online."); return 0; }

		Map<String, Spot> m = reach(me != null ? me : t);
		String nm = closest(m.keySet(), c.getArgument("name", String.class));
		if (nm == null) { c.getSource().sendMessage(R + "No waypoint like that." + (m.isEmpty() ? "" : G + " You have: " + String.join(", ", m.keySet()))); return 0; }
		BackTracker.leaving(t);
		m.get(nm).send(c.getSource(), t);
		c.getSource().sendMessage(Y + (t == me ? "Teleported to waypoint " : "Teleported " + t.username + " to waypoint ") + W + nm);
		if (t != me) c.getSource().sendMessage(t, Y + "Teleported to waypoint " + W + nm);
		return 1;
	}

	public static String tp_to_mark(CommandDispatcher<CommandSource> d, String cmd, CommandSource src) {
		try {
			String[] t = cmd.trim().split(" +");
			if (t.length < 2 || t.length > 3) return null;
			com.mojang.brigadier.tree.CommandNode<CommandSource> root = d.getRoot().getChild(t[0]);
			if (root == null) return null;
			String rn = Aliases.target_of(root.getName());
			if (rn == null) rn = root.getRedirect() != null && root.getRedirect().getName() != null && !root.getRedirect().getName().isEmpty() ? root.getRedirect().getName() : root.getName();
			if (!rn.equals("teleport") && !rn.equals("tp")) return null;
			String w = t[t.length - 1];
			if (w.startsWith("@") || online(src, w) != null) return null;
			Player who = src.getSender();
			if (t.length == 3) {
				String mover = t[1].equals("@s") && who != null ? who.username : online(src, t[1]);
				if (mover == null) return null;
				if (who == null) for (Player p : src.getWorld().players) if (mover.equals(p.username)) who = p;
			}
			if (who == null) return null;

			try {
				for (CommandContextBuilder<CommandSource> cx = d.parse(cmd, src).getContext(); cx != null; cx = cx.getChild()) if (cx.getArguments().containsKey("dimension")) return null;
			} catch (Throwable ignored) { }
			for (String k : reach(who).keySet()) if (k.equalsIgnoreCase(w)) return "tpmark " + k + (t.length == 3 ? " " + t[1] : "");
		} catch (Throwable e) { Sovryn.LOG.error("tp to a waypoint", e); }
		return null;
	}

	static String online(CommandSource src, String w) {
		try { for (String n : src.getPlayerUsernames()) if (n != null && n.equalsIgnoreCase(w)) return n; } catch (Throwable ignored) { }

		try { for (String n : src.getPlayerNicknames()) if (n != null && n.equalsIgnoreCase(w)) return w; } catch (Throwable ignored) { }
		return null;
	}

	static final String DEATH = "death";
	static void died(Player p) {
		try {
			Spot s = Spot.of(p);
			Spot was = Homes.peek(p, MARKS).get(DEATH);
			if (was != null && was.icon != null && !was.icon.equals("skull")) return;
			s.icon = "skull";
			Homes.set(p, DEATH, s, MARKS);
		} catch (Throwable t) { Sovryn.LOG.error("death waypoint", t); }
	}

	static final double DEATH_NEAR = 4;
	private static final Map<String, Long> death_look = new ConcurrentHashMap<>();
	static void at_death(Player p, Spot now) {
		try {
			long t = System.currentTimeMillis();
			Long nx = death_look.get(p.username);
			if (nx != null && t < nx) return;
			death_look.put(p.username, t + 400);
			Spot s = Homes.peek(p, MARKS).get(DEATH);
			if (s == null || !"skull".equals(s.icon) || s.dist2(now) > DEATH_NEAR * DEATH_NEAR) return;
			Homes.del(p, DEATH, MARKS);
		} catch (Throwable t) { Sovryn.LOG.error("death waypoint", t); }
	}

	private static int vis(CommandContext<CommandSource> c, boolean pub) throws CommandSyntaxException {
		Player p = me(c);
		Map<String, Spot> m = Homes.of(p, MARKS);
		String nm = closest(m.keySet(), c.getArgument("name", String.class));
		if (nm == null) { c.getSource().sendMessage(R + "No waypoint like that." + (m.isEmpty() ? "" : G + " You have: " + String.join(", ", m.keySet()))); return 0; }
		Homes.set_pub(p, nm, pub, MARKS);
		c.getSource().sendMessage(Y + nm + G + (pub ? " is public now: everyone in this world sees it." : " is private now: only you see it."));
		return 1;
	}

	static String closest(Set<String> names, String q) {
		for (String s : names) if (s.equalsIgnoreCase(q)) return s;
		String best = null; double bc = -1;
		for (String s : names) {
			double c = openhouse.mod.cmds.fuzz.Fz.cost(s, q);
			if (c >= 0 && (bc < 0 || c < bc)) { bc = c; best = s; }
		}
		return best;
	}

	private static final long TPA_LIFE = 120_000;
	private static final class Req { final String from; final boolean here; final long at; Req(String f, boolean h) { from = f; here = h; at = System.currentTimeMillis(); } }
	private static final Map<String, Req> reqs = new ConcurrentHashMap<>();

	private void tpa(CommandDispatcher<CommandSource> d) {
		LiteralCommandNode<CommandSource> tpa = d.register(ArgumentBuilderLiteral.<CommandSource>literal("tpa")
			.then(ArgumentBuilderRequired.<CommandSource, EntitySelector>argument("player", ArgumentTypeEntity.username()).executes(c -> ask(c, false))));
		names(d, tpa, "tpask", "tprequest", "tpr", "call");
		LiteralCommandNode<CommandSource> here = d.register(ArgumentBuilderLiteral.<CommandSource>literal("tpahere")
			.then(ArgumentBuilderRequired.<CommandSource, EntitySelector>argument("player", ArgumentTypeEntity.username()).executes(c -> ask(c, true))));
		names(d, here, "tpaskhere", "tphererequest", "summonplayer");
		LiteralCommandNode<CommandSource> yes = d.register(ArgumentBuilderLiteral.<CommandSource>literal("tpaccept").executes(QolCmds::accept));
		names(d, yes, "tpyes", "tpok", "tpy", "accept");
		LiteralCommandNode<CommandSource> no = d.register(ArgumentBuilderLiteral.<CommandSource>literal("tpdeny").executes(c -> {
			Req r = reqs.remove(me(c).username);
			c.getSource().sendMessage(r == null ? R + "No request to deny." : Y + "Denied " + W + r.from);
			Player from = r == null ? null : me(c).world.getPlayerEntityByName(r.from);
			if (from != null) c.getSource().sendMessage(from, R + me(c).username + " said no.");
			return r == null ? 0 : 1;
		}));
		names(d, no, "tpno", "tpn", "tpreject", "deny");
	}

	private static int ask(CommandContext<CommandSource> c, boolean here) throws CommandSyntaxException {
		Player p = me(c), t = one(c, "player");
		if (t == null) { c.getSource().sendMessage(R + "Not online."); return 0; }
		if (t == p) { c.getSource().sendMessage(R + "Thats you."); return 0; }
		reqs.put(t.username, new Req(p.username, here));
		c.getSource().sendMessage(Y + "Asked " + W + t.username + Y + (here ? " to come to you." : " if you can come over."));
		c.getSource().sendMessage(t, Y + p.username + (here ? " wants you to teleport to them." : " wants to teleport to you.") + G + " /tpaccept or /tpdeny");
		return 1;
	}

	private static int accept(CommandContext<CommandSource> c) throws CommandSyntaxException {
		Player me = me(c);
		Req r = reqs.remove(me.username);
		if (r == null || System.currentTimeMillis() - r.at > TPA_LIFE) { c.getSource().sendMessage(R + "No pending request."); return 0; }
		Player other = me.world.getPlayerEntityByName(r.from);
		if (other == null) {

			for (int dim : new int[]{0, -1, 1}) {
				try { World w = c.getSource().getWorld(dim); if (w != null && (other = w.getPlayerEntityByName(r.from)) != null) break; }
				catch (Throwable ignored) {}
			}
		}
		if (other == null) { c.getSource().sendMessage(R + r.from + " left."); return 0; }
		Player mover = r.here ? me : other, dest = r.here ? other : me;
		BackTracker.leaving(mover);
		Spot.of(dest).send(c.getSource(), mover);
		c.getSource().sendMessage(mover, Y + "Teleported to " + W + dest.username);
		c.getSource().sendMessage(dest, Y + mover.username + " teleported to you.");
		return 1;
	}

	private static final Map<String, String> last_dm = new ConcurrentHashMap<>();

	public static void saw(CommandDispatcher<CommandSource> d, String cmd, CommandSource src) {
		Player me = src.getSender();
		if (me == null) return;
		try {
			ParseResults<CommandSource> pr = d.parse(cmd, src);
			if (pr.getContext().getNodes().isEmpty()) return;
			String root = pr.getContext().getNodes().get(0).getNode().getName();
			String canon = Aliases.target_of(root);
			if (pr.getContext().getNodes().get(0).getNode().getRedirect() != null) canon = pr.getContext().getNodes().get(0).getNode().getRedirect().getName();
			if (!"message".equals(canon == null ? root : canon)) return;
			for (CommandContextBuilder<CommandSource> cx = pr.getContext(); cx != null; cx = cx.getChild()) {
				ParsedArgument<CommandSource, ?> a = cx.getArguments().get("targets");
				if (a == null || !(a.getResult() instanceof EntitySelector)) continue;
				for (Entity e : ((EntitySelector) a.getResult()).get(src)) {
					if (e instanceof Player && e != me) {
						last_dm.put(((Player) e).username, me.username);
						last_dm.put(me.username, ((Player) e).username);
					}
				}
			}
		} catch (Throwable ignored) {}
	}

	private void reply(CommandDispatcher<CommandSource> d) {
		LiteralCommandNode<CommandSource> n = d.register(ArgumentBuilderLiteral.<CommandSource>literal("r")
			.then(ArgumentBuilderRequired.<CommandSource, String>argument("message", ArgumentTypeString.greedyString()).executes(c -> {
				Player p = me(c);
				String to = last_dm.get(p.username);
				if (to == null) { c.getSource().sendMessage(R + "Nobody to reply to."); return 0; }

				return c.getSource().getWorld().getCommandManager().execute("message " + to + " " + c.getArgument("message", String.class), c.getSource());
			})));
		names(d, n, "reply", "re", "respond");
	}

	static final long AFK_GRACE = 8000;
	static final float AFK_TURN = 15;
	private static final Map<String, Spot> afk = new ConcurrentHashMap<>();
	private static final Map<String, Long> afk_at = new ConcurrentHashMap<>();
	private static final java.util.Set<String> afk_woke = ConcurrentHashMap.newKeySet();
	public static final java.util.concurrent.atomic.AtomicInteger afk_stamp = new java.util.concurrent.atomic.AtomicInteger();

	private void afk(CommandDispatcher<CommandSource> d) {
		Command<CommandSource> run = c -> {
			Player p = me(c);
			if (afk_clear(p.username)) { c.getSource().sendMessageToAllPlayers(G + p.username + " is back."); return 1; }
			afk.put(p.username, Spot.of(p));
			afk_at.put(p.username, System.currentTimeMillis());
			afk_woke.remove(p.username);
			afk_stamp.incrementAndGet();
			c.getSource().sendMessageToAllPlayers(G + p.username + " is now AFK.");
			return 1;
		};
		Shared.mine("afk", run);
		LiteralCommandNode<CommandSource> n = d.register(ArgumentBuilderLiteral.<CommandSource>literal("afk").executes(run));
		names(d, n, "away", "brb");
	}

	public static void afk_tick(Player p, CommandSource any) {
		Spot was = afk.get(p.username);
		if (was == null) return;
		Spot now = Spot.of(p);
		Long at = afk_at.get(p.username);

		if (at != null && System.currentTimeMillis() - at < AFK_GRACE) { afk.put(p.username, now); afk_woke.remove(p.username); return; }
		if (afk_woke.remove(p.username) || was.dist2(now) > 1.5 || turned(was, now)) {
			afk_clear(p.username);

			back_msg(p, G + p.username + " is back.");
		}
	}

	private static void back_msg(Player p, String msg) {
		try {
			Object srv = p.getClass().getField("mcServer").get(p);
			Object pl = srv.getClass().getField("playerList").get(srv);

			pl.getClass().getMethod("sendPacketToAllPlayers", net.minecraft.core.net.packet.Packet.class).invoke(pl, new net.minecraft.core.net.packet.PacketMessage(msg));
		} catch (ReflectiveOperationException e) {
			p.world.players.forEach(o -> o.sendMessage(msg));
		}
	}

	static boolean turned(Spot a, Spot b) {
		float dy = Math.abs(a.yaw - b.yaw) % 360;
		if (dy > 180) dy = 360 - dy;
		return dy > AFK_TURN || Math.abs(a.pitch - b.pitch) > AFK_TURN;
	}

	public static boolean is_afk(String user) { return afk.containsKey(user); }

	public static long afk_since(String user) { Long t = user == null ? null : afk_at.get(user); return t == null || !afk.containsKey(user) ? 0 : t; }

	public static void afk_awake(String user) { if (user != null && afk.containsKey(user)) afk_woke.add(user); }
	public static boolean afk_clear(String user) {
		afk_at.remove(user); afk_woke.remove(user);
		if (afk.remove(user) == null) return false;
		afk_stamp.incrementAndGet();
		return true;
	}

	public static final Store seen = new Store("seen.json");

	private void seen(CommandDispatcher<CommandSource> d) {
		LiteralCommandNode<CommandSource> n = d.register(ArgumentBuilderLiteral.<CommandSource>literal("seen")
			.then(ArgumentBuilderRequired.<CommandSource, String>argument("player", ArgumentTypeString.word()).executes(c -> {
				String q = c.getArgument("player", String.class);
				World w = c.getSource().getWorld();

				java.util.Collection<String> on = new java.util.ArrayList<>();
				try { on = c.getSource().getPlayerUsernames(); } catch (Throwable ignored) { for (Player p : w.players) on.add(p.username); }
				openhouse.mod.cmds.fuzz.Who.Pick op = openhouse.mod.cmds.fuzz.Who.pick(on, q);
				if (op.unclear()) { c.getSource().sendMessage(R + "Which one? " + G + "Could be " + W + op.which()); return 0; }
				if (op.name != null) {
					c.getSource().sendMessage(Y + op.name + " is online" + (is_afk(op.name) ? G + " (AFK)" : "") + ".");
					return 1;
				}
				openhouse.mod.cmds.fuzz.Who.Pick sp = openhouse.mod.cmds.fuzz.Who.pick(seen.all().keySet(), q);
				if (sp.unclear()) { c.getSource().sendMessage(R + "Which one? " + G + "Could be " + W + sp.which()); return 0; }
				String nm = sp.name;
				if (nm == null) { c.getSource().sendMessage(R + "Never seen " + W + q); return 0; }
				c.getSource().sendMessage(Y + nm + " was last on " + W + ago(System.currentTimeMillis() - seen.all().get(nm)) + " ago.");
				return 1;
			})));
		names(d, n, "lastseen", "lastonline", "whenwas");
	}

	static String ago(long ms) {
		long s = ms / 1000, m = s / 60, h = m / 60, dd = h / 24;
		if (dd > 0) return dd + "d " + (h % 24) + "h";
		if (h > 0) return h + "h " + (m % 60) + "m";
		if (m > 0) return m + "m";
		return s + "s";
	}

	public static boolean day_now(World w) {
		int cyc = 0;
		try { cyc = w.getWorldType().getDayNightCycleTicks(); } catch (Throwable ignored) {}
		if (cyc <= 0) cyc = 24000;
		long t = w.getWorldTime() % cyc * 24000 / cyc;
		return t < 12500 || t >= 23500;
	}

	private void clock(CommandDispatcher<CommandSource> d) {
		LiteralCommandNode<CommandSource> n = d.register(ArgumentBuilderLiteral.<CommandSource>literal("clock").executes(c -> {
			World w = c.getSource().getWorld();
			long t = w.getWorldTime();
			int cyc = 0;
			try { cyc = w.getWorldType().getDayNightCycleTicks(); } catch (Throwable ignored) {}
			if (cyc <= 0) cyc = 24000;
			long day = t / cyc + 1;
			double h = ((t % cyc) / (double) cyc * 24 + 6) % 24;
			int hh = (int) h, mm = (int) ((h - hh) * 60);
			String season = "";
			try {
				String sn = w.getSeasonManager().getCurrentSeason().getTranslatedName();
				if (sn != null) season = G + ", " + W + sn + G + " day " + W + (w.getSeasonManager().getDayInSeason() + 1);
			} catch (Throwable ignored) {}
			c.getSource().sendMessage(Y + "Day " + W + day + G + ", " + W + String.format("%02d:%02d", hh, mm) + G + (day_now(w) ? " (day)" : " (night)") + season);
			return 1;
		}));
		names(d, n, "whattime", "date", "calendar", "season");
	}

	private void hat(CommandDispatcher<CommandSource> d) {
		LiteralCommandNode<CommandSource> n = d.register(ArgumentBuilderLiteral.<CommandSource>literal("hat").executes(c -> {
			Player p = me(c);
			ContainerInventory inv = p.inventory;
			int slot = inv.getCurrentSlot();
			int top = openhouse.gate.Gate.v7() ? 3 : 0;
			ItemStack held = inv.getItem(slot), head = inv.armorInventory[top];
			if (held == null) { c.getSource().sendMessage(R + "Hold something first."); return 0; }
			ItemStack one = held.copy();
			one.stackSize = 1;
			held.stackSize--;
			inv.setItem(slot, held.stackSize <= 0 ? null : held);
			inv.armorInventory[top] = one;
			if (head != null) inv.insertItem(head, true);
			inv.setChanged();
			c.getSource().sendMessage(Y + "Nice hat.");
			return 1;
		}));
		names(d, n, "head", "wear");
	}

	private void trash(CommandDispatcher<CommandSource> d) {
		LiteralCommandNode<CommandSource> n = d.register(ArgumentBuilderLiteral.<CommandSource>literal("trash").executes(c -> {
			Player p = me(c);
			if (!p.isAlive()) { c.getSource().sendMessage(R + "Respawn first."); return 0; }
			p.displayContainerScreen(new SimpleBox(27, "Trash (gone when closed)"));
			return 1;
		}));
		names(d, n, "bin", "disposal", "garbage", "dispose", "trashcan");
	}
}
