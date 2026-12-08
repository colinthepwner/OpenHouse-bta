package openhouse.mod.cmds;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.tree.CommandNode;
import net.minecraft.core.net.command.CommandSource;
import openhouse.mod.cmds.fuzz.Aliases;

import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Predicate;

public final class Shared {
	private Shared() {}

	private static final Map<String, Command<CommandSource>> mine = new HashMap<>();
	private static Field req_f, cmd_f;

	public static void mine(String root, Command<CommandSource> cmd) { mine.put(root, cmd); }

	@SuppressWarnings("unchecked")
	public static void fix(CommandDispatcher<CommandSource> d) {
		try {
			if (req_f == null) {
				req_f = CommandNode.class.getDeclaredField("requirement"); req_f.setAccessible(true);
				cmd_f = CommandNode.class.getDeclaredField("command"); cmd_f.setAccessible(true);
			}
			for (Map.Entry<String, Command<CommandSource>> e : mine.entrySet()) {
				CommandNode<CommandSource> n = d.getRoot().getChild(e.getKey());
				if (n == null) continue;
				Predicate<CommandSource> theirs = (Predicate<CommandSource>) req_f.get(n);
				cmd_f.set(n, e.getValue());
				req_f.set(n, (Predicate<CommandSource>) s -> true);

				for (CommandNode<CommandSource> kid : n.getChildren()) {
					Predicate<CommandSource> own = (Predicate<CommandSource>) req_f.get(kid);
					req_f.set(kid, theirs.and(own).and(CommandSource::hasAdmin));
				}
			}

			for (CommandNode<CommandSource> n : d.getRoot().getChildren()) {
				Command<CommandSource> c = mine.get(Aliases.target_of(n.getName()));
				if (c == null) continue;
				cmd_f.set(n, c);
				req_f.set(n, (Predicate<CommandSource>) s -> true);
			}
		} catch (ReflectiveOperationException | RuntimeException ex) {
			Sovryn.LOG.warn("couldnt untangle shared commands, /afk might be op only", ex);
		}
	}
}
