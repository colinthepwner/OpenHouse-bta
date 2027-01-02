package openhouse.mod.beta;

import net.minecraft.core.block.Block;
import net.minecraft.core.block.Blocks;
import net.minecraft.core.item.Item;

import java.io.File;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Properties;

public final class Beta {

    private static final String HUES = "fbd9ea187b53e640";
    public static String hues(String s) {
        if (s == null || s.indexOf('\u00a7') < 0) return s;
        char[] c = s.toCharArray();
        for (int i = 1; i < c.length; i++) if (c[i - 1] == '\u00a7') { int n = "0123456789abcdef".indexOf(Character.toLowerCase(c[i])); if (n >= 0) c[i] = HUES.charAt(n); }
        return new String(c);
    }
    private Beta() { }

    @SuppressWarnings({ "unchecked", "rawtypes" })
    public static Object[] array(Object[] a, Class c) { return a == null || c.isInstance(a) ? a : java.util.Arrays.copyOf(a, a.length, (Class<? extends Object[]>) c); }

    public static final String HERE = Beta.class.getPackageName(), GAME = HERE + ".game.";
    public static final int NB = 256, NI = 32000;

    static final int[] b2t = new int[NB];
    static final int[][] split = new int[NB][];
    static final int[] t2b = new int[Blocks.blocksList.length];
    static final byte[] t2b_rule = new byte[Blocks.blocksList.length];
    static final int[] i2t = new int[NI + 256];
    static final int[] t2i = new int[Item.itemsList.length];
    static final int R_KEEP = -1, R_KEEP7 = -2, R_STAIRS = -3, R_DOOR = -4, R_DOOR_TOP = -5, R_LEVER = -6, R_PLATE = -7;

    public static String mod = "beta";

    static {
        java.util.Arrays.fill(b2t, -1);
        java.util.Arrays.fill(t2b, -1);
        java.util.Arrays.fill(i2t, -1);
        java.util.Arrays.fill(t2i, -1);
        b2t[0] = 0; t2b[0] = 0;
        try (InputStream in = Beta.class.getResourceAsStream("/openhouse/beta/ids.txt")) {
            if (in != null) for (String l : new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\n")) {
                String[] s = l.trim().split(" ");
                if (s.length < 3) continue;
                int a = Integer.parseInt(s[1]), b = Integer.parseInt(s[2]);
                switch (s[0]) {
                    case "B": if (a < NB && b2t[a] < 0) b2t[a] = b; break;
                    case "R": {
                        if (a >= t2b.length) break;
                        t2b[a] = b;
                        int r = rule(s[3]);
                        t2b_rule[a] = (byte) r;

                        if (r > 0 && b < NB && b2t[b] != a) {
                            if (split[b] == null) { split[b] = new int[16]; java.util.Arrays.fill(split[b], -1); }
                            if (split[b][r] < 0) split[b][r] = a;
                        }
                        break;
                    }
                    case "I": if (a < i2t.length) { i2t[a] = b; if (b < t2i.length && t2i[b] < 0) t2i[b] = a; } break;
                }
            }
        } catch (Exception e) { log("no id table: " + e); }

        for (int b = 0; b < NB; b++) if (split[b] != null && split[b][0] < 0) split[b][0] = b2t[b];

        for (int a = t2b.length - 1; a > 0; a--) {
            if (t2b_rule[a] != R_DOOR_TOP || t2b[a] <= 0) continue;
            int b = t2b[a];
            if (split[b] == null) { split[b] = new int[16]; java.util.Arrays.fill(split[b], -1); split[b][0] = b2t[b]; }
            java.util.Arrays.fill(split[b], 8, 16, a);
        }
    }

    static int rule(String s) {
        switch (s) {
            case "k": return R_KEEP;
            case "k7": return R_KEEP7;
            case "s": return R_STAIRS;
            case "d": return R_DOOR;
            case "t": return R_DOOR_TOP;
            case "l": return R_LEVER;
            case "p": return R_PLATE;
            default: return Integer.parseInt(s);
        }
    }

    static final boolean SERVER = net.fabricmc.loader.api.FabricLoader.getInstance().getEnvironmentType() == net.fabricmc.api.EnvType.SERVER;

    public static boolean server() { return SERVER; }
    public static void log(String s) { System.out.println("[RUBE beta] " + s); }

