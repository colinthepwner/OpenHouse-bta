package openhouse.mod.cmds;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.ArgumentTypeString;
import com.mojang.brigadier.builder.ArgumentBuilderLiteral;
import com.mojang.brigadier.builder.ArgumentBuilderRequired;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.tree.LiteralCommandNode;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.net.command.CommandSource;
import net.minecraft.core.net.command.arguments.ArgumentTypeEntity;
import net.minecraft.core.net.command.helpers.EntitySelector;

import java.util.Random;

import static openhouse.mod.cmds.QolCmds.G;
import static openhouse.mod.cmds.QolCmds.R;
import static openhouse.mod.cmds.QolCmds.W;
import static openhouse.mod.cmds.QolCmds.Y;
import static openhouse.mod.cmds.QolCmds.me;
import static openhouse.mod.cmds.QolCmds.names;
import static openhouse.mod.cmds.QolCmds.one;

public final class FunCmds implements net.minecraft.core.net.command.CommandManager.CommandRegistry {

	private static final Random RNG = new Random();

	@Override
	public void register(CommandDispatcher<CommandSource> d) {
		roll(d); flip(d); ball(d); calc(d); emotes(d);
	}

	private static String who(CommandContext<CommandSource> c) {
		Player p = c.getSource().getSender();
		return p != null ? p.username : c.getSource().getName();
	}

	private void roll(CommandDispatcher<CommandSource> d) {
		LiteralCommandNode<CommandSource> n = d.register(ArgumentBuilderLiteral.<CommandSource>literal("roll")
			.executes(c -> roll_it(c, "d6"))
			.then(ArgumentBuilderRequired.<CommandSource, String>argument("dice", ArgumentTypeString.word()).executes(c -> roll_it(c, c.getArgument("dice", String.class)))));
		names(d, n, "dice", "rolldice", "rng", "d20");
	}

	private static int roll_it(CommandContext<CommandSource> c, String spec) {
		String s = spec.toLowerCase().trim();
		int cnt = 1, sides;
		try {
			int at = s.indexOf('d');
			if (at < 0) sides = Integer.parseInt(s);
			else {
				cnt = at == 0 ? 1 : Integer.parseInt(s.substring(0, at));
				sides = Integer.parseInt(s.substring(at + 1));
			}
		} catch (NumberFormatException e) {
			c.getSource().sendMessage(R + "Try " + W + "/roll 20" + R + " or " + W + "/roll 2d6");
			return 0;
		}
		if (cnt < 1 || cnt > 20 || sides < 2 || sides > 1000) {
			c.getSource().sendMessage(R + "1-20 dice, 2-1000 sides.");
			return 0;
		}
		StringBuilder sb = new StringBuilder();
		int tot = 0;
		for (int i = 0; i < cnt; i++) {
			int v = RNG.nextInt(sides) + 1;
			tot += v;
			if (cnt > 1) sb.append(i == 0 ? "" : " + ").append(v);
		}
		c.getSource().sendMessageToAllPlayers(Y + who(c) + " rolled " + W + (cnt > 1 ? cnt : "") + "d" + sides + Y + ": " + W + tot + (cnt > 1 ? G + " (" + sb + ")" : ""));
		return tot;
	}

	private void flip(CommandDispatcher<CommandSource> d) {
		LiteralCommandNode<CommandSource> n = d.register(ArgumentBuilderLiteral.<CommandSource>literal("flip").executes(c -> {
			c.getSource().sendMessageToAllPlayers(Y + who(c) + " flipped a coin: " + W + (RNG.nextBoolean() ? "Heads" : "Tails"));
			return 1;
		}));
		names(d, n, "coin", "coinflip", "headsortails");
	}

	private static final String[] BALL = {
		"It is certain.", "Without a doubt.", "Yes.", "Most likely.", "Signs point to yes.", "Outlook good.",
		"Ask again later.", "Cannot predict now.", "Better not tell you now.", "Concentrate and ask again.",
		"Don't count on it.", "My sources say no.", "Very doubtful.", "No.", "Absolutely not.", "Creepers say yes."
	};

	private void ball(CommandDispatcher<CommandSource> d) {
		LiteralCommandNode<CommandSource> n = d.register(ArgumentBuilderLiteral.<CommandSource>literal("eightball")
			.then(ArgumentBuilderRequired.<CommandSource, String>argument("question", ArgumentTypeString.greedyString()).executes(c -> {
				String q = c.getArgument("question", String.class);
				c.getSource().sendMessageToAllPlayers(Y + who(c) + " asks: " + W + q);
				c.getSource().sendMessageToAllPlayers(G + "  8-ball: " + Y + BALL[RNG.nextInt(BALL.length)]);
				return 1;
			})));
		openhouse.mod.cmds.fuzz.Aliases.quiet(d, "8ball", n);
		names(d, n, "magic8", "ask", "oracle");
	}

