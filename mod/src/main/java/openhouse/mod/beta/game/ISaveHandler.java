package openhouse.mod.beta.game;

public interface ISaveHandler {
    java.io.File getMapFileFromName(String n);
    default java.io.File method_1736(String n) { return getMapFileFromName(n); }
}
