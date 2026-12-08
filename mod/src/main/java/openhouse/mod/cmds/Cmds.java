package openhouse.mod.cmds;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.ArgumentTypeString;
import com.mojang.brigadier.builder.ArgumentBuilderLiteral;
import com.mojang.brigadier.builder.ArgumentBuilderRequired;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.tree.LiteralCommandNode;
import net.minecraft.core.entity.Entity;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.net.command.CommandManager;
import net.minecraft.core.net.command.CommandSource;
import net.minecraft.core.net.command.TextFormatting;
import net.minecraft.core.net.command.arguments.ArgumentTypeEntity;
import net.minecraft.core.net.command.exceptions.CommandExceptions;
import net.minecraft.core.net.command.helpers.EntitySelector;
import net.minecraft.core.world.World;
import openhouse.mod.cmds.fuzz.Aliases;

import java.util.List;
import java.util.Map;

public final class Cmds implements CommandManager.CommandRegistry {

	private static final String Y = TextFormatting.YELLOW.toString(), G = TextFormatting.LIGHT_GRAY.toString(),
		R = TextFormatting.RED.toString(), W = TextFormatting.WHITE.toString();

	@Override
	public void register(CommandDispatcher<CommandSource> d) {
		back(d);
		homes(d);
		top(d);
		invsee(d);
	}

	private static Player me(CommandContext<CommandSource> c) throws CommandSyntaxException {
		Player p = c.getSource().getSender();
		if (p == null) throw CommandExceptions.notInWorld().create();
		return p;
	}

	static boolean cheat_ok(CommandSource s) {
		if (BackTracker.server_driven) return true;
		try {
			Player p = s.getSender();
			if (p == null || p.world == null || p.world.isClientSide) return true;
			return s.hasAdmin();
		} catch (Throwable t) { return true; }
	}

	private void back(CommandDispatcher<CommandSource> d) {
		LiteralCommandNode<CommandSource> n = d.register(ArgumentBuilderLiteral.<CommandSource>literal("back").requires(Cmds::cheat_ok).executes(c -> {
			Player p = me(c);
			Spot s = BackTracker.get(p);
			if (s == null) {
				c.getSource().sendMessage(R + "Nowhere to go back to yet.");
				return 0;
			}
			BackTracker.leaving(p);
			s.send(c.getSource(), p);
			c.getSource().sendMessage(Y + "Back to " + W + s.pretty());
			return 1;
		}));
		for (String a : new String[]{"return", "goback", "prev", "lastpos"}) Aliases.alias(d, a, n);
	}

	private static final SuggestionProvider<CommandSource> HOME_NAMES = (c, b) -> {
		Player p = c.getSource().getSender();

		if (p != null && !p.world.isClientSide) {
			String rem = b.getRemainingLowerCase();
			for (String h : Homes.of(p).keySet()) if (h.toLowerCase().startsWith(rem)) b.suggest(h);
		}
		return b.buildFuture();
	};

	private void homes(CommandDispatcher<CommandSource> d) {
		LiteralCommandNode<CommandSource> home = d.register(ArgumentBuilderLiteral.<CommandSource>literal("home").requires(Cmds::cheat_ok)
			.executes(c -> go_home(c, "home"))
			.then(ArgumentBuilderRequired.<CommandSource, String>argument("name", ArgumentTypeString.word()).suggests(HOME_NAMES)
				.executes(c -> go_home(c, c.getArgument("name", String.class)))));
		for (String a : new String[]{"gohome", "tphome", "hm"}) Aliases.alias(d, a, home);

		LiteralCommandNode<CommandSource> set = d.register(ArgumentBuilderLiteral.<CommandSource>literal("sethome").requires(Cmds::cheat_ok)
			.executes(c -> set_home(c, "home"))
			.then(ArgumentBuilderRequired.<CommandSource, String>argument("name", ArgumentTypeString.word()).suggests(HOME_NAMES)
				.executes(c -> set_home(c, c.getArgument("name", String.class)))));
		for (String a : new String[]{"createhome", "addhome", "newhome", "homeset"}) Aliases.alias(d, a, set);

		LiteralCommandNode<CommandSource> del = d.register(ArgumentBuilderLiteral.<CommandSource>literal("delhome")
			.executes(c -> del_home(c, "home"))
			.then(ArgumentBuilderRequired.<CommandSource, String>argument("name", ArgumentTypeString.word()).suggests(HOME_NAMES)
				.executes(c -> del_home(c, c.getArgument("name", String.class)))));
		for (String a : new String[]{"deletehome", "removehome", "rmhome", "remhome", "unsethome"}) Aliases.alias(d, a, del);

		LiteralCommandNode<CommandSource> list = d.register(ArgumentBuilderLiteral.<CommandSource>literal("homes").executes(c -> {
			Map<String, Spot> m = Homes.of(me(c));
			if (m.isEmpty()) {
				c.getSource().sendMessage(G + "No homes yet. " + Y + "/sethome [name]");
				return 0;
			}
			StringBuilder sb = new StringBuilder(Y + "Homes (" + m.size() + "/" + Homes.MAX + "): ");
			boolean first = true;
			for (Map.Entry<String, Spot> e : m.entrySet()) {
				if (!first) sb.append(G).append(", ");
				sb.append(W).append(e.getKey()).append(G).append(" [").append(e.getValue().pretty()).append("]");
				first = false;
			}
			c.getSource().sendMessage(sb.toString());
			return m.size();
		}));
		for (String a : new String[]{"listhomes", "homelist", "homeslist"}) Aliases.alias(d, a, list);
	}

