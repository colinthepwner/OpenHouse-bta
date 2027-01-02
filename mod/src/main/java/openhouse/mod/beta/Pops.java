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
    private static final List<Constructor<?>> surface = new ArrayList<>(), nether = new ArrayList<>(), ground = new ArrayList<>();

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
                    (t[0].equals("ground") ? ground : t[0].equals("nether") ? nether : surface).add(k);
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

    public static boolean any_ground() { return !ground.isEmpty(); }
    private static final ThreadLocal<java.util.Map<Constructor<?>, IChunkProvider>> MADE = ThreadLocal.withInitial(java.util.HashMap::new);
    private static final ThreadLocal<java.lang.ref.WeakReference<World>> MADE_FOR = new ThreadLocal<>();

    public static void ground(World w, int cx, int cz, net.minecraft.core.world.generate.chunk.ChunkGeneratorResult r) {
        if (Dims.mine(w.dimension) || !openhouse.mod.beta.game.WorldProvider.of(w).isHellWorld) return;
        int up = LowWorld.up(w), top = w.getWorldType().getMaxY(w) + 1;
        if (MADE_FOR.get() == null || MADE_FOR.get().get() != w) { MADE.get().clear(); MADE_FOR.set(new java.lang.ref.WeakReference<>(w)); }
        for (Constructor<?> k : ground) try {
            IChunkProvider p = MADE.get().get(k);
            if (p == null) MADE.get().put(k, p = (IChunkProvider) k.newInstance(w, w.getRandomSeed()));
            holds(p, w);
            go(k, p, cx, cz, r, up, up, Math.min(top, up + 128), true);
            if (up + 128 < top) go(k, p, cx, cz, r, top - 128, up + 128, top, false);
            if (up > 0) go(k, p, cx, cz, r, 0, 0, up, false);
            holds(p, null);
        } catch (Throwable t) { Beta.log_once(k.getDeclaringClass().getSimpleName() + " ground: " + (t.getCause() != null ? t.getCause() : t)); }
    }

    private static void holds(Object p, World w) throws IllegalAccessException {
        for (Class<?> c = p.getClass(); c != null && c != Object.class; c = c.getSuperclass())
            for (Field f : c.getDeclaredFields()) if (World.class.isAssignableFrom(f.getType()) && !java.lang.reflect.Modifier.isStatic(f.getModifiers())) { f.setAccessible(true); f.set(p, w); }
    }

    private static byte[] rocks;
    private static int rock(int id) {
        byte[] t = rocks;
        if (t == null) {
            net.minecraft.core.block.Block<?>[] l = net.minecraft.core.block.Blocks.blocksList;
            t = new byte[l.length];
            for (int i = 1; i < t.length; i++) if (l[i] != null) t[i] = (byte) (l[i].getMaterial().isLiquid() ? 11 : l[i].getMaterial().isSolid() ? 1 : 0);
            for (net.minecraft.core.block.Block<?> b : new net.minecraft.core.block.Block<?>[] { net.minecraft.core.block.Blocks.NETHERRACK, net.minecraft.core.block.Blocks.COBBLE_NETHERRACK, net.minecraft.core.block.Blocks.COBBLE_NETHERRACK_CRYSTALLINE }) t[b.id()] = 87;
            t[net.minecraft.core.block.Blocks.SOULSAND.id()] = 88; t[net.minecraft.core.block.Blocks.BEDROCK.id()] = 7;
            rocks = t;
        }
        return id > 0 && id < t.length ? t[id] : 0;
    }
    private static void go(Constructor<?> k, IChunkProvider p, int cx, int cz, net.minecraft.core.world.generate.chunk.ChunkGeneratorResult r, int at, int from, int to, boolean sea) throws Exception {
        byte[] a = new byte[32768];
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) for (int y = 0; y < 128; y++) a[x << 11 | z << 7 | y] = (byte) rock(r.getBlock(x, y + at, z));
        byte[] b = a.clone();
        for (Field f : k.getDeclaringClass().getDeclaredFields()) if (f.getType() == Random.class) { f.setAccessible(true); Random h = (Random) f.get(p); if (h != null) h.setSeed(cx * 341873128712L + cz * 132897987541L); }
        k.getDeclaringClass().getMethod("ground$", int.class, int.class, byte[].class).invoke(p, cx, cz, b);
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) for (int y = from - at; y < to - at; y++) {
            int i = x << 11 | z << 7 | y, id = b[i] & 255;

            if (a[i] == b[i] || id <= 96 || !sea && y >= 60 && y <= 65) continue;
            int bta = Beta.to_bta(id, 0);
            if (bta > 0) r.setBlock(x, y + at, z, bta);
        }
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
