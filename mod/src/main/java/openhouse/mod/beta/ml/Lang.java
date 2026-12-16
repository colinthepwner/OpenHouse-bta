package openhouse.mod.beta.ml;

import net.minecraft.core.lang.I18n;
import net.minecraft.core.lang.Language;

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

    static void put(String k, String v) { Properties p = table(); if (p != null) p.setProperty(k, v); }

    static void put_all(Map<String, String> m) { put_all(m, table()); }
    static void put_all(Map<String, String> m, Properties p) {
        if (p == null || m.isEmpty()) return;
        synchronized (m) { for (Map.Entry<String, String> e : new HashMap<>(m).entrySet()) if (!e.getValue().equals(p.getProperty(e.getKey()))) p.setProperty(e.getKey(), e.getValue()); }
    }

    static String get(String k) {
        try { return I18n.getInstance().translateKey(k); } catch (Throwable t) { return k; }
    }
}
