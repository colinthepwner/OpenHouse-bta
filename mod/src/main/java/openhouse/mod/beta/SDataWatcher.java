package openhouse.mod.beta;

import net.minecraft.core.world.data.SynchedEntityData;

import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;

public final class SDataWatcher {
    private SDataWatcher() { }
    static final Map<SynchedEntityData, Map<Integer, Integer>> MOVED = new WeakHashMap<>();

    static int id(SynchedEntityData d, int id) {
        synchronized (MOVED) { Map<Integer, Integer> m = MOVED.get(d); Integer n = m == null ? null : m.get(id); return n == null ? id : n; }
    }

    public static void same(SynchedEntityData d, int beta, int bta) { synchronized (MOVED) { MOVED.computeIfAbsent(d, k -> new HashMap<>()).put(beta, bta); } }
    public static SynchedEntityData make() { return new SynchedEntityData(); }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void addObject(SynchedEntityData d, int id, Object v) {
        if (v == null) return;
        Class c = v.getClass();

        if (id != 1 && id != 2) try { d.define(id, v, c); return; } catch (IllegalArgumentException e) {
            if (id < 0 || id > 31) { Beta.log_once("DataWatcher id " + id + " out of range: " + e.getMessage()); return; }
        }
        for (int n = 31; n > 2; n--) {
            if (n == id) continue;
            try { d.define(n, v, c); } catch (IllegalArgumentException e) { continue; }
            synchronized (MOVED) { MOVED.computeIfAbsent(d, k -> new HashMap<>()).put(id, n); }
            return;
        }
        Beta.log_once("DataWatcher: no free id for " + id + " (" + c.getSimpleName() + ")");
    }
    public static byte getWatchableObjectByte(SynchedEntityData d, int id) { return d.getByte(id(d, id)); }
    public static short getWatchableObjectShort(SynchedEntityData d, int id) { return d.getShort(id(d, id)); }
    public static int getWatchableObjectInt(SynchedEntityData d, int id) { return d.getInt(id(d, id)); }
    public static String getWatchableObjectString(SynchedEntityData d, int id) { return d.getString(id(d, id)); }
    public static void updateObject(SynchedEntityData d, int id, Object v) { d.set(id(d, id), v); }
}
