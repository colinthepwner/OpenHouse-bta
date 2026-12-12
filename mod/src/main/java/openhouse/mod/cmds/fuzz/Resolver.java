package openhouse.mod.cmds.fuzz;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.ParseResults;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.ArgumentTypeBool;
import com.mojang.brigadier.arguments.ArgumentTypeString;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.context.CommandContextBuilder;
import com.mojang.brigadier.suggestion.Suggestion;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import com.mojang.brigadier.tree.ArgumentCommandNode;
import com.mojang.brigadier.tree.CommandNode;
import com.mojang.brigadier.tree.LiteralCommandNode;
import net.minecraft.core.block.Block;
import net.minecraft.core.block.Blocks;
import net.minecraft.core.item.Item;
import net.minecraft.core.lang.I18n;
import net.minecraft.core.net.command.CommandSource;
import net.minecraft.core.net.command.arguments.ArgumentTypeBlock;
import net.minecraft.core.net.command.arguments.ArgumentTypeChunkCoordinates;
import net.minecraft.core.net.command.arguments.ArgumentTypeEntity;
import net.minecraft.core.net.command.arguments.ArgumentTypeIntegerCoordinates;
import net.minecraft.core.net.command.arguments.ArgumentTypeItemStack;
import net.minecraft.core.net.command.arguments.ArgumentTypeVector3d;
import net.minecraft.core.util.collection.NamespaceID;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public final class Resolver {
	private Resolver() {}

	static final double SKIP_ROOT = 2.0;
	static final double SKIP_LIT = 1.4;
	static final double REFUND = 1.2;
	static final double LOOSE = 2.0;
	static final double UNKNOWN_NAME = 1.0;
	static final double FREE_WORD = 0.5;
	static final double SHADOW = 1.0;
	static final double SKIP_MEH = 0.3;
	static final Set<String> MEH = Set.of("query", "get", "list", "info", "check", "locate");
	static final double FILL = 1.6;
	static final double FILL_ME = 0.8;
	static final double GLUE = 0.4;
	static final int MAX_SKIPS = 2, MAX_FILLS = 2, KEEP = 10;

	enum Kind { ENTITY, COORDS3, COORDS2, GREEDY, FREE, ENUM }

	public static final class Result {
		public final String cmd;
		public final double cost;
		public final boolean changed;
		Result(String cmd, double cost, boolean changed) { this.cmd = cmd; this.cost = cost; this.changed = changed; }
	}

	private static final class Cand {
		final String out; final String[] surf;
		Cand(String out, String... surf) { this.out = out; this.surf = surf; }
	}

	private static final class Hit {
		final List<String> out; final double cost;
		Hit(List<String> out, double cost) { this.out = out; this.cost = cost; }
	}

	private static final Map<CommandNode<?>, List<Cand>> cand_cache = new IdentityHashMap<>();
	private static Object cache_owner;
	private static List<Cand> item_cands, block_cands;

	public static volatile java.util.function.Supplier<Collection<String>> extra_names = Collections::emptyList;

	private static final Map<String, String> ENTITY_WORDS = new HashMap<>();
	private static final Map<String, String> BOOL_WORDS = new HashMap<>();
	static {
		for (String s : new String[]{"me", "myself", "self", "i", "mine", "my"}) ENTITY_WORDS.put(s, "@s");
		for (String s : new String[]{"all", "everyone", "everybody", "players"}) ENTITY_WORDS.put(s, "@a");
		for (String s : new String[]{"nearest", "closest"}) ENTITY_WORDS.put(s, "@p");
		for (String s : new String[]{"random", "rand"}) ENTITY_WORDS.put(s, "@r");
		for (String s : new String[]{"on", "yes", "y", "enable", "enabled", "1", "t", "tru", "ture"}) BOOL_WORDS.put(s, "true");
		for (String s : new String[]{"off", "no", "n", "disable", "disabled", "0", "f", "flase", "fasle"}) BOOL_WORDS.put(s, "false");
	}

	public static Result resolve(CommandDispatcher<CommandSource> disp, CommandSource real_src, String raw) { return resolve(disp, real_src, raw, -1); }

	public static synchronized Result resolve(CommandDispatcher<CommandSource> disp, CommandSource real_src, String raw, int lvl) {
		if (disp == null || raw == null) return null;
		String in = raw.startsWith("/") ? raw.substring(1) : raw;
		in = in.trim();
		if (in.isEmpty()) return null;
		if (cache_owner != disp) { cand_cache.clear(); cache_owner = disp; }
		CommandSource src = lvl == 0 ? plain(real_src) : admin(real_src);

		if (valid(disp, src, in)) {
			String me = me_words(disp, src, in);
			return me != null ? new Result(me, 0.2, true) : new Result(in, 0, false);
		}

		List<String> toks = tokenize(in);
		if (toks.isEmpty()) return null;

		String head = Fz.low(toks.get(0));
		if (ServerRoots.has(head) && disp.getRoot().getChild(head) == null) return null;

		String short_lock = null;
		if (head.length() <= 2 && disp.getRoot().getChild(head) == null) {
			if (head.length() < 2 || (short_lock = short_root(disp, head)) == null) return null;
		}

		List<List<String>> tries = new ArrayList<>();
		tries.add(toks);
		for (int i = 1; i < toks.size() - 1 && tries.size() < 3; i++) {
			if (!toks.get(i).matches("\\d{1,5}") || toks.get(i + 1).matches("[-~^\\d.]+")) continue;
			List<String> t2 = new ArrayList<>(toks);
			t2.add(t2.remove(i));
			tries.add(t2);
		}
		List<Hit> all = new ArrayList<>();
		for (int t = 0; t < tries.size(); t++) {
			Search s = new Search(disp, src, tries.get(t));
			s.walk(disp.getRoot(), tries.get(t), 0, t == 0 ? 0 : MOVED, new ArrayList<>(), 0, 0, 0, false);
			all.addAll(s.hits);
		}
		all.sort((a, b) -> Double.compare(a.cost, b.cost));

		double cap = 2.6 * toks.size() + 1.5;

		CommandNode<CommandSource> typed = disp.getRoot().getChild(head);
		String lock = typed == null ? short_lock : canon(typed);
		for (Hit h : all) {
			if (h.cost > cap) break;
			if (lock != null && (h.out.isEmpty() || !h.out.get(0).equalsIgnoreCase(lock))) continue;
			if (lvl == 1 && !h.out.isEmpty() && barred(disp, real_src, h.out.get(0))) continue;
			String cmd = String.join(" ", h.out);
			if (valid(disp, src, cmd)) return new Result(cmd, h.cost, !cmd.equals(in));
		}

		if (lock != null) return null;

		String srv = ServerRoots.best(head);
		if (srv != null && !srv.equals(head)) {
			StringBuilder sb = new StringBuilder(srv);
			for (int i = 1; i < toks.size(); i++) sb.append(' ').append(toks.get(i));
			return new Result(sb.toString(), 1, true);
		}
		return null;
	}

	static final double MOVED = 0.3;

	static String short_root(CommandDispatcher<CommandSource> disp, String head) {
		String exact = null, start = null;
		int exact_tier = Integer.MAX_VALUE;
		boolean exact_tie = false, start_many = false;
		for (CommandNode<CommandSource> n : disp.getRoot().getChildren()) {
			String nm = Fz.low(n.getName());
			if (nm.isEmpty() || nm.charAt(0) != head.charAt(0)) continue;
			String cn = Fz.cons(Fz.squish(nm)), c = canon(n);
			if (cn.equals(head)) {
				int t = Tiers.get(c);
				if (t < exact_tier) { exact = c; exact_tier = t; exact_tie = false; }
				else if (t == exact_tier && !c.equals(exact)) exact_tie = true;
				continue;
			}
			if (!nm.startsWith(head) && !cn.startsWith(head)) continue;
			if (start != null && !start.equals(c)) start_many = true;
			start = c;
		}
		if (exact != null) return exact_tie ? null : exact;
		return start_many ? null : start;
	}

	static String me_words(CommandDispatcher<CommandSource> disp, CommandSource src, String in) {
		try {
			Set<String> on = new java.util.HashSet<>();
			Collection<String> c = src.getPlayerUsernames();
			if (c != null) for (String n : c) on.add(Fz.low(n));
			Collection<String> x = extra_names.get();
			if (x != null) for (String n : x) on.add(Fz.low(n));
			ParseResults<CommandSource> pr = disp.parse(in, src);
			List<int[]> at = new ArrayList<>();
			List<String> to = new ArrayList<>();

			for (CommandContextBuilder<CommandSource> cb = pr.getContext(); cb != null; cb = cb.getChild())
				for (com.mojang.brigadier.context.ParsedCommandNode<CommandSource> pn : cb.getNodes()) {
					if (!(pn.getNode() instanceof ArgumentCommandNode) || !(((ArgumentCommandNode<CommandSource, ?>) pn.getNode()).getType() instanceof ArgumentTypeEntity)) continue;
					String w = in.substring(pn.getRange().getStart(), pn.getRange().getEnd()), sel = ENTITY_WORDS.get(Fz.low(w));
					if (sel == null || on.contains(Fz.low(w))) continue;
					at.add(new int[] { pn.getRange().getStart(), pn.getRange().getEnd() });
					to.add(sel);
				}
			if (at.isEmpty()) return null;
			StringBuilder sb = new StringBuilder(in);
			for (int i = at.size() - 1; i >= 0; i--) sb.replace(at.get(i)[0], at.get(i)[1], to.get(i));
			String out = sb.toString();
			return valid(disp, src, out) ? out : null;
		} catch (Throwable t) { return null; }
	}

	public static boolean valid(CommandDispatcher<CommandSource> disp, CommandSource src, String cmd) {
		try {
			ParseResults<CommandSource> pr = disp.parse(cmd, src);
			if (pr.getReader().canRead() || !pr.getExceptions().isEmpty()) return false;
			return pr.getContext().getLastChild().getCommand() != null;
		} catch (Throwable t) {
			return false;
		}
	}

	static CommandSource plain(CommandSource real) {
		return (CommandSource) Proxy.newProxyInstance(Resolver.class.getClassLoader(), new Class<?>[]{CommandSource.class},
			(p, m, a) -> m.getName().equals("hasAdmin") ? Boolean.FALSE : m.invoke(real, a));
	}

	static boolean barred(CommandDispatcher<CommandSource> disp, CommandSource real, String root) {
		CommandNode<CommandSource> n = disp.getRoot().getChild(root);
		if (n == null || openhouse.mod.cmds.Perms.self_ok(canon(n))) return false;
		try { return !n.canUse(plain(real)); } catch (Throwable t) { return false; }
	}

	static CommandSource admin(CommandSource real) {
		return (CommandSource) Proxy.newProxyInstance(Resolver.class.getClassLoader(), new Class<?>[]{CommandSource.class},
			(p, m, a) -> m.getName().equals("hasAdmin") ? Boolean.TRUE : m.invoke(real, a));
	}

	static List<String> tokenize(String s) {
		List<String> out = new ArrayList<>();
		StringBuilder cur = new StringBuilder();
		boolean q = false; int depth = 0;
		for (int i = 0; i < s.length(); i++) {
			char c = s.charAt(i);
			if (c == '"') q = !q;
			if (!q && (c == '{' || c == '[')) depth++;
			if (!q && (c == '}' || c == ']')) depth = Math.max(0, depth - 1);
			if (c == ' ' && !q && depth == 0) {
				if (cur.length() > 0) { out.add(cur.toString()); cur.setLength(0); }
			} else cur.append(c);
		}
		if (cur.length() > 0) out.add(cur.toString());
		return out;
	}

	private static final class Search {
		final CommandDispatcher<CommandSource> disp;
		final CommandSource src;
		final List<Hit> hits = new ArrayList<>();
		final Set<String> seen = new LinkedHashSet<>();
		final CommandContext<CommandSource> ctx;
		int budget = 60000;
		final Map<ArgumentCommandNode<CommandSource, ?>, List<Cand>> live_memo = new IdentityHashMap<>();

		final Map<List<Cand>, Map<String, Object[]>> top_memo = new IdentityHashMap<>();
		Collection<String> names;

		Search(CommandDispatcher<CommandSource> disp, CommandSource src, List<String> toks) {
			this.disp = disp; this.src = src;
			this.ctx = new CommandContextBuilder<>(disp, src, disp.getRoot(), 0).build("");
		}

		void push(List<String> out, String s) { out.add(s); }
		void pop(List<String> out) { out.remove(out.size() - 1); }

		double worst() { return hits.size() < KEEP ? Double.MAX_VALUE : hits.get(hits.size() - 1).cost; }

		void add(List<String> out, double cost) {
			String key = String.join(" ", out);
			if (!seen.add(key + "|" + Math.round(cost * 100))) return;
			hits.add(new Hit(new ArrayList<>(out), cost));
			hits.sort((a, b) -> Double.compare(a.cost, b.cost));
			if (hits.size() > KEEP) hits.remove(hits.size() - 1);
		}

		void walk(CommandNode<CommandSource> node, List<String> toks, int i, double cost, List<String> out, int skips, int fills, int depth, boolean loose) {
			if (--budget < 0 || cost >= worst() || depth > 24) return;
			int n = toks.size();
			if (i == n && node != disp.getRoot() && node.getCommand() != null && !loose) add(out, cost);
			CommandNode<CommandSource> kids_of = node.getRedirect() != null ? node.getRedirect() : node;
			boolean root = node == disp.getRoot();

			for (CommandNode<CommandSource> kid : kids_of.getChildren()) {
				if (kid instanceof LiteralCommandNode) {
					String lit = ((LiteralCommandNode<CommandSource>) kid).getLiteral();
					String say = root ? canon(kid) : lit;
					if (i < n) {
						String tok = toks.get(i);
						double c = Fz.cost(lit, tok);
						if (c >= 0) {
							if (root && c > 0) c += Tiers.penalty(lit) + (shadowed(tok) ? SHADOW : 0);

							if (loose && c == 0 && lit.length() >= 3) c = -REFUND;
							push(out, say);
							walk(kid, toks, i + 1, cost + c, out, skips, fills, depth + 1, false);
							pop(out);
						}

						if (root && i == 0 && tok.length() >= 3 && !shadowed(tok)) {
							for (int p = 2; p < tok.length(); p++) {
								double c1 = Fz.cost(lit, tok.substring(0, p));
								if (c1 < 0 || c1 > 0.6) continue;
								List<String> t2 = new ArrayList<>(toks);
								t2.set(0, tok.substring(0, p));
								t2.add(1, tok.substring(p));
								push(out, say);
								walk(kid, t2, 1, cost + c1 + GLUE + Tiers.penalty(lit), out, skips, fills, depth + 1, false);
								pop(out);
							}
						}

						if (skips < MAX_SKIPS) {
							push(out, say);
							walk(kid, toks, i, cost + (root ? SKIP_ROOT + Tiers.penalty(lit) : SKIP_LIT + (MEH.contains(lit) ? SKIP_MEH : 0)), out, skips + 1, fills, depth + 1, true);
							pop(out);
						}
					}
					continue;
				}
				if (!(kid instanceof ArgumentCommandNode)) continue;
				ArgumentCommandNode<CommandSource, ?> arg = (ArgumentCommandNode<CommandSource, ?>) kid;
				Kind k = kind(arg);
				double lz = loose ? LOOSE : 0;

				if (i < n) {
					if (k == Kind.GREEDY) {
						String rest = String.join(" ", toks.subList(i, n));
						push(out, rest);

						walk(kid, toks, n, cost + lz, out, skips, fills, depth + 1, loose);
						pop(out);
						continue;
					}
					String tok = toks.get(i), tl = Fz.low(tok);
					List<Cand> live = k == Kind.FREE && arg.getCustomSuggestions() != null ? live_memo.computeIfAbsent(arg, this::live_cands) : null;
					int max_k = k == Kind.COORDS3 ? 3 : k == Kind.COORDS2 ? 2 : k == Kind.ENUM ? 3 : 1;
					for (int kk = 1; kk <= Math.min(max_k, n - i); kk++) {
						String joined = String.join(" ", toks.subList(i, i + kk));
						if (!parses(arg, joined)) continue;
						double c = 0;
						boolean real = true;

						if (k == Kind.ENTITY && !joined.startsWith("@") && !online(joined)) { c = UNKNOWN_NAME + (joined.matches("\\d+") ? 1.5 : item_words().contains(Fz.low(joined)) ? 0.8 : 0); real = false; }

						if (k == Kind.ENUM) {
							List<Cand> cs = cands(arg);
							if (cs.isEmpty() || !has(cs, joined)) { real = false; c = FREE_WORD; }
						}
						if (k == Kind.FREE) {
							real = false;
							c = arg.getType() instanceof ArgumentTypeString ? FREE_WORD : 0;
							if (live != null && !live.isEmpty()) { c = has(live, joined) ? 0 : 1.0; real = c == 0; }
						}
						push(out, joined);
						walk(kid, toks, i + kk, cost + c + (real ? 0 : lz), out, skips, fills, depth + 1, loose && !real);
						pop(out);
					}
					if (k == Kind.ENTITY) {
						String w = ENTITY_WORDS.get(tl);
						if (w != null && parses(arg, w)) {
							push(out, w);
							walk(kid, toks, i + 1, cost + 0.2, out, skips, fills, depth + 1, false);
							pop(out);
						}

						String bn = null; double bc = -1;
						for (String nm : safe_names()) {
							double c = Fz.cost(nm, tok);
							if (c > 0 && (bc < 0 || c < bc)) { bc = c; bn = nm; }
						}
						if (bn != null && bc <= 2.4 && parses(arg, bn)) {
							push(out, bn);
							walk(kid, toks, i + 1, cost + bc, out, skips, fills, depth + 1, false);
							pop(out);
						}
					}
					if (k == Kind.ENUM) enum_try(arg, cands(arg), toks, i, cost, out, skips, fills, depth);
					if (live != null) enum_try(arg, live, toks, i, cost, out, skips, fills, depth);
				}

				if (fills < MAX_FILLS) {
					String f = k == Kind.ENTITY ? "@s" : k == Kind.COORDS3 ? "~ ~ ~" : k == Kind.COORDS2 ? "~ ~" : null;
					if (f != null && parses(arg, f)) {
						push(out, f);

						walk(kid, toks, i, cost + (k == Kind.ENTITY ? FILL_ME : FILL) + 0.1 * i, out, skips, fills + 1, depth + 1, loose);
						pop(out);
					}
				}
			}
		}

		boolean online(String nm) {
			for (String s : safe_names()) if (s.equalsIgnoreCase(nm)) return true;
			return false;
		}

		boolean shadowed(String tok) {
			return disp.getRoot().getChild(Fz.low(tok)) != null;
		}

		boolean has(List<Cand> l, String s) {
			for (Cand c : l) if (c.out.equalsIgnoreCase(s)) return true;
			return false;
		}

		List<Cand> live_cands(ArgumentCommandNode<CommandSource, ?> arg) {
			List<Cand> out = new ArrayList<>();
			try {
				Suggestions sg = arg.listSuggestions(ctx, new SuggestionsBuilder("", 0)).get();
				for (Suggestion s : sg.getList()) out.add(new Cand(s.getText(), s.getText().toLowerCase(Locale.ROOT)));
			} catch (Throwable ignored) {}
			return out;
		}

		void enum_try(ArgumentCommandNode<CommandSource, ?> arg, List<Cand> cands, List<String> toks, int i, double cost, List<String> out, int skips, int fills, int depth) {
			if (cands.isEmpty()) return;
			int n = toks.size();
			boolean is_bool = arg.getType() instanceof ArgumentTypeBool;
			for (int kk = 1; kk <= Math.min(3, n - i); kk++) {
				String q = String.join(" ", toks.subList(i, i + kk));

				if (is_bool && kk == 1) {
					String b = BOOL_WORDS.get(Fz.low(q));
					if (b != null) {
						push(out, b);
						walk(arg, toks, i + 1, cost + 0.1, out, skips, fills, depth + 1, false);
						pop(out);
						continue;
					}
				}

				Object[] memo = top_memo.computeIfAbsent(cands, x -> new HashMap<>()).get(q);
				Cand[] top = memo == null ? new Cand[3] : (Cand[]) memo[0]; double[] tc = memo == null ? new double[]{-1, -1, -1} : (double[]) memo[1];
				if (memo == null) for (Cand cd : cands) {
					double best = -1;
					for (String sf : cd.surf) {
						double c = Fz.cost(sf, q);
						if (c >= 0 && (best < 0 || c < best)) best = c;
					}
					if (best < 0) continue;
					best += 0.002 * cd.out.length();
					for (int t = 0; t < 3; t++) {
						if (tc[t] < 0 || best < tc[t]) {
							for (int u = 2; u > t; u--) { top[u] = top[u - 1]; tc[u] = tc[u - 1]; }
							top[t] = cd; tc[t] = best;
							break;
						}
					}
				}
				if (memo == null) top_memo.get(cands).put(q, new Object[]{top, tc});
				for (int t = 0; t < 3; t++) {
					if (top[t] == null) break;
					push(out, top[t].out);
					walk(arg, toks, i + kk, cost + tc[t] + (kk - 1) * 0.15, out, skips, fills, depth + 1, false);
					pop(out);
				}
			}
		}

		Collection<String> safe_names() {
			if (names != null) return names;
			try {
				Set<String> all = new LinkedHashSet<>();
				Collection<String> c = src.getPlayerUsernames();
				if (c != null) all.addAll(c);
				Collection<String> x = extra_names.get();
				if (x != null) all.addAll(x);
				return names = all;
			} catch (Throwable t) {
				return Collections.emptyList();
			}
		}

		List<Cand> cands(ArgumentCommandNode<CommandSource, ?> arg) {
			List<Cand> hit = cand_cache.get(arg);
			if (hit != null) return hit;
			List<Cand> out;
			ArgumentType<?> t = arg.getType();
			if (t instanceof ArgumentTypeItemStack) out = items();
			else if (t instanceof ArgumentTypeBlock) out = blocks();
			else {
				out = new ArrayList<>();
				try {
					Suggestions sg = arg.listSuggestions(ctx, new SuggestionsBuilder("", 0)).get();
					for (Suggestion s : sg.getList()) out.add(new Cand(shortest(arg, s.getText()), surfaces(s.getText(), null)));
				} catch (Throwable ignored) {}
			}
			cand_cache.put(arg, out);
			return out;
		}

		boolean parses(ArgumentCommandNode<CommandSource, ?> arg, String s) {
			try {
				StringReader r = new StringReader(s);
				arg.getType().parse(r);
				return !r.canRead();
			} catch (Throwable t) {
				return false;
			}
		}
	}

	static String canon(CommandNode<CommandSource> n) {
		String a = Aliases.target_of(n.getName());
		if (a != null) return a;
		CommandNode<CommandSource> r = n.getRedirect();
		if (r instanceof LiteralCommandNode) return ((LiteralCommandNode<CommandSource>) r).getLiteral();
		return n.getName();
	}

	static String shortest(ArgumentCommandNode<CommandSource, ?> arg, String full) {
		String best = full;
		for (String sep : new String[]{":", ".", "/"}) {
			int at = full.indexOf(sep);
			while (at >= 0) {
				String t = full.substring(at + 1);
				if (!t.isEmpty() && t.length() < best.length() && parses_s(arg, t)) best = t;
				at = full.indexOf(sep, at + 1);
			}
		}
		return best;
	}

	static boolean parses_s(ArgumentCommandNode<CommandSource, ?> arg, String s) {
		try {
			StringReader r = new StringReader(s);
			arg.getType().parse(r);
			return !r.canRead();
		} catch (Throwable t) {
			return false;
		}
	}

	static Kind kind(ArgumentCommandNode<CommandSource, ?> arg) {
		ArgumentType<?> t = arg.getType();
		if (t == null) return Kind.FREE;
		if (t instanceof ArgumentTypeEntity) return Kind.ENTITY;
		if (t instanceof ArgumentTypeIntegerCoordinates || t instanceof ArgumentTypeVector3d) return Kind.COORDS3;
		if (t instanceof ArgumentTypeChunkCoordinates) return Kind.COORDS2;
		if (t instanceof ArgumentTypeString) return ((ArgumentTypeString) t).getType() == ArgumentTypeString.StringType.GREEDY_PHRASE ? Kind.GREEDY : Kind.FREE;
		if (t instanceof ArgumentTypeItemStack || t instanceof ArgumentTypeBlock || t instanceof ArgumentTypeBool) return Kind.ENUM;
		if (t.getClass().getName().startsWith("com.mojang.brigadier.arguments.")) return Kind.FREE;

		return Kind.ENUM;
	}

	private static synchronized List<Cand> items() {
		if (item_cands != null) return item_cands;
		List<Cand> l = new ArrayList<>();
		for (Item it : Item.itemsList) {
			if (it == null) continue;
			l.add(new Cand(short_id(it.namespaceID), surfaces(it.namespaceID.toString(), tr(it.getKey()))));
		}
		return item_cands = l;
	}

	private static Set<String> item_words;
	static synchronized Set<String> item_words() {
		if (item_words != null) return item_words;
		Set<String> w = new java.util.HashSet<>();
		for (List<Cand> l : java.util.Arrays.asList(items(), blocks())) for (Cand c : l) for (String sf : c.surf) for (String x : Fz.words(sf)) if (x.length() >= 2) w.add(x);
		return item_words = w;
	}

	private static synchronized List<Cand> blocks() {
		if (block_cands != null) return block_cands;
		List<Cand> l = new ArrayList<>();
		for (Block<?> b : Blocks.blocksList) {
			if (b == null) continue;
			l.add(new Cand(short_id(b.namespaceId()), surfaces(b.namespaceId().toString(), tr(b.getKey()))));
		}
		return block_cands = l;
	}

	static String short_id(NamespaceID id) {
		return "minecraft".equals(id.namespace()) ? id.value() : id.toString();
	}

	private static java.lang.reflect.Field ents;
	private static boolean ents_looked;
	static String tr(String key) {
		try {
			Object lang = I18n.getInstance().getCurrentLanguage();
			if (!ents_looked) {
				ents_looked = true;
				try { ents = net.minecraft.core.lang.Language.class.getDeclaredField("entries"); ents.setAccessible(true); } catch (Throwable t) { ents = null; }
			}
			if (ents != null && lang != null && !((java.util.Properties) ents.get(lang)).containsKey(key + ".name")) return null;
			String s = I18n.getInstance().translateKey(key + ".name");
			if (s != null && !s.isEmpty() && !s.endsWith(".name")) return s;
		} catch (Throwable ignored) {}
		return null;
	}

	static String[] surfaces(String id, String display) {
		Set<String> s = new LinkedHashSet<>();
		String tail = id;
		int c = tail.indexOf(':');
		if (c >= 0) tail = tail.substring(c + 1);
		int sl = tail.lastIndexOf('/');
		if (sl >= 0) tail = tail.substring(sl + 1);
		int dot = tail.lastIndexOf('.');
		if (dot >= 0 && dot < tail.length() - 1) tail = tail.substring(dot + 1);
		s.add(tail.toLowerCase(Locale.ROOT));
		if (display != null) s.add(display.toLowerCase(Locale.ROOT));
		return s.toArray(new String[0]);
	}
}
