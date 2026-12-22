package openhouse.mod;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.item.Item;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.lang.I18n;

public final class ItemDesc {
    private ItemDesc() { }

    static Set<String> set(String s) { return new HashSet<>(Arrays.asList(s.split(" "))); }
    static final Set<String> COLORS = set("black red green brown blue purple cyan silver gray pink lime yellow magenta orange white");
    static final Set<String> HOSTS = set("stone basalt limestone granite permafrost netherrack gloomstone marble slate deepslate sandstone");
    static final Set<String> STONES = set("basalt limestone granite permafrost marble slate andesite diorite gneiss");
    static final Set<String> GEMS = set("ruby sapphire emerald amethyst topaz jade opal garnet peridot diamond aquamarine citrine");
    static final Set<String> MEATS = set("beef chicken pork porkchop mutton fish salmon cod lamb venison turkey rabbit bacon meat steak");

    static final Set<String> MADE = set("ingot ore nugget pickaxe axe shovel spade hoe sword helmet chestplate leggings boots dust plate bricks");

    static final class World {
        final Set<String> mats = set("wood wooden stone iron gold golden diamond steel flint bone leather chainmail obsidian bronze copper tin silver lead quartz olivine"),
                hosts = new HashSet<>(), woods = set("oak pine birch cherry eucalyptus thorn palm cacao wood wooden"), ingots = new HashSet<>(), tools = new HashSet<>();
        World(Iterable<String> names) {
            Map<String, Set<String>> had = new HashMap<>(), in = new HashMap<>();
            for (String n : names) {
                String s = clean(n);
                int i = s.lastIndexOf(' ');
                if (i < 1) continue;
                String pre = s.substring(0, i), last = s.substring(i + 1);
                if (MADE.contains(last)) had.computeIfAbsent(pre, k -> new HashSet<>()).add(last);
                if (last.equals("planks") || last.equals("sapling") || last.equals("log")) woods.add(pre);
                if (last.equals("ingot")) ingots.add(pre);
                if (last.equals("ore") && pre.indexOf(' ') > 0) in.computeIfAbsent(pre.substring(0, pre.indexOf(' ')), k -> new HashSet<>()).add(pre);
                if (last.equals("pickaxe") || last.equals("sword")) tools.add(pre);
            }
            in.forEach((k, v) -> { if (v.size() > 2 && !k.matches("deep|dense|rich|poor|glowing|super|raw|crushed|light|dark|nether")) hosts.add(k); });
            had.forEach((k, v) -> { if (v.size() > 1) mats.add(k); });
        }
        boolean mat(String s) { return mats.contains(s) || ingots.contains(s); }
    }

