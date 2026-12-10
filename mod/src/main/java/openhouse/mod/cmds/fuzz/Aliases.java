package openhouse.mod.cmds.fuzz;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.ArgumentBuilderLiteral;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import com.mojang.brigadier.tree.CommandNode;
import com.mojang.brigadier.tree.LiteralCommandNode;
import net.minecraft.core.net.command.CommandSource;

import java.util.LinkedHashMap;
import java.util.Map;

public final class Aliases {
	private Aliases() {}

	private static final Map<String, String[]> TABLE = new LinkedHashMap<>();
	static {
		TABLE.put("gamemode", new String[]{"gm", "gmode", "mode"});
		TABLE.put("teleport", new String[]{"tp", "tele", "warp"});
		TABLE.put("give", new String[]{"i", "item", "get"});
		TABLE.put("message", new String[]{"msg", "tell", "whisper", "pm", "dm", "m"});
		TABLE.put("clear", new String[]{"ci", "clearinv", "clearinventory"});
		TABLE.put("summon", new String[]{"spawnmob", "mob"});
		TABLE.put("gamerule", new String[]{"gr", "rule"});
		TABLE.put("help", new String[]{"?", "h"});
		TABLE.put("playsound", new String[]{"sound", "ps"});
		TABLE.put("achievement", new String[]{"ach", "advancement"});
		TABLE.put("structure", new String[]{"struct"});
		TABLE.put("setworldspawn", new String[]{"setspawn", "worldspawn"});
		TABLE.put("weather", new String[]{"w", "wthr"});
		TABLE.put("kill", new String[]{"slay"});
		TABLE.put("place", new String[]{"gen", "generate"});
	}

	private static final Map<String, String> of = new java.util.concurrent.ConcurrentHashMap<>();
	public static String target_of(String alias) { return of.get(alias); }

	public static void apply(CommandDispatcher<CommandSource> d) {
		for (Map.Entry<String, String[]> e : TABLE.entrySet()) {
			CommandNode<CommandSource> tgt = d.getRoot().getChild(e.getKey());
			if (tgt == null) continue;
			for (String a : e.getValue()) alias(d, a, tgt);
		}
	}

	public static void quiet(CommandDispatcher<CommandSource> d, String name, CommandNode<CommandSource> tgt) {
		if (d.getRoot().getChild(name) != null) return;
		d.getRoot().addChild(new Quiet(name, tgt));
		of.put(name, tgt.getName());
		Tiers.set(name, Tiers.get(tgt.getName()));
	}

	static final class Quiet extends LiteralCommandNode<CommandSource> {
		Quiet(String name, CommandNode<CommandSource> tgt) {
			super(name, tgt.getCommand(), tgt.getRequirement(), tgt.getChildren().isEmpty() ? null : tgt, null, false);
		}
		@Override public java.util.concurrent.CompletableFuture<Suggestions> listSuggestions(CommandContext<CommandSource> c, SuggestionsBuilder b) {
			return b.getRemaining().isEmpty() ? Suggestions.empty() : super.listSuggestions(c, b);
		}
	}

	@SuppressWarnings("unchecked")

	public static String target(String name) { return of.get(name); }

	public static void alias(CommandDispatcher<CommandSource> d, String name, CommandNode<CommandSource> tgt) {
		if (d.getRoot().getChild(name) != null) return;
		ArgumentBuilderLiteral<CommandSource> b = ArgumentBuilderLiteral.literal(name);
		b.requires(tgt.getRequirement());
		if (tgt.getCommand() != null) b.executes(tgt.getCommand());
		if (!tgt.getChildren().isEmpty()) b.redirect(tgt);
		d.register(b);
		of.put(name, tgt.getName());
		Tiers.set(name, Tiers.get(tgt.getName()));
	}
}
