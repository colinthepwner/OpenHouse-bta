package openhouse.mod.cmds.fuzz;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

public final class ServerRoots {
	private ServerRoots() {}

	private static volatile Set<String> names = Collections.emptySet();

	public static void set(Set<String> s) { names = Collections.unmodifiableSet(new HashSet<>(s)); }
	public static void clear() { names = Collections.emptySet(); }
	public static boolean has(String s) { return names.contains(s) || all.contains(s); }
	public static boolean heard() { return !names.isEmpty(); }

	private static volatile Set<String> all = Collections.emptySet();
	public static void clear_all() { all = Collections.emptySet(); level = -1; }

	private static volatile int level = -1;
	public static int level() { return level; }
	public static void got(byte[] d) {
		try {
			int n = (d[1] & 0xFF) << 8 | d[2] & 0xFF, o = 3;
			Set<String> s = new HashSet<>();
			for (int i = 0; i < n; i++) { int ln = d[o++] & 0xFF; s.add(new String(d, o, ln, java.nio.charset.StandardCharsets.UTF_8).toLowerCase(java.util.Locale.ROOT)); o += ln; }
			all = Collections.unmodifiableSet(s);
			level = o < d.length ? d[o] : -1;
		} catch (RuntimeException ignored) { }
	}

	public static String best(String tok) {
		String bn = null; double bc = -1;
		for (String n : names) {
			double c = Fz.cost(n, tok);
			if (c >= 0 && (bc < 0 || c < bc)) { bc = c; bn = n; }
		}
		return bc >= 0 && bc <= 2.4 ? bn : null;
	}
}
