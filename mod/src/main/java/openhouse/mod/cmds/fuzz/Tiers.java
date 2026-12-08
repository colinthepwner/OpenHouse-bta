package openhouse.mod.cmds.fuzz;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.tree.CommandNode;
import net.minecraft.core.net.command.CommandManager;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public final class Tiers {
	private Tiers() {}

	public static final int VANILLA = 0, OURS = 1, MOD = 2;
	private static final Map<String, Integer> tier = new ConcurrentHashMap<>();

	public static Set<String> roots(CommandDispatcher<?> d) {
		Set<String> s = new HashSet<>();
		for (CommandNode<?> n : d.getRoot().getChildren()) s.add(n.getName());
		return s;
	}

	public static void tag(CommandManager.CommandRegistry reg, CommandDispatcher<?> d, Set<String> before) {
		String pkg = reg.getClass().getName();

		int t = pkg.startsWith("net.minecraft.") ? VANILLA : pkg.startsWith("openhouse.") ? OURS : MOD;
		for (String nm : roots(d)) if (!before.contains(nm)) tier.put(nm, t);
	}

	public static void set(String name, int t) { tier.put(name, t); }
	public static int get(String name) { return tier.getOrDefault(name, MOD); }

	public static double penalty(String root) {
		switch (get(root)) {
			case VANILLA: return 0;
			case OURS: return 0.12;
			default: return 0.35;
		}
	}
}
