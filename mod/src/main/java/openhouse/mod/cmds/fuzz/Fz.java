package openhouse.mod.cmds.fuzz;

import java.util.Locale;

public final class Fz {
	private Fz() {}

	public static String low(String s) { return s == null ? "" : s.toLowerCase(Locale.ROOT).trim(); }
	public static String squish(String s) { return low(s).replaceAll("[^a-z0-9]", ""); }
	public static String[] words(String s) { return low(s).split("[^a-z0-9]+"); }

	public static double cost(String name, String tok) {
		String n = low(name), t = low(tok);
		if (n.isEmpty() || t.isEmpty()) return -1;
		if (n.equals(t)) return 0;
		String ns = squish(n), ts = squish(t);
		if (ts.isEmpty() || ns.isEmpty()) return -1;
		if (ns.equals(ts)) return 0.05;

		if (t.indexOf(' ') > 0) {
			String[] qw = words(t), nw = words(n);
			java.util.Set<String> have = new java.util.HashSet<>(java.util.Arrays.asList(nw));
			boolean all = qw.length > 1;
			for (String w : qw) if (!w.isEmpty() && !have.contains(w)) { all = false; break; }
			if (all) return 0.15 + 0.1 * Math.max(0, nw.length - qw.length);
		}
		double best = -1;
		if (ns.startsWith(ts)) best = 0.3 + 0.7 * (1.0 - (double) ts.length() / ns.length());

		if (ts.length() == 1) return best;

		if (best < 0 && missing(ns, ts) > Math.max(2, 1 + ts.length() / 5)) return -1;

		if (ns.charAt(0) == ts.charAt(0)) {
			String sk = cons(ns);
			if (sk.equals(ts)) best = min(best, 0.9);
			else if (ts.length() >= 2 && sk.startsWith(ts)) best = min(best, 1.0 + 0.3 * (1.0 - (double) ts.length() / sk.length()));
		}

		String[] ws = words(n);
		for (int i = 1; i < ws.length; i++) {

			if (!ws[i].isEmpty() && ws[i].startsWith(ts)) best = min(best, 0.7 + 0.6 * (1.0 - (double) ts.length() / ws[i].length()));
		}
		if (ns.charAt(0) == ts.charAt(0) && subseq(ns, ts)) best = min(best, 1.0 + 0.8 * (1.0 - (double) ts.length() / ns.length()));
		if (ws.length > 1) {
			int miss = abbrev(ws, ts);
			if (miss >= 0) best = min(best, 1.3 + miss * 0.6);
		}
		if (ts.length() >= 3 && ns.contains(ts)) best = min(best, 1.5 + 0.3 * (1.0 - (double) ts.length() / ns.length()));
		if (best >= 0 && best < 1.3) return best;

		if (ts.length() >= 3) {
			int lim = ts.length() >= 7 ? 2 : 1;
			double sh = ts.length() == 3 ? 0.4 : 0;
			int d = dl(ts, ns);

			if (d <= lim) best = min(best, 1.3 + sh + d * 0.5 + (ns.charAt(0) != ts.charAt(0) ? 0.1 : 0));
			if (ns.length() > ts.length()) {
				int dp = dl(ts, ns.substring(0, ts.length()));
				if (dp <= lim) best = min(best, 1.6 + sh + dp * 0.5);

				if (ns.length() > ts.length() + 1) {
					int dp2 = dl(ts, ns.substring(0, ts.length() + 1));
					if (dp2 <= lim) best = min(best, 1.6 + sh + dp2 * 0.5);
				}
				int dp3 = dl(ts, ns.substring(0, ts.length() - 1));
				if (dp3 <= lim) best = min(best, 1.6 + sh + dp3 * 0.5);
			}
		}

		if (ts.length() >= 3) {
			String a = skel(ts), b = skel(ns);
			if (a.length() >= 2 && a.equals(b)) best = min(best, 1.8);
			else if (a.length() >= 3 && b.startsWith(a)) best = min(best, 2.1);
		}

		if (ts.length() >= 4 && ts.length() == ns.length() && same_bag(ts, ns)) best = min(best, 3.0);
		return best;
	}