	private void calc(CommandDispatcher<CommandSource> d) {
		LiteralCommandNode<CommandSource> n = d.register(ArgumentBuilderLiteral.<CommandSource>literal("calc")
			.then(ArgumentBuilderRequired.<CommandSource, String>argument("expr", ArgumentTypeString.greedyString()).executes(c -> {
				String e = c.getArgument("expr", String.class);
				double v;
				try { v = new Calc(e).run(); }
				catch (IllegalArgumentException ex) { c.getSource().sendMessage(R + "Cant work that out: " + G + ex.getMessage()); return 0; }
				String out = (v == Math.rint(v) && Math.abs(v) < 1e15) ? String.valueOf((long) v) : String.format("%.4f", v).replaceAll("0+$", "");
				String stacks = "";
				if (v == Math.rint(v) && v >= 64 && v < 1e9) {
					long l = (long) v;
					stacks = G + "  (" + l / 64 + " stacks" + (l % 64 > 0 ? " + " + l % 64 : "") + ")";
				}
				c.getSource().sendMessage(G + e + " = " + Y + out + stacks);
				return 1;
			})));
		names(d, n, "math", "calculate", "eval", "solve");
	}

	static final class Calc {
		private final String s; private int i;
		Calc(String s) { this.s = s.toLowerCase().replace("stacks", "*64").replace("stack", "*64").replace("x", "*").replace(" ", ""); }

		double run() {
			if (s.isEmpty()) throw new IllegalArgumentException("nothing there");
			double v = sum();
			if (i < s.length()) throw new IllegalArgumentException("stuck at '" + s.charAt(i) + "'");
			if (Double.isNaN(v) || Double.isInfinite(v)) throw new IllegalArgumentException("thats not a number");
			return v;
		}

		private boolean eat(char c) { if (i < s.length() && s.charAt(i) == c) { i++; return true; } return false; }

		private double sum() {
			double v = prod();
			while (true) { if (eat('+')) v += prod(); else if (eat('-')) v -= prod(); else return v; }
		}

		private double prod() {
			double v = pow();
			while (true) {
				if (eat('*')) v *= pow();
				else if (eat('/')) { double b = pow(); if (b == 0) throw new IllegalArgumentException("divide by zero"); v /= b; }
				else if (eat('%')) { double b = pow(); if (b == 0) throw new IllegalArgumentException("mod by zero"); v %= b; }
				else return v;
			}
		}

		private double pow() {
			double b = unary();
			return eat('^') ? Math.pow(b, pow()) : b;
		}

		private double unary() {
			if (eat('-')) return -unary();
			if (eat('+')) return unary();
			return atom();
		}

		private int depth;

		private double atom() {
			if (++depth > 64) throw new IllegalArgumentException("too nested");
			try {
				if (eat('(')) {
					double v = sum();
					if (!eat(')')) throw new IllegalArgumentException("missing )");
					return v;
				}
				int st = i;
				if (i < s.length() && Character.isLetter(s.charAt(i))) {
					while (i < s.length() && Character.isLetter(s.charAt(i))) i++;
					String f = s.substring(st, i);
					if (f.equals("pi")) return Math.PI;
					if (f.equals("e")) return Math.E;
					double a = atom();
					switch (f) {
						case "sqrt": if (a < 0) throw new IllegalArgumentException("sqrt of negative"); return Math.sqrt(a);
						case "abs": return Math.abs(a);
						case "floor": return Math.floor(a);
						case "ceil": return Math.ceil(a);
						case "round": return Math.round(a);
						default: throw new IllegalArgumentException("dont know '" + f + "'");
					}
				}
				while (i < s.length() && (Character.isDigit(s.charAt(i)) || s.charAt(i) == '.' || s.charAt(i) == ',')) i++;
				if (st == i) throw new IllegalArgumentException(i < s.length() ? "unexpected '" + s.charAt(i) + "'" : "ends too early");
				try { return Double.parseDouble(s.substring(st, i).replace(",", "")); }
				catch (NumberFormatException e) { throw new IllegalArgumentException("bad number"); }
			} finally { depth--; }
		}
	}

	private void emotes(CommandDispatcher<CommandSource> d) {
		emote(d, "hug", "hugs", "cuddle", "embrace");
		emote(d, "slap", "slaps", "smack", "bonk");
		emote(d, "highfive", "high-fives", "hi5", "five");
		emote(d, "poke", "pokes", "nudge", "prod");
		emote(d, "wave", "waves at", "hi", "hello", "greet");
		emote(d, "fistbump", "fist-bumps", "bump", "pound");
	}

	private void emote(CommandDispatcher<CommandSource> d, String name, String verb, String... al) {
		LiteralCommandNode<CommandSource> n = d.register(ArgumentBuilderLiteral.<CommandSource>literal(name)
			.then(ArgumentBuilderRequired.<CommandSource, EntitySelector>argument("player", ArgumentTypeEntity.username()).executes(c -> {
				Player p = me(c), t = one(c, "player");
				if (t == null) { c.getSource().sendMessage(R + "Not online."); return 0; }
				String tn = t == p ? "themselves" : t.username;
				c.getSource().sendMessageToAllPlayers(Y + "* " + p.username + " " + verb + " " + tn);
				return 1;
			})));
		names(d, n, al);
	}
}