    static final java.util.Map<String, String> SOUNDS = new java.util.concurrent.ConcurrentHashMap<>();
    static final java.util.regex.Pattern SKEY = java.util.regex.Pattern.compile("\"([^\"]+)\"\\s*:\\s*\\{");
    public static void sounds_of(String id, ClassLoader cl) {
        String ns = openhouse.vt.BetaTex.ns(id);
        try (java.io.InputStream in = (cl != null ? cl : Beta.class.getClassLoader()).getResourceAsStream("assets/" + ns + "/sounds/sounds.json")) {
            if (in == null) return;
            java.util.regex.Matcher m = SKEY.matcher(new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8));
            while (m.find()) if (m.group(1).equals("beta_music")) MUSIC.put(ns, id); else SOUNDS.putIfAbsent(m.group(1), ns + ":" + m.group(1));

            if (net.minecraft.core.data.registry.Registries.NAMESPACES.getItem(ns) == null) net.minecraft.core.data.registry.Registries.NAMESPACES.register(ns, ns);
        } catch (Throwable t) { log("sounds of " + id + ": " + t); }
    }
    public static java.util.List<String> music() {
        java.util.List<String> l = new java.util.ArrayList<>();
        for (java.util.Map.Entry<String, String> e : MUSIC.entrySet()) l.add(e.getKey() + ":beta_music");
        return l;
    }
    private static final java.util.Map<String, String> MUSIC = new java.util.concurrent.ConcurrentHashMap<>();
    public static String sound(String name) {
        if (name == null || SOUNDS.isEmpty() || name.indexOf(':') >= 0) return name;
        String s = SOUNDS.get(name);

        if (s == null) s = SOUNDS.get(name.toLowerCase(java.util.Locale.ROOT));
        return s == null ? name : s;
    }
    static final java.util.Set<String> once = java.util.concurrent.ConcurrentHashMap.newKeySet();

    public static void log_once(String s) { if (once.size() < 500 && once.add(s)) log(s); }

    public static int to_bta(int id, int meta) {
        if (id <= 0) return 0;
        if (id >= NB) return id < t2b.length ? id : 0;
        int[] sp = split[id];
        if (sp != null && meta >= 0 && meta < 16 && sp[meta] >= 0) return sp[meta];
        return Math.max(b2t[id], 0);
    }

    public static int to_bta_meta(int id, int meta) {
        if (id == 69) return (meta & 7) | (meta & 8) << 1;
        if (id > 0 && id < NB && meta >= 8 && meta < 16 && split[id] != null && split[id][meta] >= 0 && t2b_rule[split[id][meta]] == R_DOOR_TOP) return meta & 7;
        if (id > 0 && id < NB && split[id] != null && meta >= 0 && meta < 16 && split[id][meta] >= 0 && split[id][meta] != b2t[id]) return 0;
        return meta;
    }

    static int seen(int r) { return r == R_PLATE ? 1 : r == R_STAIRS ? 3 : r == R_KEEP7 || r == R_DOOR || r == R_DOOR_TOP ? 7 : r == R_LEVER ? 31 : -1; }
    static boolean foreign(int bta) { return bta > 0 && bta < t2b.length && t2b[bta] < 0; }
    static int rule_of(int bta) { return bta > 0 && bta < t2b_rule.length ? t2b_rule[bta] : R_KEEP; }
    public static int hung(int bta, int b, int meta, int was) {
        int r = rule_of(bta), on = seen(r);
        return foreign(bta) || r >= 0 && meta == r ? was : to_bta_meta(b, meta) & on | was & ~on;
    }

    public static int turned(int bta, int b, int meta, int was) {
        int nt = to_bta(b, meta), m = to_beta_meta(bta, was);
        return nt <= 0 || foreign(bta) || meta == m || rule_of(bta) < 0 && nt == to_bta(b, m) ? bta : nt;
    }

    public static int to_beta(int id) {
        if (id <= 0) return 0;
        int b = id < t2b.length ? t2b[id] : -1;
        return b >= 0 ? b : 1;
    }
    public static int to_beta_meta(int id, int meta) {
        int r = id > 0 && id < t2b_rule.length ? t2b_rule[id] : R_KEEP;
        if (id > 0 && id < t2b.length && t2b[id] < 0) return 0;
        switch (r) {
            case R_KEEP: return meta;
            case R_KEEP7: return meta & 7;
            case R_STAIRS: return meta & 3;
            case R_DOOR: return meta & 7;
            case R_DOOR_TOP: return (meta & 7) | 8;

            case R_LEVER: return ((meta & 15) > 6 ? (meta & 15) - 2 : meta & 7) | (meta & 16) >> 1;
            case R_PLATE: return meta & 1;
            default: return r;
        }
    }

    public static int item_to_bta(int id) {
        if (id < NB) return to_bta(id, 0);
        return id < i2t.length && i2t[id] >= 0 ? i2t[id] : 0;
    }
    public static int item_to_beta(int id) {
        if (id < Blocks.blocksList.length && Blocks.blocksList[id] != null && id < t2b.length) return to_beta(id);
        return id < t2i.length && t2i[id] >= 0 ? t2i[id] : id;
    }

    static Properties ids;
    static File ids_file;

    static synchronized Properties ids() {
        if (ids != null) return ids;
        ids = new Properties();
        ids_file = new File(net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().toFile(), "openhouse-beta-ids.properties");
        if (ids_file.isFile()) try (InputStream in = Files.newInputStream(ids_file.toPath())) { ids.load(in); } catch (Exception ignored) { }
        return ids;
    }

    static synchronized void save() {
        try (java.io.OutputStream o = Files.newOutputStream(ids_file.toPath())) {
            ids.store(o, "beta mods' blocks/items -> this game's numbers. keep it: worlds remember these");
        } catch (Exception e) { log("couldn't save " + ids_file + ": " + e); }
    }

    public static synchronized int bta_id(String kind, String key, int lo, int hi, boolean[] taken) {
        Properties p = ids();
        String k = kind + "." + key, v = p.getProperty(k);
        if (v != null) {
            try {
                int n = Integer.parseInt(v.trim());
                if (n >= lo && n < hi && !taken[n]) return n;
                log(key + " had " + kind + " id " + n + ", something else has it now: moving it");
            } catch (NumberFormatException ignored) { }
        }
        java.util.Set<String> used = new java.util.HashSet<>();
        for (String name : p.stringPropertyNames()) if (name.startsWith(kind + ".") && !name.equals(k)) used.add(p.getProperty(name).trim());

        for (int i = 0, at = Math.floorMod(k.hashCode(), hi - lo); i < hi - lo; i++) {
            int n = lo + (at + i) % (hi - lo);
            if (taken[n] || used.contains(Integer.toString(n))) continue;
            p.setProperty(k, Integer.toString(n));
            save();
            return n;
        }
        throw new IllegalStateException("no free " + kind + " id left for " + key);
    }

    public static final java.util.Map<String, Integer> GAPS = new java.util.concurrent.ConcurrentHashMap<>();
    public static void gap(String what) {
        if (GAPS.merge(what, 1, Integer::sum) == 1) log("not there yet: " + what + " (" + mod + ")");
    }

    public static void own_block(int beta, int bta) {
        if (beta > 0 && beta < NB) { b2t[beta] = bta; split[beta] = null; }
        if (bta < t2b.length) { t2b[bta] = beta; t2b_rule[bta] = R_KEEP; }
    }
    public static void own_item(int beta, int bta) {
        if (beta >= 0 && beta < i2t.length) i2t[beta] = bta;
        if (bta < t2i.length) t2i[bta] = beta;
    }

    public static boolean overrides(Object o, Class<?> top, String name, Class<?>... args) {
        try { return o.getClass().getMethod(name, args).getDeclaringClass() != top; } catch (NoSuchMethodException | LinkageError e) { return false; }
    }

    static final java.util.Map<String, Integer> moved = new java.util.HashMap<>();
    public static synchronized int next_to(int id, java.util.function.IntPredicate free) {
        Integer lo = moved.get(mod + (id - 1)), hi = moved.get(mod + (id + 1));
        int n = 0;
        if (lo != null && lo + 1 < NB && free.test(lo + 1)) n = lo + 1;
        else if (hi != null && hi > 1 && free.test(hi - 1)) n = hi - 1;
        for (int room = 4; n == 0 && room > 0; room--) for (int i = NB - room; n == 0 && i > 0; i--) {
            int k = 0;
            while (k < room && free.test(i + k)) k++;
            if (k == room) n = i;
        }
        if (n > 0) moved.put(mod + id, n);
        return n;
    }

    public static synchronized int moved_id(String key, int id, java.util.function.IntPredicate free) {
        Properties p = ids();
        String k = "moved." + key, v = p.getProperty(k);
        if (v != null) try {
            int n = Integer.parseInt(v.trim());
            if (n > 0 && n < NB && free.test(n)) { moved.put(mod + id, n); return n; }
        } catch (NumberFormatException ignored) { }
        java.util.Set<String> used = new java.util.HashSet<>();
        for (String o : p.stringPropertyNames()) if (o.startsWith("moved.") && !o.equals(k)) used.add(p.getProperty(o).trim());
        int n = next_to(id, i -> free.test(i) && !used.contains(Integer.toString(i)));
        if (n == 0) n = next_to(id, free);
        if (n > 0) { p.setProperty(k, Integer.toString(n)); save(); }
        return n;
    }

    public static boolean beta_block_free(int id) { return id > 0 && id < NB && b2t[id] < 0; }

    static boolean item_num_free(int n) { return n >= 256 && n < NI && i2t[n] < 0 && (n >= t2i.length || Item.itemsList[n] == null || t2i[n] >= 0); }
    public static synchronized int moved_item(String key) {
        Properties p = ids();
        String k = "moved.item." + key, v = p.getProperty(k);
        if (v != null) try {
            int n = Integer.parseInt(v.trim());
            if (item_num_free(n)) return n;
        } catch (NumberFormatException ignored) { }
        java.util.Set<String> used = new java.util.HashSet<>();
        for (String o : p.stringPropertyNames()) if (o.startsWith("moved.item.") && !o.equals(k)) used.add(p.getProperty(o).trim());
        int lo = 28000, at = Math.floorMod(k.hashCode(), NI - lo);
        for (int i = 0; i < NI - 256; i++) {
            int n = i < NI - lo ? lo + (at + i) % (NI - lo) : NI - 1 - i;
            if (!item_num_free(n) || used.contains(Integer.toString(n))) continue;
            p.setProperty(k, Integer.toString(n)); save();
            return n;
        }
        return 0;
    }

    public static Block<?> bta_block(int id) { return id > 0 && id < Blocks.blocksList.length ? Blocks.blocksList[id] : null; }
}