	private static int go_home(CommandContext<CommandSource> c, String name) throws CommandSyntaxException {
		Player p = me(c);
		Map<String, Spot> m = Homes.of(p);
		Spot s = m.get(name);

		if (s == null) {
			String best = null; double bc = -1;
			for (String h : m.keySet()) {
				double cost = openhouse.mod.cmds.fuzz.Fz.cost(h, name);
				if (cost >= 0 && (bc < 0 || cost < bc)) { bc = cost; best = h; }
			}
			if (best == null && m.size() == 1 && name.equals("home")) best = m.keySet().iterator().next();
			if (best != null) { name = best; s = m.get(best); }
		}
		if (s == null) {
			c.getSource().sendMessage(R + "No home called " + W + name + R + (m.isEmpty() ? ". Set one with /sethome" : ". You have: " + String.join(", ", m.keySet())));
			return 0;
		}
		BackTracker.leaving(p);
		s.send(c.getSource(), p);
		c.getSource().sendMessage(Y + "Home " + W + name);
		return 1;
	}

	private static int set_home(CommandContext<CommandSource> c, String name) throws CommandSyntaxException {
		Player p = me(c);
		if (!Homes.set(p, name, Spot.of(p))) {
			c.getSource().sendMessage(R + "Too many homes (max " + Homes.MAX + "). /delhome one first.");
			return 0;
		}
		c.getSource().sendMessage(Y + "Home " + W + name + Y + " set at " + W + Spot.of(p).pretty());
		return 1;
	}

	private static int del_home(CommandContext<CommandSource> c, String name) throws CommandSyntaxException {
		if (!Homes.del(me(c), name)) {
			c.getSource().sendMessage(R + "No home called " + W + name);
			return 0;
		}
		c.getSource().sendMessage(Y + "Deleted home " + W + name);
		return 1;
	}

	private void top(CommandDispatcher<CommandSource> d) {
		LiteralCommandNode<CommandSource> n = d.register(ArgumentBuilderLiteral.<CommandSource>literal("top").requires(CommandSource::hasAdmin).executes(c -> {
			Player p = me(c);
			World w = p.world;
			int bx = (int) Math.floor(p.x), bz = (int) Math.floor(p.z);

			int top = -1;
			for (int y = w.getHeightBlocks() - 1; y > 0; y--) {
				if (!w.isAirBlock(bx, y, bz)) { top = y; break; }
			}
			if (top < 0) {
				c.getSource().sendMessage(R + "Nothing to stand on here.");
				return 0;
			}
			BackTracker.leaving(p);
			c.getSource().teleportPlayerToPos(p, bx + 0.5, top + 1, bz + 0.5);
			c.getSource().sendMessage(Y + "Up top at " + W + bx + ", " + (top + 1) + ", " + bz);
			return 1;
		}));
		for (String a : new String[]{"surface", "ascend", "highest"}) Aliases.alias(d, a, n);
	}

	private void invsee(CommandDispatcher<CommandSource> d) {
		LiteralCommandNode<CommandSource> n = d.register(ArgumentBuilderLiteral.<CommandSource>literal("invsee").requires(CommandSource::hasAdmin)
			.then(ArgumentBuilderRequired.<CommandSource, EntitySelector>argument("target", ArgumentTypeEntity.username()).executes(c -> {
				Player me = me(c);
				List<? extends Entity> got = c.getArgument("target", EntitySelector.class).get(c.getSource());
				if (got.isEmpty() || !(got.get(0) instanceof Player)) {
					c.getSource().sendMessage(R + "No player like that online.");
					return 0;
				}
				Player tgt = (Player) got.get(0);
				if (tgt == me) {
					c.getSource().sendMessage(R + "Thats you. Press E.");
					return 0;
				}
				if (!me.isAlive() || !tgt.isAlive()) { c.getSource().sendMessage(R + (me.isAlive() ? tgt.username + " is dead rn." : "Respawn first.")); return 0; }
				me.displayContainerScreen(new InvseeContainer(tgt));
				c.getSource().sendMessage(Y + "Viewing " + W + tgt.getDisplayName() + Y + "'s inventory (live, editable)");
				return 1;
			})));
		for (String a : new String[]{"invedit", "inv", "openinv", "seeinv", "inventory", "invview", "viewinv"}) Aliases.alias(d, a, n);
	}
}
