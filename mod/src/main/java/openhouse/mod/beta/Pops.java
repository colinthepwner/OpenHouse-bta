package openhouse.mod.beta;

import net.minecraft.core.entity.SpawnListEntry;
import net.minecraft.core.world.World;
import net.minecraft.core.world.biome.Biome;
import openhouse.mod.beta.game.IChunkProvider;

import java.io.InputStream;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public final class Pops {
    private Pops() { }
    private static final List<Constructor<?>> surface = new ArrayList<>(), nether = new ArrayList<>();

    public static void load(String id, ClassLoader cl) {
        try (InputStream in = cl.getResourceAsStream("rubeb/" + id + "/pops.txt")) {
            if (in == null) return;
            for (String l : new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\n")) {
                String[] t = l.trim().split(" ");
                if (t.length < 2) continue;
                try {
                    Class<?> c = Class.forName(t[1], true, cl);
                    if (t[0].equals("hell")) { hell(c); continue; }
                    Constructor<?> k = c.getDeclaredConstructor(World.class, long.class);
                    k.setAccessible(true);
                    (t[0].equals("nether") ? nether : surface).add(k);
                } catch (Throwable e) { Beta.log(id + "'s " + t[0] + " edits: " + (e.getCause() != null ? e.getCause() : e)); }
            }
        } catch (java.io.IOException e) { Beta.log(id + " pops: " + e); }
    }

    private static void hell(Class<?> c) throws Exception {
        Constructor<?> k = c.getDeclaredConstructor();
        k.setAccessible(true);
        Biome b = (Biome) k.newInstance();
        List<SpawnListEntry> l = SBiome.get_spawnableMonsterList(SBiome.get_hell());
        List<SpawnListEntry> his = new ArrayList<>(b.getSpawnableList(net.minecraft.core.enums.MobCategory.MONSTER));
        if (his.isEmpty()) return;
        for (int i = l.size() - 1; i >= 0; i--) if (l.get(i).entityClass == net.minecraft.core.entity.monster.MobGhast.class || l.get(i).entityClass == net.minecraft.core.entity.monster.MobZombiePig.class) l.remove(i);
        l.addAll(his);
    }

    public static boolean any(boolean hell) { return !(hell ? nether : surface).isEmpty(); }
    public static void run(World w, long seed, boolean hell, int cx, int cz) {
        for (Constructor<?> k : hell ? nether : surface) try {
            IChunkProvider p = (IChunkProvider) k.newInstance(w, w.getRandomSeed());

            for (Field f : k.getDeclaringClass().getDeclaredFields()) if (f.getType() == Random.class) { f.setAccessible(true); Random r = (Random) f.get(p); if (r != null) r.setSeed(seed); }
            p.populate(p, cx, cz);
        } catch (Throwable t) { Beta.log_once(k.getDeclaringClass().getSimpleName() + ": " + (t.getCause() != null ? t.getCause() : t)); }
    }
}
