package openhouse.mod.cmds;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.ArgumentBuilderLiteral;
import com.mojang.brigadier.builder.ArgumentBuilderRequired;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.tree.CommandNode;
import com.mojang.brigadier.tree.LiteralCommandNode;
import net.minecraft.core.entity.Entity;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.net.command.CommandSource;
import net.minecraft.core.net.command.TextFormatting;
import net.minecraft.core.net.command.arguments.ArgumentTypeEntity;
import net.minecraft.core.net.command.helpers.EntitySelector;
import openhouse.mod.cmds.fuzz.Aliases;
import openhouse.mod.cmds.fuzz.Tiers;

import java.lang.reflect.Field;
import java.util.Map;
import java.util.UUID;

public final class OpCmds {
	private OpCmds() {}

	private static final String Y = TextFormatting.YELLOW.toString(), G = TextFormatting.LIGHT_GRAY.toString(),
		R = TextFormatting.RED.toString(), W = TextFormatting.WHITE.toString();

	static final String DIFF = G + "Op = full control over themselves only, until they log off. Super op = control over the world and everyone, permanent.";

	public static void install(CommandDispatcher<CommandSource> d) {
		rip(d, "op"); rip(d, "deop");

		LiteralCommandNode<CommandSource> op = d.register(ArgumentBuilderLiteral.<CommandSource>literal("op").requires(CommandSource::hasAdmin)
			.executes(c -> { c.getSource().sendMessage(Y + "/op <player>" + G + " or " + Y + "/superop <player>"); c.getSource().sendMessage(DIFF); return 1; })
			.then(ArgumentBuilderRequired.<CommandSource, EntitySelector>argument("target", ArgumentTypeEntity.usernames()).executes(c -> op(c, false))));
		LiteralCommandNode<CommandSource> sup = d.register(ArgumentBuilderLiteral.<CommandSource>literal("superop").requires(CommandSource::hasAdmin)
			.executes(c -> { c.getSource().sendMessage(Y + "/superop <player>"); c.getSource().sendMessage(DIFF); return 1; })
			.then(ArgumentBuilderRequired.<CommandSource, EntitySelector>argument("target", ArgumentTypeEntity.usernames()).executes(c -> op(c, true))));
		LiteralCommandNode<CommandSource> deop = d.register(ArgumentBuilderLiteral.<CommandSource>literal("deop").requires(CommandSource::hasAdmin)
			.then(ArgumentBuilderRequired.<CommandSource, EntitySelector>argument("target", ArgumentTypeEntity.usernames()).executes(OpCmds::deop)));
		for (String n : new String[]{"op", "superop", "deop"}) Tiers.set(n, Tiers.VANILLA);
		for (String a : new String[]{"tempop", "selfop", "miniop"}) Aliases.alias(d, a, op);
		for (String a : new String[]{"sop", "supop", "fullop", "permop", "admin"}) Aliases.alias(d, a, sup);
		for (String a : new String[]{"unop", "removeop", "unsuperop", "desuperop"}) Aliases.alias(d, a, deop);
	}

	private static int op(CommandContext<CommandSource> c, boolean full) throws CommandSyntaxException {
		CommandSource src = c.getSource();
		if (!Srv.is_server(src)) { src.sendMessage(R + "Multiplayer only. In singleplayer you already run the place."); return 0; }
		if (!Perms.is_super(src)) { src.sendMessage(R + "Only super ops can op people."); return 0; }
		int n = 0;
		for (Entity e : c.getArgument("target", EntitySelector.class).get(src)) {
			if (!(e instanceof Player)) continue;
			Player p = (Player) e;
			if (full) {
				Perms.drop_temp(p);
				Srv.set_op(src, p, true);
				src.sendMessage(Y + p.username + " is now super op." + G + " Control over the world and everyone, permanent.");
				src.sendMessage(p, Y + "You're super op." + G + " Control over the world and everyone.");
			} else {
				if (Srv.is_op(src, p)) { src.sendMessage(R + p.username + " is already super op. /deop first to downgrade."); continue; }
				Perms.add_temp(p);
				src.sendMessage(Y + p.username + " is now op." + G + " Full control over themselves only, until they log off. Use /superop for world + everyone.");
				src.sendMessage(p, Y + "You're op until you log off." + G + " Gamemode, tp, give etc. on yourself only.");
			}
			n++;
		}
		return n;
	}

