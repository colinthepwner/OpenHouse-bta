package openhouse.mod.beta.game;

import openhouse.mod.beta.ml.ModLoader;

public class StatCollector {
    public static String translateToLocal(String key) { return ModLoader.translate(key); }
    public static String translateToLocalFormatted(String key, Object... o) { return String.format(ModLoader.translate(key), o); }
}
