package openhouse.mod;

import java.io.File;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileSystem;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Screen;

public final class ModStatus {
    private ModStatus() { }

    static final String FILE = openhouse.vt.BetaIn.STATUS;
    static final int OK = 0, SOME = 1, MOST = 2, DEAD = 3;

    static void note(File jar, List<String[]> hooks) {
        if (hooks.isEmpty() && SortPre.has(jar, FILE)) return;
        StringBuilder b = new StringBuilder();
        Set<String> live = new HashSet<>();
        for (String[] h : hooks) if (h[1] == null) live.add(h[0].substring(h[0].lastIndexOf('.')).replaceAll("\\$[a-z]8$", ""));
        for (String[] h : hooks) {

            if (h[1] != null && h[1].startsWith("target class ") && live.contains(h[0].substring(h[0].lastIndexOf('.')))) continue;
            boolean off = h[1] != null && !h[1].equals("release does it itself");
            b.append(off ? '-' : '+').append('\t').append(h[0]).append('\t').append(part(h.length > 3 ? h[3] : "")).append('\n');
        }
        try (FileSystem z = FileSystems.newFileSystem(jar.toPath(), (ClassLoader) null)) {
            Files.write(z.getPath(FILE), b.toString().getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) { OpenHouseMod.LOG.info("no status for {}: {}", jar.getName(), e.toString()); }
    }

    static final String[][] PARTS = {
        { "sound", "sounds" }, { "client/gui/", "menus" }, { "client/render/entity/", "mob_looks" }, { "client/render/model/", "mob_looks" }, { "client/render/", "looks" },
        { "client/entity/particle/", "looks" }, { "client/entity/fx/", "looks" }, { "client/option", "settings" }, { "client/input/", "settings" }, { "client/entity/player/", "players" }, { "core/entity/player/", "players" },
        { "core/player/", "players" }, { "recipe", "recipes" }, { "crafting", "recipes" }, { "core/world/gen", "world_gen" }, { "core/world/biome/", "world_gen" }, { "core/entity/", "mobs" },
        { "core/block/", "blocks" }, { "core/item/", "items" }, { "/net/", "multiplayer" }, { "core/world/", "world" } };
    static String part(String cls) {
        if (cls.startsWith("net/minecraft/")) for (String[] p : PARTS) if (cls.indexOf(p[0], 13) >= 0) return p[1];
        return "";
    }

    static final class Of {
        final Map<String, String> part = new HashMap<>();
        final Map<String, Integer> off = new LinkedHashMap<>();
        final ModContainer mod;
        int all, bad, broke, kind;
        boolean dead;
        Set<String> classes;
        String needs;
        String tip = "";
        Of(ModContainer mod) { this.mod = mod; }
    }
    static Map<String, Of> mods;
    static int said_was = -1;

    public static void again() { said_was = -1; }

    static synchronized Of get(String id) {
        if (mods == null) {
            mods = new HashMap<>();
            for (ModContainer c : FabricLoader.getInstance().getAllMods()) try { read(c); } catch (Throwable ignored) { }
        }
        if (mods.isEmpty()) return null;
        Set<String> said = said();
        if (said.size() != said_was) {
            said_was = said.size();
            for (Of o : mods.values()) { o.broke = 0; o.dead = false; o.off.keySet().removeIf(k -> k.startsWith("!")); }
            for (String s : new ArrayList<>(said)) if (s.startsWith("hook ")) broke(s.substring(5));
            for (Map.Entry<String, Of> e : mods.entrySet()) {
                Boolean b = e.getKey().startsWith("beta_") ? openhouse.mod.beta.ml.Boot.BROKE.get(e.getKey().substring(5)) : null;
                if (b != null) e.getValue().needs = openhouse.mod.beta.ml.Boot.NEEDS.get(e.getKey().substring(5));
                if (b != null) { if (b) e.getValue().broke++; else e.getValue().dead = true; }
                sum(e.getValue());
            }
        }
        return mods.get(id);
    }

    static void read(ModContainer c) throws Exception {
        Path f = c.findPath(FILE).orElse(null);
        if (f == null) return;
        Of o = new Of(c);
        for (String l : new String(Files.readAllBytes(f), StandardCharsets.UTF_8).split("\n")) {
            String[] p = l.split("\t", -1);
            if (p.length < 3) continue;
            if (p[2].indexOf('/') > 0) p[2] = part(p[2]);
            o.all++;
            o.part.put(p[1], p[2]);
            if (!p[0].equals("-")) continue;
            o.bad++;
            if (!p[2].isEmpty()) o.off.merge(p[2], 1, Integer::sum);
        }
        mods.put(c.getMetadata().getId(), o);
    }

    @SuppressWarnings("unchecked")
    static Set<String> said() {
        for (String n : new String[] { "openhouse.v8.Miss", "openhouse.v7.Miss" })
            try { return (Set<String>) Class.forName(n).getField("SAID").get(null); } catch (ReflectiveOperationException | LinkageError ignored) { }
        return new HashSet<>();
    }

    static void broke(String hook) {
        String cls = hook.startsWith("listener ") ? hook.substring(hook.lastIndexOf('.') + 1) : hook.split("\\.", 2)[0];
        String at = hook.replaceFirst(" \\(.*$", "");
        for (Of o : mods.values()) {
            String p = o.part.get(at);
            if (p == null && !classes(o).contains(cls)) continue;
            o.broke++;
            if (at.endsWith(".onInitialize") || at.endsWith(".onInitializeClient")) o.dead = true;
            if (p != null && !p.isEmpty()) o.off.merge("!" + p, 1, Integer::sum);
            return;
        }
    }
    static Set<String> classes(Of o) {
        if (o.classes != null) return o.classes;
        o.classes = new HashSet<>();
        for (Path r : o.mod.getRootPaths()) try (Stream<Path> w = Files.walk(r)) {
            w.forEach(p -> { String n = String.valueOf(p.getFileName()); if (n.endsWith(".class")) o.classes.add(n.substring(0, n.length() - 6)); });
        } catch (Exception ignored) { }
        return o.classes;
    }

    static void sum(Of o) {
        int gone = o.bad + o.broke;
        o.kind = o.dead ? DEAD : gone == 0 ? OK : o.bad >= 3 && o.bad * 2 >= o.all ? MOST : SOME;
        o.tip = t(o.kind == DEAD ? "dead" : o.kind == MOST ? "most" : o.kind == SOME ? "some" : "ok");
        if (o.needs != null) o.tip = net.minecraft.core.lang.I18n.getInstance().translateKeyAndFormat("gui.openhouse.status.needs", o.needs);
        if (o.kind == OK || o.kind == DEAD) return;
        Map<String, Integer> n = new HashMap<>();
        o.off.forEach((k, v) -> n.merge(k.startsWith("!") ? k.substring(1) : k, v, Integer::sum));
        List<String> ps = new ArrayList<>(n.keySet());
        ps.sort((a, b) -> n.get(a).equals(n.get(b)) ? a.compareTo(b) : n.get(b) - n.get(a));
        List<String> l = new ArrayList<>();
        for (String p : ps.subList(0, Math.min(3, ps.size()))) l.add(t("part." + p));
        if (!l.isEmpty()) o.tip += "\n" + net.minecraft.core.lang.I18n.getInstance().translateKeyAndFormat("gui.openhouse.status.off", String.join(", ", l));
    }
    static String t(String k) { return net.minecraft.core.lang.I18n.getInstance().translateKey("gui.openhouse.status." + k); }

    static boolean off;
    public static void draw(String id, int x, int y) {
        if (off) return;
        try {
            Of o = get(id);
            Minecraft mc = Minecraft.getMinecraft();
            if (o == null || mc.currentScreen == null) return;
            mc.currentScreen.drawRect(x + 22, y + 22, x + 32, y + 32, 0xC0000000);
            HookFeed.icon(mc.currentScreen, x + 23, y + 23, Math.min(o.kind, 2));
        } catch (Throwable t) {
            off = true;
            OpenHouseMod.LOG.info("no status marks in the mod list: {}", t.toString());
        }
    }

    public static void draw_picked(Screen scr) {
        if (off) return;
        try {
            Object row = val(scr, "selected");
            if (row == null) return;
            Class<?> c = row.getClass();
            while (!c.getSimpleName().equals("ModListEntry")) c = c.getSuperclass();
            Method m = c.getMethod("getMetadata");
            Of o = get(((net.fabricmc.loader.api.metadata.ModMetadata) m.invoke(row)).getId());
            if (o == null) return;
            int x = (Integer) val(scr, "rightPaneX"), bot = (Integer) val(scr, "paneY") - 5;
            List<String> ls = new ArrayList<>();
            for (String l : o.tip.split("\n")) java.util.Collections.addAll(ls, ScreenRoomCode.wrap(l, scr.width - x - 16));
            int n = Math.min(ls.size(), (bot - 3) / 10), y = bot - n * 10;
            if (n < 1) return;
            HookFeed.icon(scr, x + 2, y, Math.min(o.kind, 2));
            for (int i = 0; i < n; i++) Txt.draw(ls.get(i), x + 13, y + i * 10, i == 0 ? 0xFFFFFFFF : 0xFFA0A0A0, true);
        } catch (Throwable t) {
            off = true;
            OpenHouseMod.LOG.info("no status over the picked mod: {}", t.toString());
        }
    }
    static Object val(Object o, String f) throws ReflectiveOperationException {
        java.lang.reflect.Field x = o.getClass().getDeclaredField(f);
        x.setAccessible(true);
        return x.get(o);
    }
}
