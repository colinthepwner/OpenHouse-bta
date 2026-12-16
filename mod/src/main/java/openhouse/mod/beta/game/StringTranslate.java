package openhouse.mod.beta.game;

import openhouse.mod.beta.ml.ModLoader;

import java.util.Properties;

public class StringTranslate {
    public static StringTranslate instance = new StringTranslate();
    public Properties translateTable = new Table();

    static final class Table extends Properties {
        @Override public synchronized Object put(Object k, Object v) { ModLoader.AddLocalization(String.valueOf(k), String.valueOf(v)); return super.put(k, v); }
        @Override public synchronized Object setProperty(String k, String v) { return put(k, v); }
        @Override public String getProperty(String k) { return ModLoader.translate(k); }
        @Override public String getProperty(String k, String d) { String v = ModLoader.translate(k); return v == null || v.equals(k) ? d : v; }
    }

    public static StringTranslate getInstance() { return instance; }
    public String translateKey(String k) { return translateTable.getProperty(k, k); }
    public String translateKeyFormat(String k, Object... a) { return String.format(translateKey(k), a); }

    public String translateNamedKey(String k) { return k == null ? "" : translateTable.getProperty(k + ".name", ""); }
}
