package openhouse.mod.beta.client;

public final class Vanilla {
    private Vanilla() { }

    static String[] terrain, items;

    static synchronized String terrain(int slot) { if (terrain == null) terrain = read("terrain"); return at(terrain, slot); }
    static synchronized String items(int slot) { if (items == null) items = read("items"); return at(items, slot); }

    static java.util.Map<String, Integer> back;
    static synchronized int slot_of(String icon) {
        if (back == null) { back = new java.util.HashMap<>(); for (int i = 255; i >= 0; i--) if (terrain(i) != null) back.put(terrain(i), i); }
        return back.getOrDefault(icon, -1);
    }

    public static String item_icon(int slot) { String k = openhouse.mod.beta.ml.ModLoader.ITEMS.get(slot); return k != null ? k : items(slot); }

    static String at(String[] t, int slot) { return slot >= 0 && slot < 256 ? t[slot] : null; }

    static String[] read(String name) {
        String[] t = new String[256];
        try (java.io.InputStream in = Vanilla.class.getResourceAsStream("/openhouse/beta/" + name + ".txt")) {
            if (in != null) for (String l : new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8).split("\n")) {
                String[] s = l.trim().split(" ");
                if (s.length == 2) { int i = Integer.parseInt(s[0]); if (i >= 0 && i < 256) t[i] = s[1]; }
            }
        } catch (Exception ignored) { }
        return t;
    }

    static final java.util.Map<String, String> MOB = new java.util.HashMap<>();
    static {
        MOB.put("char", "char/steve"); MOB.put("spider_eyes", "spider/eyes/0"); MOB.put("sheep_fur", "sheep/fur/0");
        MOB.put("pigzombie", "zombie_pig/0"); MOB.put("wolf_tame", "wolf_tame/0"); MOB.put("wolf_angry", "wolf_angry/0");
        MOB.put("saddle", "pig/saddle"); MOB.put("ghast_fire", "ghast_fire/0");
    }
    static final java.util.Map<String, String> tex = new java.util.concurrent.ConcurrentHashMap<>();
    public static String entity_tex(String p) {
        if (p == null) return null;
        return tex.computeIfAbsent(p, k -> {
            if (Vanilla.class.getResource(k) != null) return k;
            if (!k.startsWith("/mob/")) return k;
            String n = k.substring(5, k.length() - 4);
            String base = "/assets/minecraft/textures/entity/";
            for (String c : new String[]{ MOB.get(n), n + "/0", n }) {
                if (c != null && Vanilla.class.getResource(base + c + ".png") != null) return base + c + ".png";
            }
            return k;
        });
    }

    static final java.util.Map<String, String> OTHER = new java.util.HashMap<>();
    static {
        for (String n : new String[]{ "arrows", "boat", "cart", "door", "sign" }) OTHER.put("/item/" + n, "entity/" + n);
        OTHER.put("/gui/container", "gui/container/container"); OTHER.put("/gui/crafting", "gui/container/crafting");
        OTHER.put("/gui/furnace", "gui/container/furnace"); OTHER.put("/gui/inventory", "gui/container/inventory"); OTHER.put("/gui/trap", "gui/container/dispenser");
        OTHER.put("/misc/water", "misc/water"); OTHER.put("%blur%/misc/shadow", "misc/shadow");
    }

    static final java.util.Map<String, String> where = new java.util.concurrent.ConcurrentHashMap<>();
    static String any_tex(String p) {
        String k = where.get(p);
        if (k == null) where.put(p, k = find_tex(p));
        return k;
    }
    private static String find_tex(String p) {
        String k = entity_tex(p), base = "/assets/minecraft/textures/";
        if (!p.endsWith(".png")) return k;
        String n = p.substring(0, p.length() - 4);

        if (n.startsWith("/gui/") && OTHER.get(n) != null) return base + OTHER.get(n) + ".png";
        if (Vanilla.class.getResource(k) != null) return k;
        for (String c : new String[]{ OTHER.get(n), n.startsWith("/") ? n.substring(1) : n }) {
            if (c != null && Vanilla.class.getResource(base + c + ".png") != null) return base + c + ".png";
        }
        return k;
    }
}
