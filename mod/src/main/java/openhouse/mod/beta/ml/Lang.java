package openhouse.mod.beta.ml;

import net.minecraft.core.lang.I18n;
import net.minecraft.core.lang.Language;
import openhouse.mod.beta.Beta;

import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

final class Lang {
    private Lang() { }

    static Field entries;

    static Properties table() {
        try { return table(I18n.getInstance()); } catch (Throwable t) { return null; }
    }

    static Properties table(I18n i) {
        try {
            Language l = i == null ? null : i.getCurrentLanguage();
            if (l == null) return null;
            if (entries == null) { entries = Language.class.getDeclaredField("entries"); entries.setAccessible(true); }
            return (Properties) entries.get(l);
        } catch (Throwable t) { return null; }
    }

    static void put(String k, String v) { Properties p = table(); if (p != null) p.setProperty(k, Beta.hues(v)); }

    static void put_all(Map<String, String> m) { put_all(m, table()); }
    static void put_all(Map<String, String> m, Properties p) {
        if (p == null || m.isEmpty()) return;
        synchronized (m) { for (Map.Entry<String, String> e : new HashMap<>(m).entrySet()) { String v = Beta.hues(e.getValue()); if (!v.equals(p.getProperty(e.getKey()))) p.setProperty(e.getKey(), v); } }
    }

    private static final Map<String, String> NOW = new HashMap<>();
    static {
        String[] t = { "gui.done", "gui.achievements.button.done", "gui.cancel", "gui.add_server.button.cancel", "gui.toMenu", "gui.exception.button.back",
            "menu.singleplayer", "gui.main_menu.button.singleplayer", "menu.multiplayer", "gui.main_menu.button.multiplayer", "menu.options", "gui.main_menu.button.options",
            "menu.quit", "gui.main_menu.button.quit_game", "menu.mods", "gui.main_menu.button.asset_packs", "controls.title", "gui.options.page.controls.title", "options.invertMouse", "options.invertYMouse",
            "options.sensitivity", "options.mouseSensitivity", "options.viewBobbing", "options.bobView", "options.ao", "options.ambientOcclusion", "options.graphics", "options.fancyGraphics",
            "options.anaglyph", "options.anaglyph3d", "options.framerateLimit", "gui.options.page.video.category.performance",
            "selectWorld.title", "gui.select_world.label.title", "selectWorld.select", "gui.select_world.button.play_selected_world", "selectWorld.create", "gui.select_world.button.create_new_world",
            "selectWorld.newWorld", "gui.create_world.label.new_world", "selectWorld.enterName", "gui.create_world.label.world_name", "selectWorld.delete", "gui.select_world.button.delete",
            "selectWorld.deleteButton", "gui.select_world.button.delete", "selectWorld.rename", "gui.select_world.button.rename", "selectWorld.renameButton", "gui.select_world.button.rename",
            "multiplayer.connect", "gui.connect_to_ip.button.connect", "multiplayer.stopSleeping", "gui.sleeping.leave_bed" };
        for (int i = 0; i < t.length; i += 2) NOW.put(t[i], t[i + 1]);
    }

    static String get(String k) {
        if (k != null && NOW.containsKey(k)) { Properties p = table(); if (p == null || !p.containsKey(k)) k = NOW.get(k); }
        try { return I18n.getInstance().translateKey(k); } catch (Throwable t) { return k; }
    }
}
