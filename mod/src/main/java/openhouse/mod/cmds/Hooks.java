package openhouse.mod.cmds;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.Set;
import net.minecraft.core.net.command.CommandManager;
import net.minecraft.core.net.command.CommandSource;
import net.minecraft.core.net.command.TextFormatting;
import openhouse.mod.cmds.fuzz.Aliases;
import openhouse.mod.cmds.fuzz.Resolver;
import openhouse.mod.cmds.fuzz.Tiers;

public final class Hooks {
	private Hooks() {}

	public static void registering(CommandManager.CommandRegistry reg, CommandDispatcher<CommandSource> d, Runnable go) {
		Set<String> before = Tiers.roots(d);
		try { go.run(); }
		finally { Tiers.tag(reg, d, before); }
	}

	public static void vanilla(String name) { Tiers.set(name, Tiers.VANILLA); }

	public static void registered(CommandDispatcher<CommandSource> d) {
		OpCmds.install(d);
		Shared.fix(d);
		Aliases.apply(d);
		Looks.open(d);
		Perms.lock(d);
	}

	public static String running(CommandDispatcher<CommandSource> d, String cmd, CommandSource src) throws CommandSyntaxException {
		Resolver.Result r = null;
		try { r = Resolver.resolve(d, src, cmd); }
		catch (Throwable t) { Sovryn.LOG.error("fuzzy fix blew up on '{}', running it as typed", cmd, t); }
		if (r != null && r.changed) {
			if (src.getSender() != null) src.sendMessage(TextFormatting.LIGHT_GRAY + "» /" + r.cmd);
			cmd = r.cmd;
		}
		String wp = QolCmds.tp_to_mark(d, cmd, src);
		if (wp != null) cmd = wp;
		Perms.check(d, cmd, src);
		locked(d, cmd, src);
		QolCmds.saw(d, cmd, src);
		return cmd;
	}

	static void locked(CommandDispatcher<CommandSource> d, String cmd, CommandSource src) throws CommandSyntaxException {
		int sp = cmd.indexOf(' ');
		String root = (sp < 0 ? cmd : cmd.substring(0, sp)).toLowerCase(java.util.Locale.ROOT);
		com.mojang.brigadier.tree.CommandNode<CommandSource> r = d.getRoot().getChild(root);
		if (r == null) return;

		if (r.canUse(src)) {
			String[] w = cmd.toLowerCase(java.util.Locale.ROOT).split(" +");
			boolean shut = false;
			for (int i = 1; i < w.length && !shut; i++) {
				com.mojang.brigadier.tree.CommandNode<CommandSource> k = r.getChild(w[i]);
				if (!(k instanceof com.mojang.brigadier.tree.LiteralCommandNode)) {

					boolean any = false, open = false;
					for (com.mojang.brigadier.tree.CommandNode<CommandSource> a : r.getChildren()) {
						if (a instanceof com.mojang.brigadier.tree.LiteralCommandNode) continue;
						any = true;
						open |= a.canUse(src);
					}
					if (!any || open) return;
					shut = true;
					break;
				}
				root += " " + w[i];
				shut = !k.canUse(src);
				r = k;
			}
			if (!shut) return;
		}
		boolean own = Looks.own(src);
		String why = own ? "Cheats are off in this world, so /" + root + " won't work here." : "Only ops can use /" + root + ".";
		throw new com.mojang.brigadier.exceptions.SimpleCommandExceptionType(() -> why).create();
	}

	public static boolean admin(boolean real, CommandSource src) {
		if (real || Perms.raw.get()) return real;
		try { return Perms.is_temp(src.getSender()); } catch (Throwable t) { return false; }
	}
}