	private static int deop(CommandContext<CommandSource> c) throws CommandSyntaxException {
		CommandSource src = c.getSource();
		if (!Srv.is_server(src)) { src.sendMessage(R + "Multiplayer only."); return 0; }
		if (!Perms.is_super(src)) { src.sendMessage(R + "Only super ops can deop people."); return 0; }
		int n = 0;
		for (Entity e : c.getArgument("target", EntitySelector.class).get(src)) {
			if (!(e instanceof Player)) continue;
			Player p = (Player) e;
			boolean was = Perms.drop_temp(p) | Srv.is_op(src, p);
			Srv.set_op(src, p, false);
			src.sendMessage(was ? Y + p.username + " is no longer op." : R + p.username + " wasnt op.");
			if (was) src.sendMessage(p, Y + "You're no longer op.");
			n++;
		}
		return n;
	}

	@SuppressWarnings("unchecked")
	private static void rip(CommandDispatcher<CommandSource> d, String name) {
		CommandNode<CommandSource> root = d.getRoot();
		if (root.getChild(name) == null) return;
		for (String f : new String[]{"children", "literals", "arguments"}) {
			try {
				Field fl = CommandNode.class.getDeclaredField(f);
				fl.setAccessible(true);
				((Map<String, ?>) fl.get(root)).remove(name);
			} catch (NoSuchFieldException ignored) {
			} catch (Throwable t) {
				Sovryn.LOG.error("couldnt remove vanilla /{}", name, t);
			}
		}
	}

	static final class Srv {
		static java.lang.reflect.Method own(CommandSource src, String n, Class<?>... a) {
			try { return src.getClass().getMethod(n, a); } catch (Exception e) { return null; }
		}

		static boolean is_server(CommandSource src) {
			java.lang.reflect.Method o = own(src, "oh_server");
			if (o != null) { try { return (Boolean) o.invoke(src); } catch (Exception e) { return false; } }
			for (Class<?> i : src.getClass().getInterfaces()) if (i.getName().equals("net.minecraft.server.net.command.IServerCommandSource")) return true;
			return false;
		}

		private static Object plist(CommandSource src) throws Exception {
			Object server = src.getClass().getMethod("getServer").invoke(src);
			return server.getClass().getField("playerList").get(server);
		}

		static boolean is_op(CommandSource src, Player p) {
			java.lang.reflect.Method o = own(src, "oh_is_op", String.class);
			if (o != null) { try { return (Boolean) o.invoke(src, p.username); } catch (Exception e) { return false; } }
			try { return (Boolean) plist(src).getClass().getMethod("isOp", UUID.class).invoke(plist(src), p.uuid); }
			catch (Exception e) { return false; }
		}

		static void set_op(CommandSource src, Player p, boolean on) {
			java.lang.reflect.Method o = own(src, "oh_set_op", String.class, boolean.class);
			if (o != null) { try { o.invoke(src, p.username, on); } catch (Exception e) { Sovryn.LOG.error("op list poke failed", e); } return; }
			try {
				Object pl = plist(src);
				pl.getClass().getMethod(on ? "opPlayer" : "deopPlayer", UUID.class).invoke(pl, p.uuid);

				try {
					Class<?> pc = p.getClass();
					Object nick = pc.getField("nickname").get(p), score = pc.getField("score").get(p), col = pc.getField("chatColor").get(p);
					pl.getClass().getMethod("updatePlayerProfile", String.class, String.class, UUID.class, int.class, byte.class, boolean.class, boolean.class)
						.invoke(pl, p.username, nick, p.uuid, score, col, true, on);
				} catch (Exception ignored) {}
			} catch (Exception e) {
				Sovryn.LOG.error("op list poke failed", e);
			}
		}
	}
}