    static String clean(String n) { return n.replaceAll("\u00a7.", "").replaceAll("[()]", " ").trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT); }
    static String a(String s) { return (s.matches("[aeio].*|u(?!ni|ra).*") ? "an " : "a ") + s; }
    static String cap(String s) { return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1); }

    static String how(String mat) { return mat.equals("golden ") ? "delicate " : mat.equals("diamond ") ? "fancy " : mat.equals("steel ") ? "durable " : "strong "; }
    static String made(String m) { return m.equals("gold") ? "golden" : m.equals("wood") ? "wooden" : m; }

    static String pick(String name, boolean block, Set<String> kinds, World w) {
        String n = clean(name);
        if (!n.matches("[a-z][a-z' \\-]*")) return "";
        String of = "";
        if (n.matches("(block|bucket|slab) of [a-z ]+")) { of = n.substring(n.indexOf(" of ") + 4); n = n.substring(0, n.indexOf(' ')); }
        String[] ws = n.split(" ");
        String last = ws[ws.length - 1], pre = n.length() > last.length() ? n.substring(0, n.length() - last.length() - 1) : "";
        String two = ws.length > 1 ? ws[ws.length - 2] + " " + last : "";
        String color = "";
        for (String x : ws) if (COLORS.contains(x)) color = x;
        if (n.contains("light blue")) color = "light blue";
        else if (n.contains("light gray") || color.equals("silver")) color = "light gray";
        String mat = pre;
        while (!mat.isEmpty() && !w.mat(mat)) mat = mat.indexOf(' ') < 0 ? "" : mat.substring(0, mat.lastIndexOf(' '));
        mat = mat.isEmpty() ? "" : made(mat) + " ";
        String r = block ? block(n, last, two, pre, of, color, kinds, w) : item(n, last, two, pre, of, color, mat, kinds, w);
        return r == null ? "" : r;
    }

    static String item(String n, String last, String two, String pre, String of, String color, String mat, Set<String> k, World w) {

        String tool = (mat.equals("steel ") ? "durable " : "") + mat + "tool.";
        if (last.equals("pickaxe")) return "Pick some stone with this " + tool;
        if (last.matches("spear|halberd|warhammer|battleaxe|flail|mace|trident|scythe|club") || two.matches("(battle|war) (axe|hammer)")) return "Slay pesky monsters with this " + mat + (two.matches("(battle|war) .*") ? two : last) + ".";
        if (last.equals("axe") && !k.contains("toolsword")) return "Chop some trees with this " + tool;
        if (last.equals("shovel") || last.equals("spade")) return "Dig up the dirt with this " + tool;
        if (last.equals("hoe")) return "Till the land with this " + tool;
        if (last.equals("paxel")) return "Pick some stone, chop some trees and dig up the dirt with this " + tool;
        if (last.equals("shears")) return "A handy tool for cutting down vegetation and de-woolifying sheep.";
        if (two.equals("fishing rod")) return "Cast a line and catch the big one!";
        if (last.matches("sword|blade|dagger|katana|knife|longsword|broadsword|scimitar|rapier|cutlass|machete|saber|claymore")) return "Slay pesky monsters with this sharp " + mat + "blade.";
        if (last.matches("bow|longbow|shortbow|crossbow")) return "A weapon for shooting arrows.";
        if (last.matches("arrow|arrows") && !pre.equals("spectral")) return mat.isEmpty() ? "A projectile for firing from a bow." : cap(a(pre)) + "-headed projectile for firing from a bow.";
        if (last.equals("quiver")) return "Hold your arrows in style.";
        if (last.equals("compass")) return "Always points to home.";
        if (last.matches("clock|watch")) return "Do you have the time?";

        boolean one = last.matches("helmet|cap|hat|hood|crown|chestplate|tunic");
        if (one || last.matches("leggings|trousers|pants|boots|shoes|gloves|gauntlets|sandals")) {
            if (mat.equals("chainmail ")) return "Made up of tiny chains. Can be repaired.";
            if (mat.equals("leather ")) return (one ? cap(a(last)) : "A pair of " + last) + " made from a cow's hide.";
            return (one ? cap(a(how(mat) + mat + last)) : "A pair of " + how(mat) + mat + last) + ".";
        }

        if (last.equals("ingot") && !pre.isEmpty()) return "A metal bar of " + pre + (w.tools.contains(pre) ? " used to make tools." : ".");
        if (last.equals("nugget") && !mat.isEmpty()) return "A small chunk of " + pre + ".";
        if (last.equals("ore") && !pre.isEmpty()) {
            String m = pre.replaceAll("^(raw|crushed) ", "");
            return "A chunk of unprocessed " + m + (w.ingots.contains(m) ? ". Can be smelted into " + a(m) + " ingot." : ".");
        }
        if (last.equals("dust") && !mat.isEmpty()) return cap(pre) + ", smashed apart into dust.";
        if (last.equals("plate") && !mat.isEmpty()) return "A flat sheet of " + pre + ".";
        if (last.matches("gear|rod") && !mat.isEmpty()) return cap(a(last)) + " made of " + pre + ".";
        if (GEMS.contains(n)) return "A strong gemstone" + (w.tools.contains(n) ? " used to make tools." : ".");
        if (last.equals("dye") && !color.isEmpty()) return "Can be used to color certain blocks " + color + ".";
        boolean food = k.contains("food") || k.contains("soup");
        if (n.startsWith("raw ")) {
            String x = n.substring(4);
            if (food || MEATS.contains(last)) return "Can be cooked to produce a tasty meal.";
            if (w.mat(x)) return "A chunk of unprocessed " + x + (w.ingots.contains(x) ? ". Can be smelted into " + a(x) + " ingot." : ".");
            return "";
        }
        if (n.startsWith("cooked ") && (food || MEATS.contains(last))) return "Delicious " + n.substring(7) + "!";
        if (last.matches("seeds?")) return pre.isEmpty() ? "Can be planted in soil." : cap(pre) + " seeds that can be planted in soil.";
        if (last.equals("bucket")) return !of.isEmpty() ? "A bucket full of " + of + "." : pre.isEmpty() || pre.equals("empty") || !mat.isEmpty() ? "Used to hold various liquids." : pre.indexOf(' ') < 0 ? "A bucket full of " + pre + "." : "";
        if (two.equals("spawn egg") && pre.length() > 6) return "A magical egg allowing the wielder to manifest a living " + pre.substring(0, pre.length() - 6) + ".";

        if (last.equals("boat")) return "Sail the seven seas!";
        if (last.equals("minecart")) return "A vehicle for exploring the deep underground.";
        if (last.equals("painting")) return "A lovely picture to hang on your wall.";
        if (two.equals("music disc") || last.equals("record") || k.contains("discmusic") || k.contains("record")) return "Plays your favourite tunes in a jukebox.";
        if (last.matches("backpack|pouch|satchel")) return "A container for holding items.";
        if (last.equals("bowl") && !food) return "Used to hold edible liquids.";
        if (last.equals("jar") && pre.matches("|glass|empty")) return "A jar made of glass.";
        if (last.equals("wand")) return "A magical tool.";
        if (food) {
            if (n.matches(".*(rotten|poison|spoiled|burnt|toxic).*")) return "";
            if (last.matches("bread|bun|bagel|toast|muffin|baguette|croissant")) return "Freshly baked " + n + ". Smells good!";
            if (last.matches("soup|stew")) return "Delicious " + n + "!";
            return "Tasty!";
        }
        String b = both(last, two, k);
        if (b != null) return b;

        if (k.contains("toolpickaxe")) return "Pick some stone with this tool.";
        if (k.contains("toolaxe")) return "Chop some trees with this tool.";
        if (k.contains("toolshovel")) return "Dig up the dirt with this tool.";
        if (k.contains("toolhoe")) return "Till the land with this tool.";
        if (k.contains("toolsword")) return last.matches("hammer|staff|axe|bat|sickle") ? "Slay pesky monsters with this " + last + "." : "Slay pesky monsters with this weapon.";
        if (k.contains("bow")) return "A weapon for shooting arrows.";
        if (k.contains("seeds")) return "Can be planted in soil.";
        return null;
    }

    static String both(String last, String two, Set<String> k) {
        if (last.equals("trapdoor") || two.equals("trap door") || k.contains("trapdoor")) return "Like a door, but flat.";
        if (last.equals("door") || k.contains("door")) return "Every house needs one.";
        if (last.equals("sign") || k.contains("sign")) return "Mark your land, or write a message.";
        if (last.equals("bed") || k.contains("bed")) return "Take a nap overnight.";
        if (last.matches("chair|stool|sofa|couch|armchair|seat") || k.contains("seat")) return "Sit down and relax.";
        if (last.equals("flag")) return "A flag to mark your territory.";
        if (last.equals("rope")) return "Strong enough to climb.";
        if (last.equals("basket")) return "A wicker container for holding items.";
        return null;
    }

    static String block(String n, String last, String two, String pre, String of, String color, Set<String> k, World w) {
        if (last.equals("ore") && !pre.isEmpty()) {
            String host = "stone";
            List<String> x = new ArrayList<>(Arrays.asList(pre.split(" ")));
            x.removeIf(s -> s.matches("deep|dense|rich|poor|glowing"));
            if (x.size() > 1) for (String s : new ArrayList<>(x)) if (HOSTS.contains(s)) { host = s; x.remove(s); }
            if (x.size() > 1 && host.equals("stone") && w.hosts.contains(x.get(0))) host = x.remove(0);
            if (x.size() > 1 && x.get(0).equals("nether") && !x.get(1).equals("coal")) { host = "netherrack"; x.remove(0); }
            String m = String.join(" ", x);
            return (w.ingots.contains(m) ? cap(m) + " nuggets" : "A chunk of " + m) + " embedded in " + host + ".";
        }
        boolean mossy = n.startsWith("mossy ");
        String p = mossy && !pre.isEmpty() ? pre.substring(Math.min(6, pre.length())) : pre;
        String green = mossy ? " with added greenery." : ".";
        if (last.equals("bricks") || last.equals("brick")) return p.isEmpty() ? "Stacked bricks of baked clay" + green : "Stacked bricks of " + p + green;
        boolean wood = w.woods.contains(pre) || pre.endsWith(" plank") || pre.endsWith(" planks") || pre.endsWith(" wood") || !color.isEmpty() && w.woods.contains(pre.replace(color + " ", ""));
        if (last.equals("slab")) {
            String m = !of.isEmpty() ? of : pre;
            if (wood) return "A slab of wooden planks" + (color.isEmpty() ? "." : ", stained " + color + ".");
            return m.isEmpty() ? null : "A slab of " + (m.matches(".*\\b(brick|tile|shingle)") ? m + "s" : m) + ".";
        }
        if (last.equals("stairs")) return wood ? color.isEmpty() ? "Wooden block used for rapid vertical movement." : "Wooden steps, stained " + color + "." : cap((pre + " block").trim()) + " used for rapid vertical movement.";
        if (last.equals("planks")) return color.isEmpty() ? "Processed tree insides." : "Wooden planks, stained " + color + ".";
        if (two.equals("fence gate")) return color.isEmpty() ? "Like a door but for fences." : "A wooden fence gate, stained " + color + ".";
        if (last.equals("fence")) return color.isEmpty() ? "Too tall to jump over." : "A wooden fence, stained " + color + ".";
        if (last.equals("wall") && !pre.isEmpty()) return "Too tall to jump over.";
        String tree = pre.replaceAll("^(stripped|dead|young|flowering|fallen) ", "");
        if (last.equals("log")) return tree.isEmpty() ? "A log from a tree." : "A log from " + a(tree) + " tree.";
        if (last.equals("leaves")) return tree.isEmpty() ? "Leaves from a tree." : "Leaves from " + a(tree) + (tree.endsWith("shrub") || tree.endsWith("bush") ? "." : " tree.");
        if (last.equals("sapling")) return tree.isEmpty() ? "Plant to grow a tree." : "Plant to grow " + a(tree) + (tree.endsWith("shrub") || tree.endsWith("bush") ? "." : " tree.");
        if (last.matches("cobblestone|cobble") || n.startsWith("cobbled ") && last.matches("[a-z]+") && n.split(" ").length < 4) {
            String m = last.matches("cobblestone|cobble") ? p : n.substring(8);
            return (m.isEmpty() ? "Stone" : cap(m)) + ", smashed apart and reconstituted.";
        }
        if (n.startsWith("polished ") && n.split(" ").length < 4) return "A polished block of " + n.substring(9) + ".";
        if (n.startsWith("carved ") && n.split(" ").length < 4) return "Polished " + n.substring(7) + " with lines hewn through the middle.";
        if (last.matches("pillar|column") && !pre.isEmpty()) return "A block of " + pre + " engraved into a pillar.";
        if (last.equals("glass") && !n.contains("tinted")) return "Sand heated until it becomes translucent" + (color.isEmpty() ? "." : ", stained " + color + ".");
        if (last.equals("wool") && !color.isEmpty()) return "Sheep's wool, dyed " + color + ".";
        if (last.equals("carpet")) return "A flat layer of wool" + (color.isEmpty() ? "." : ", dyed " + color + ".");
        if (last.equals("lamp") && n.contains("redstone")) return "A redstone lamp that can emit light." + (color.isEmpty() ? "" : " Tinted " + color + ".");
        if (last.matches("torch|lantern|lamp|candle|chandelier")) return "Helps light the way.";
        if (last.equals("ladder")) return "For very rapid vertical movement.";
        if (last.equals("bookshelf")) return "A repository of knowledge.";
        if (last.matches("workbench") || two.equals("crafting table")) return "For bigger projects.";
        if (last.equals("furnace") && !k.contains("generator")) return "For melting, heating, and cooking blocks and items.";
        if (last.matches("chest|crate|barrel|cabinet|cupboard|drawer|drawers|shelf|wardrobe")) return "A place to store your items.";
        if (last.equals("button")) return "Emits a brief redstone signal when pressed.";
        if (last.equals("lever")) return "Allows turning a redstone signal on or off.";
        if (two.equals("pressure plate")) return "Emits a redstone signal when something steps on it.";
        if (last.equals("statue")) return w.woods.contains(pre) || pre.isEmpty() ? "A decorative statue." : STONES.contains(pre) || w.mat(pre) || pre.equals("stone") ? "A decorative statue carved out of " + pre + "." : "A decorative statue of " + a(pre) + ".";
        if (last.equals("mushroom")) return color.isEmpty() ? null : cap(a(color + " mushroom")) + ".";
        if (last.equals("block") && !of.isEmpty()) return "A solid block of " + of + ".";
        if (last.equals("block") && (w.mat(pre) || GEMS.contains(pre))) return "A solid block of " + pre + ".";
        if (STONES.contains(n)) return "A block of solid " + n + ".";
        if (last.equals("sandstone")) return pre.isEmpty() ? "Compacted sand." : "Compacted " + pre + " sand.";
        if (last.equals("concrete")) return "A block of solid concrete" + (color.isEmpty() ? "." : ", dyed " + color + ".");
        if (last.matches("stone|rock") && !pre.isEmpty() && n.split(" ").length < 4) return "A block of solid " + n + ".";
        if (last.equals("crops") && !pre.isEmpty()) return cap(pre) + ", plucked from the ground.";
        if (last.equals("grass") && !pre.matches(".*(tall|short|sea|dead).*")) return "Crisp, crunchy grass.";
        if (last.equals("dirt")) return "Crumbly dirt.";
        if (last.equals("sand")) return "Gets everywhere.";
        if (last.equals("gravel")) return "A loose collection of pebbles.";
        if (last.equals("ice")) return "Slippery frozen water.";
        if (last.equals("flower")) return "A beautiful " + (color.isEmpty() ? "" : color + " ") + "flower.";
        String b = both(last, two, k);
        if (b != null) return b;

        if (k.contains("flower")) return "A beautiful " + (color.isEmpty() ? "" : color + " ") + "flower.";
        if (k.contains("stairs")) return "Block used for rapid vertical movement.";
        if (k.contains("fencegate")) return "Like a door but for fences.";
        if (k.contains("fence")) return "Too tall to jump over.";
        if (k.contains("log")) return "A log from a tree.";
        if (k.contains("leavesbase")) return "Leaves from a tree.";
        if (k.contains("saplingbase")) return "Plant to grow a tree.";
        if (k.contains("ladder")) return "For very rapid vertical movement.";
        if (k.contains("torch")) return "Helps light the way.";
        if (k.contains("rail")) return "For rapid horizontal movement via minecart.";
        if (k.contains("button")) return "Emits a brief redstone signal when pressed.";
        if (k.contains("bookshelf")) return "A repository of knowledge.";
        return null;
    }

    static World world;
    static final ConcurrentHashMap<String, String> had = new ConcurrentHashMap<>();

    public static String of(ItemStack s) {
        try {
            I18n l = I18n.getInstance();
            if (!l.getCurrentLanguage().getId().toLowerCase(Locale.ROOT).startsWith("en")) return "";
            String key = s.getItemKey();
            String d = had.get(key);
            if (d != null) return d;
            if (world == null) {
                List<String> ns = new ArrayList<>();
                for (Item i : Item.itemsList) if (i != null) try { ns.add(l.translateKey(new ItemStack(i).getItemKey() + ".name")); } catch (Throwable ignored) { }
                world = new World(ns);
            }
            d = pick(l.translateKey(key + ".name"), key.startsWith("tile."), kinds(s.getItem()), world);
            had.put(key, d);
            return d;
        } catch (Throwable t) { return ""; }
    }

    static Set<String> kinds(Object item) {
        Set<String> r = new HashSet<>();
        up(item, r);
        Object b = get(item, "getBlock", "block");
        if (b != null) { up(b, r); up(get(b, "getLogic", "logic"), r); }
        return r;
    }
    static void up(Object o, Set<String> r) {
        if (o == null) return;
        for (Class<?> c = o.getClass(); c != null && c != Object.class; c = c.getSuperclass())
            if (c.getName().startsWith("net.minecraft.")) r.add(c.getSimpleName().replaceFirst("^(BlockLogic|Block|Item)", "").toLowerCase(Locale.ROOT));
    }
    static Object get(Object o, String m, String f) {
        for (Class<?> c = o.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
            try { Method x = c.getDeclaredMethod(m); x.setAccessible(true); return x.invoke(o); } catch (ReflectiveOperationException | RuntimeException ignored) { }
            try { Field x = c.getDeclaredField(f); x.setAccessible(true); return x.get(o); } catch (ReflectiveOperationException | RuntimeException ignored) { }
        }
        return null;
    }
}
