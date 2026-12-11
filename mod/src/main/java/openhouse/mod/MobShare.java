package openhouse.mod;

import java.util.List;
import java.util.Map;
import net.minecraft.core.entity.SpawnListEntry;
import net.minecraft.core.world.biome.Biome;

public final class MobShare {
    private MobShare() { }

    private static final class Pick { final List<SpawnListEntry> src; final long sig; final List<SpawnListEntry> out; Pick(List<SpawnListEntry> s, long g, List<SpawnListEntry> o) { src = s; sig = g; out = o; } }
    private static final Map<Biome, Pick> cache = new java.util.concurrent.ConcurrentHashMap<>();

    static boolean vanilla(SpawnListEntry e) { return e.entityClass != null && e.entityClass.getName().startsWith("net.minecraft."); }

    public static List<SpawnListEntry> pick_list(Biome b, List<SpawnListEntry> l) {
        if (b == null || l == null || l.size() < 2) return l;
        String k = b.getRegistryKey();
        if (k == null || !k.startsWith("minecraft:")) return l;
        long van = 0, mod = 0;
        for (SpawnListEntry e : l) { if (e == null) return l; if (vanilla(e)) van += Math.max(0, e.spawnFrequency); else mod += Math.max(0, e.spawnFrequency); }
        if (van <= 0 || mod <= van) return l;

        long sig = l.size() * 1_000_003L + van * 1009L + mod;
        Pick p = cache.get(b);
        if (p != null && p.src == l && p.sig == sig) return p.out;

        long big = van * mod;
        long div = 1;
        while (big / div > 1_000_000L) div *= 2;
        List<SpawnListEntry> out = new java.util.ArrayList<>(l.size());
        for (SpawnListEntry e : l) {
            long w = Math.max(0, e.spawnFrequency) * (vanilla(e) ? mod : van) / div;
            out.add(new SpawnListEntry(e.entityClass, (int) Math.max(e.spawnFrequency > 0 ? 1 : 0, w)));
        }
        out = java.util.Collections.unmodifiableList(out);
        cache.put(b, new Pick(l, sig, out));
        return out;
    }
}
