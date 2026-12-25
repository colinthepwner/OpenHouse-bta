package openhouse.mod;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.fabricmc.loader.api.metadata.CustomValue;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.lang.I18n;

public final class Patches {
    private Patches() { }

    static final String FILE = "META-INF/legacybridge-patch.json";
    static final int MAX = 256, MAX_JSON = 512 * 1024;

    static final class Rule {
        String kind, cls, slug, name;
        int meta = -1;
        Map<String, String> desc = new HashMap<>(), tips = new HashMap<>();

        int score(String k, Set<String> classes, Set<String> slugs, String nm, int data) {
            if (!kind.equals(k) || cls != null && !classes.contains(cls) || slug != null && !slugs.contains(slug)) return -1;
            if (name != null && !norm(name).equals(nm)) return -1;
            if (meta >= 0 && meta != data) return -1;
            return (meta >= 0 ? 8 : 0) + (name != null ? 4 : 0) + (slug != null ? 2 : 0) + (cls != null ? 1 : 0);
        }
    }

    static volatile Map<String, List<Rule>> by_mod;
    static final ConcurrentHashMap<String, Set<String>> alias = new ConcurrentHashMap<>();
    static final ConcurrentHashMap<String, String> had = new ConcurrentHashMap<>();

    static Map<String, List<Rule>> rules() {
        Map<String, List<Rule>> r = by_mod;
        if (r != null) return r;
        synchronized (Patches.class) {
            if (by_mod != null) return by_mod;
            r = new HashMap<>();
            try { read(new File(FabricLoader.getInstance().getGameDir().toFile(), "patches"), r); }
            catch (Throwable t) { OpenHouseMod.LOG.warn("patch packs: {}", t.toString()); }
            return by_mod = r;
        }
    }

    static void read(File dir, Map<String, List<Rule>> into) {
        File[] fs = dir.listFiles((d, n) -> n.toLowerCase(Locale.ROOT).endsWith(".jar"));
        if (fs == null) return;
        Arrays.sort(fs);
        int n = 0;
        for (File f : fs) {
            if (n++ >= MAX) break;
            try (ZipFile z = new ZipFile(f)) {
                ZipEntry e = z.getEntry(FILE);
                if (e == null || e.getSize() > MAX_JSON) continue;
                JsonObject o;
                try (InputStream in = z.getInputStream(e)) { o = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject(); }
                if (!o.has("target") || !o.has("content") || o.has("format") && o.get("format").getAsInt() != 1) continue;
                String target = o.get("target").getAsString().toLowerCase(Locale.ROOT);
                List<Rule> l = into.computeIfAbsent(target, k -> new ArrayList<>());
                List<Rule> mine = new ArrayList<>();
                for (JsonElement x : o.getAsJsonArray("content")) { Rule r = rule(x.getAsJsonObject()); if (r != null) mine.add(r); }
                l.addAll(0, mine);
                OpenHouseMod.LOG.info("patch pack {}: {} entries for {}", f.getName(), mine.size(), target);
            } catch (Exception x) { OpenHouseMod.LOG.warn("patch pack {} can't be read: {}", f.getName(), x.toString()); }
        }
    }

    static Rule rule(JsonObject o) {
        Rule r = new Rule();
        r.kind = str(o, "kind");
        if (!"item".equals(r.kind) && !"block".equals(r.kind)) return null;
        r.cls = str(o, "class"); r.slug = str(o, "slug"); r.name = str(o, "name");
        if (r.cls != null) r.cls = r.cls.substring(r.cls.lastIndexOf('.') + 1);
        if (o.has("meta")) r.meta = o.get("meta").getAsInt();
        if (o.has("descriptions")) for (Map.Entry<String, JsonElement> e : o.getAsJsonObject("descriptions").entrySet()) r.desc.put(loc(e.getKey()), e.getValue().getAsString());
        if (o.has("tooltips")) for (Map.Entry<String, JsonElement> e : o.getAsJsonObject("tooltips").entrySet()) {
            StringBuilder b = new StringBuilder();
            JsonElement v = e.getValue();
            if (v.isJsonArray()) for (JsonElement t : (JsonArray) v) { if (b.length() > 0) b.append('\n'); b.append(t.getAsString()); }
            else b.append(v.getAsString());
            r.tips.put(loc(e.getKey()), b.toString());
        }
        return r.desc.isEmpty() && r.tips.isEmpty() ? null : r;
    }
    static String str(JsonObject o, String k) { return o.has(k) && o.get(k).isJsonPrimitive() ? o.get(k).getAsString() : null; }
    static String loc(String s) { return s.toLowerCase(Locale.ROOT).replace('-', '_'); }
    static String norm(String s) { return s == null ? "" : s.replace("\u00c2", "").replaceAll("\u00a7[0-9a-fk-orA-FK-OR]", "").replace('\u00a0', ' ').trim().toLowerCase(Locale.ROOT); }
    static String text(Map<String, String> m, String lang) {
        String t = m.get(lang);
        if (t == null && lang.contains("_")) t = m.get(lang.substring(0, lang.indexOf('_')));
        if (t == null) t = m.get("en_us");
        return t != null ? t : m.get("en");
    }

