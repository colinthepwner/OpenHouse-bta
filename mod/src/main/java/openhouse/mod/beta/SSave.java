package openhouse.mod.beta;

import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.minecraft.core.world.save.ISaveFormat;
import net.minecraft.core.world.save.SaveFile;
import openhouse.mod.beta.game.IProgressUpdate;
import openhouse.mod.beta.game.ISaveHandler;
import openhouse.mod.beta.game.SaveHandler;
import openhouse.mod.beta.game.WorldInfo;

public final class SSave {
    private SSave() { }

    public static ISaveHandler getSaveLoader(ISaveFormat f, String dir, boolean players) { return new SaveHandler(f.getLevelStorage(dir, players)); }
    public static WorldInfo method_1004(ISaveFormat f, String dir) { return WorldInfo.of(f.getLevelData(dir)); }

    public static boolean isOldMapFormat(ISaveFormat f, String dir) { return false; }
    public static boolean convertMapFormat(ISaveFormat f, String dir, IProgressUpdate p) { return false; }

    public static SaveFile make(String dir, String name, long played, long size, boolean old) {
        return new SaveFile(dir, name, null, new Int2ObjectOpenHashMap<>(), played, size, old);
    }
    public static long method_1959(SaveFile s) { return s.getSizeOnDisk(); }
    public static long method_1961(SaveFile s) { return s.getLastTimePlayed(); }
}