	static String skel(String s) {
		String t = s.replace("ght", "t").replace("ph", "f").replace("ck", "k").replace("qu", "kw").replace("x", "ks")
			.replace("c", "k").replace("z", "s").replace("y", "i");
		StringBuilder b = new StringBuilder();
		for (int i = 0; i < t.length(); i++) {
			char c = t.charAt(i);
			if (i > 0 && "aeiouh".indexOf(c) >= 0) continue;
			if (b.length() > 0 && b.charAt(b.length() - 1) == c) continue;
			b.append(c);
		}
		return b.toString();
	}

	private static double min(double a, double b) { return a < 0 ? b : Math.min(a, b); }

	static String cons(String s) {
		StringBuilder b = new StringBuilder();
		for (int i = 0; i < s.length(); i++) {
			char c = s.charAt(i);
			if (i > 0 && "aeiou".indexOf(c) >= 0) continue;
			if (b.length() > 0 && b.charAt(b.length() - 1) == c) continue;
			b.append(c);
		}
		return b.toString();
	}

	static int missing(String n, String q) {
		long have = 0;
		for (int i = 0; i < n.length(); i++) have |= 1L << (n.charAt(i) & 63);
		long miss = 0;
		for (int i = 0; i < q.length(); i++) { long b = 1L << (q.charAt(i) & 63); if ((have & b) == 0) miss |= b; }
		return Long.bitCount(miss);
	}

	static boolean subseq(String n, String q) {
		int i = 0;
		for (int j = 0; j < n.length() && i < q.length(); j++) if (n.charAt(j) == q.charAt(i)) i++;
		return i == q.length();
	}

	static boolean same_bag(String a, String b) {
		int[] c = new int[128];
		for (int i = 0; i < a.length(); i++) c[a.charAt(i) & 127]++;
		for (int i = 0; i < b.length(); i++) c[b.charAt(i) & 127]--;
		for (int v : c) if (v != 0) return false;
		return true;
	}

	static int dl(String a, String b) {
		int n = a.length(), m = b.length();
		int[][] d = new int[n + 1][m + 1];
		for (int i = 0; i <= n; i++) d[i][0] = i;
		for (int j = 0; j <= m; j++) d[0][j] = j;
		for (int i = 1; i <= n; i++) for (int j = 1; j <= m; j++) {
			int c = a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1;
			int v = Math.min(Math.min(d[i - 1][j] + 1, d[i][j - 1] + 1), d[i - 1][j - 1] + c);
			if (i > 1 && j > 1 && a.charAt(i - 1) == b.charAt(j - 2) && a.charAt(i - 2) == b.charAt(j - 1)) v = Math.min(v, d[i - 2][j - 2] + 1);
			d[i][j] = v;
		}
		return d[n][m];
	}

	static int abbrev(String[] toks, String q) {
		if (q.length() < 2) return -1;
		int n = Math.min(toks.length, 8);
		Integer[][] memo = new Integer[q.length() + 1][1 << n];
		int miss = dfs(q, 0, 0, toks, n, memo);
		if (miss > 1 + q.length() / 5) return -1;
		if ((q.length() - miss) * 2 < q.length()) return -1;
		return miss;
	}

	private static int dfs(String q, int pos, int used, String[] toks, int n, Integer[][] memo) {
		if (pos == q.length()) return 0;
		Integer hit = memo[pos][used];
		if (hit != null) return hit;
		int best = 1 + dfs(q, pos + 1, used, toks, n, memo);
		char c = q.charAt(pos);
		for (int t = 0; t < n; t++) {
			if ((used & (1 << t)) != 0) continue;
			String tok = toks[t];
			if (tok.isEmpty() || tok.charAt(0) != c) continue;
			int len = 0, tp = 0;
			for (int qi = pos; qi < q.length(); qi++) {
				int f = tok.indexOf(q.charAt(qi), tp);
				if (f < 0) break;
				tp = f + 1;
				len++;
				int r = dfs(q, pos + len, used | (1 << t), toks, n, memo);
				if (r < best) best = r;
			}
		}
		memo[pos][used] = best;
		return best;
	}
}