    static String slug(String s) {
        StringBuilder b = new StringBuilder();
        boolean gap = true;
        for (char c : s.toCharArray()) {
            if (c >= 'a' && c <= 'z' || c >= '0' && c <= '9') { b.append(c); gap = false; }
            else if (c >= 'A' && c <= 'Z') { if (!gap) b.append('_'); b.append(Character.toLowerCase(c)); gap = false; }
            else { if (!gap && b.length() > 0) b.append('_'); gap = true; }
        }
        String r = b.toString();
        while (r.endsWith("_")) r = r.substring(0, r.length() - 1);
        return r.isEmpty() ? "content" : r;
    }

    static Set<String> names(String ns) {
        return alias.computeIfAbsent(ns, k -> {
            Set<String> s = new HashSet<>();
            s.add(k);
            if (k.startsWith("beta_")) s.add(k.substring(5));
            try {
                ModContainer m = FabricLoader.getInstance().getModContainer(k).orElse(null);
                CustomValue v = m == null ? null : m.getMetadata().getCustomValue("rubeb");
                CustomValue l = v == null || v.getType() != CustomValue.CvType.OBJECT ? null : v.getAsObject().get("mods");
                if (l != null && l.getType() == CustomValue.CvType.ARRAY) for (CustomValue c : l.getAsArray()) {
                    String n = c.getAsString();
                    n = n.substring(n.lastIndexOf('.') + 1);
                    if (n.startsWith("mod_") && n.length() > 5) s.add(n.substring(4).replaceAll("[^A-Za-z0-9_]", "").toLowerCase(Locale.ROOT));
                }
            } catch (Throwable ignored) { }
            return s;
        });
    }

    static void give(File game, File server) {
        File[] fs = new File(game, "patches").listFiles((d, n) -> n.toLowerCase(Locale.ROOT).endsWith(".jar"));
        if (fs == null || fs.length == 0) return;
        File to = new File(server, "patches");
        int n = 0;
        try {
            java.nio.file.Files.createDirectories(to.toPath());
            for (File f : fs) {
                File t = new File(to, f.getName());
                if (n >= MAX || t.exists() || !f.isFile()) continue;
                java.nio.file.Files.copy(f.toPath(), t.toPath());
                n++;
            }
        } catch (Exception e) { OpenHouseMod.LOG.warn("patch packs for the server: {}", e.toString()); }
        if (n > 0) OpenHouseMod.LOG.info("gave the server {} patch pack{}", n, n == 1 ? "" : "s");
    }

    public static String desc(ItemStack s) {
        try {
            Map<String, List<Rule>> all = rules();
            if (all.isEmpty()) return "";
            String key = s.getItemKey(), hk = key + "|" + s.getMetadata();
            String d = had.get(hk);
            if (d != null) return d;
            String ns;
            try { ns = s.getItem().namespaceID.namespace(); } catch (Throwable t) { String[] k = key.split("\\."); ns = k.length > 2 ? k[1] : ""; }
            I18n l = I18n.getInstance();
            String lang = loc(l.getCurrentLanguage().getId()), nm = norm(l.translateKey(key + ".name"));
            Set<String> classes = new HashSet<>(), slugs = new HashSet<>(Arrays.asList(slug(l.translateKey(key + ".name")), slug(l.translateKey(key + ".name")) + "_" + s.itemID));
            walk(s.getItem(), classes);
            Object b = ItemDesc.get(s.getItem(), "getBlock", "block");
            if (b != null) { walk(b, classes); Object lg = ItemDesc.get(b, "getLogic", "logic"); if (lg != null) walk(lg, classes); }
            String desc = null, tips = null;

            String[] kinds = b != null || key.startsWith("tile.") || key.startsWith("item.tile.") ? new String[] { "block", "item" } : new String[] { "item" };
            got: for (String id : names(ns)) for (String kind : kinds) {
                int bd = -1, bt = -1;
                for (Rule r : all.getOrDefault(id, List.of())) {
                    int sc = r.score(kind, classes, slugs, nm, s.getMetadata());
                    if (sc < 0) continue;
                    String t = text(r.desc, lang);
                    if (t != null && sc > bd) { desc = t; bd = sc; }
                    t = text(r.tips, lang);
                    if (t != null && sc > bt) { tips = t; bt = sc; }
                }
                if (desc != null || tips != null) break got;
            }
            d = desc == null ? tips == null ? "" : tips : tips == null ? desc : desc + "\n" + tips;
            had.put(hk, d);
            return d;
        } catch (Throwable t) { return ""; }
    }
    static void walk(Object o, Set<String> into) { for (Class<?> c = o.getClass(); c != null && c != Object.class; c = c.getSuperclass()) into.add(c.getSimpleName()); }
}
