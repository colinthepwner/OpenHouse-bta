package openhouse.mod;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public final class LangGuess {
    private LangGuess() { }

    static final Set<String> KINDS = new HashSet<>(Arrays.asList("tile", "item", "block", "entity", "gui", "container", "biome", "options",
            "key", "stat", "achievement", "enchantment", "potion", "effect", "itemgroup", "creativetab", "category", "tooltip", "death", "command",
            "sound", "subtitles", "world", "worldtype", "gamerule", "mob", "painting", "flag", "armor"));
    static final Set<String> NOT_WORDS = new HashSet<>(Arrays.asList("name", "title", "label", "minecraft", "bta", "core"));
    static final Set<String> DESCS = new HashSet<>(Arrays.asList("desc", "description", "tooltip", "tip", "lore", "info", "hint", "help"));

    static final Set<String> SCREENS = new HashSet<>(Arrays.asList("gui", "container", "key", "category", "options", "command"));
    static final Set<String> SMALL = new HashSet<>(Arrays.asList("a", "an", "and", "as", "at", "but", "by", "for", "from", "in", "into", "nor",
            "of", "on", "onto", "or", "over", "per", "the", "to", "up", "via", "vs", "with"));
    static final Set<String> ROMAN = new HashSet<>(Arrays.asList("ii", "iii", "iv", "vi", "vii", "viii", "ix", "xi", "xii"));
    static final String NONE = "\0";
    static final ConcurrentHashMap<String, String> seen = new ConcurrentHashMap<>();

    public static String guess(String key) {
        if (key == null || key.length() > 200) return null;

        if (key.startsWith("gui.openhouse.") || key.startsWith("openhouse.")) return null;
        String had = seen.get(key);
        if (had != null) return had.equals(NONE) ? null : had;
        String g = work(key);
        if (seen.size() < 10000) seen.put(key, g == null ? NONE : g);
        return g;
    }

    static String work(String key) {
        for (char c : key.toCharArray()) if (c < 33 || c > 126) return null;
        if (!key.matches("[A-Za-z0-9_.:\\-]+") || key.indexOf('.') < 0) return null;
        String[] seg = key.split("[.:]");
        List<String> s = new ArrayList<>();
        for (String x : seg) if (!x.isEmpty()) s.add(x);
        if (s.size() < 2) return null;
        String first = s.get(0).toLowerCase(Locale.ROOT), last = s.get(s.size() - 1).toLowerCase(Locale.ROOT);
        if (DESCS.contains(last) && (last.startsWith("desc") || !SCREENS.contains(first))) return "";
        if (!key.matches(".*[A-Za-z].*")) return null;

        if (KINDS.contains(first)) s.remove(0);

        if (s.size() > 1 && is_mod(s.get(0))) s.remove(0);
        List<String> words = new ArrayList<>();
        for (String x : s) {
            if (NOT_WORDS.contains(x.toLowerCase(Locale.ROOT))) continue;
            for (String w : x.replaceAll("([a-z])([A-Z])", "$1 $2").split("[_\\-\\s]+")) if (!w.isEmpty()) words.add(w.toLowerCase(Locale.ROOT));
        }
        if (words.isEmpty()) return null;
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < words.size(); i++) {
            String w = words.get(i);
            if (i > 0) b.append(' ');
            if (ROMAN.contains(w)) b.append(w.toUpperCase(Locale.ROOT));
            else if (i > 0 && i < words.size() - 1 && SMALL.contains(w)) b.append(w);
            else b.append(Character.toUpperCase(w.charAt(0))).append(w.substring(1));
        }
        return b.toString();
    }

    static boolean is_mod(String id) {
        try { return net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded(id.toLowerCase(Locale.ROOT)); } catch (Throwable t) { return false; }
    }
}
