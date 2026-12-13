package openhouse.mod.cmds;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import com.mojang.brigadier.tree.CommandNode;
import java.util.function.Predicate;
import net.minecraft.core.net.command.CommandSource;

final class Looks {
	private Looks() {}

	private static final String[][] PATHS = { {"seed"}, {"biome", "get"}, {"spawn", "get"} };

	@SuppressWarnings("unchecked")
	static void open(CommandDispatcher<CommandSource> d) {
		try {
			java.lang.reflect.Field req_f = CommandNode.class.getDeclaredField("requirement"), cmd_f = CommandNode.class.getDeclaredField("command");
			req_f.setAccessible(true);
			cmd_f.setAccessible(true);

			for (String[] p : PATHS) {
				CommandNode<CommandSource> n = d.getRoot();
				Predicate<CommandSource> above = null;
				for (int i = 0; i < p.length && n != null; i++) {
					CommandNode<CommandSource> k = n.getChild(p[i]);
					if (k == null) break;
					if (above != null) for (CommandNode<CommandSource> sib : n.getChildren()) {
						if (sib == k) continue;
						Predicate<CommandSource> own_req = (Predicate<CommandSource>) req_f.get(sib), gate = above;
						req_f.set(sib, (Predicate<CommandSource>) src -> gate.test(src) && (own_req == null || own_req.test(src)));
					}
					Predicate<CommandSource> req = (Predicate<CommandSource>) req_f.get(k);
					if (req != null) {
						req_f.set(k, (Predicate<CommandSource>) src -> own(src) || req.test(src));
						above = above == null ? req : above.and(req);
					}

					Command<CommandSource> run = (Command<CommandSource>) cmd_f.get(k);
					if (i < p.length - 1 && run != null && above != null) {
						Predicate<CommandSource> gate = above;
						String name = p[0];
						cmd_f.set(k, (Command<CommandSource>) c -> {
							if (!gate.test(c.getSource())) throw new SimpleCommandExceptionType(() -> "Cheats are off in this world, so /" + name + " won't work here.").create();
							return run.run(c);
						});
					}
					n = k;
				}
			}
		} catch (Throwable t) {
			Sovryn.LOG.warn("couldnt open /seed etc to cheats-off single player, they keep the vanilla gate", t);
		}
	}

	static boolean own(CommandSource s) {
		if (s == null) return false;
		if (s.getClass().getName().endsWith("ClientCommandSource")) return true;

		if (openhouse.mod.Solo.SERVER) {
			try { net.minecraft.core.entity.player.Player p = s.getSender(); return p != null && openhouse.mod.server.ServerRoom.isLanHostName(p.username); }
			catch (Throwable t) { return false; }
		}
		try { return java.lang.reflect.Proxy.isProxyClass(s.getClass()) && java.lang.reflect.Proxy.getInvocationHandler(s).getClass().getName().startsWith("openhouse.mod.cmds.client.Fix"); }
		catch (Throwable t) { return false; }
	}
}
