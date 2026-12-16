package openhouse.mod.beta;

import net.minecraft.core.entity.SpawnListEntry;
import net.minecraft.core.enums.MobCategory;
import net.minecraft.core.world.biome.Biome;
import net.minecraft.core.world.biome.Biomes;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public final class SBiome {
    private SBiome() { }

    public static Biome get_rainforest() { return Biomes.OVERWORLD_RAINFOREST; }
    public static Biome get_swampland() { return Biomes.OVERWORLD_SWAMPLAND; }
    public static Biome get_seasonalForest() { return Biomes.OVERWORLD_SEASONAL_FOREST; }
    public static Biome get_forest() { return Biomes.OVERWORLD_FOREST; }
    public static Biome get_savanna() { return Biomes.OVERWORLD_GRASSLANDS; }
    public static Biome get_shrubland() { return Biomes.OVERWORLD_SHRUBLAND; }
    public static Biome get_taiga() { return Biomes.OVERWORLD_TAIGA; }
    public static Biome get_desert() { return Biomes.OVERWORLD_DESERT; }
    public static Biome get_plains() { return Biomes.OVERWORLD_PLAINS; }
    public static Biome get_iceDesert() { return Biomes.OVERWORLD_GLACIER; }
    public static Biome get_tundra() { return Biomes.OVERWORLD_TUNDRA; }
    public static Biome get_hell() { return Biomes.NETHER_LEGACY_HELL; }
    public static Biome get_sky() { return Biomes.OVERWORLD_RETRO; }

    static Biome[] OVER, NETHER;
    static synchronized void lists() {
        if (OVER != null) return;
        List<Biome> o = new ArrayList<>(), n = new ArrayList<>();
        for (java.lang.reflect.Field f : Biomes.class.getFields()) {
            if (f.getType() != Biome.class) continue;
            try {
                Biome b = (Biome) f.get(null);
                if (b == null) continue;
                if (f.getName().startsWith("NETHER_")) n.add(b);
                else if (f.getName().startsWith("OVERWORLD_") && !f.getName().equals("OVERWORLD_HELL") && !f.getName().equals("OVERWORLD_RETRO")) o.add(b);
            } catch (IllegalAccessException ignored) { }
        }
        OVER = o.toArray(new Biome[0]); NETHER = n.toArray(new Biome[0]);
    }

    public static Biome[] overworld() { lists(); return OVER.clone(); }
    public static List<Biome> spread(Biome b) {
        lists();
        if (b == Biomes.NETHER_LEGACY_HELL) return Arrays.asList(NETHER);
        List<Biome> r = new ArrayList<>(); r.add(b);
        if (b == Biomes.OVERWORLD_FOREST) { r.add(Biomes.OVERWORLD_BIRCH_FOREST); r.add(Biomes.OVERWORLD_LEGACY_FOREST); }
        else if (b == Biomes.OVERWORLD_PLAINS) { r.add(Biomes.OVERWORLD_MEADOW); r.add(Biomes.OVERWORLD_LEGACY_PLAINS); }
        else if (b == Biomes.OVERWORLD_GRASSLANDS) { r.add(Biomes.OVERWORLD_OUTBACK); r.add(Biomes.OVERWORLD_OUTBACK_GRASSY); r.add(Biomes.OVERWORLD_CAATINGA); r.add(Biomes.OVERWORLD_CAATINGA_PLAINS); r.add(Biomes.OVERWORLD_LEGACY_SAVANNA); }
        else if (b == Biomes.OVERWORLD_SWAMPLAND) { r.add(Biomes.OVERWORLD_SWAMPLAND_MUDDY); r.add(Biomes.OVERWORLD_LEGACY_SWAMPLAND); }
        else if (b == Biomes.OVERWORLD_TAIGA) { r.add(Biomes.OVERWORLD_BOREAL_FOREST); r.add(Biomes.OVERWORLD_LEGACY_TAIGA); }
        else if (b == Biomes.OVERWORLD_RAINFOREST) r.add(Biomes.OVERWORLD_LEGACY_RAINFOREST);
        else if (b == Biomes.OVERWORLD_SEASONAL_FOREST) r.add(Biomes.OVERWORLD_LEGACY_SEASONAL_FOREST);
        else if (b == Biomes.OVERWORLD_SHRUBLAND) r.add(Biomes.OVERWORLD_LEGACY_SHRUBLAND);
        else if (b == Biomes.OVERWORLD_DESERT) r.add(Biomes.OVERWORLD_LEGACY_DESERT);
        else if (b == Biomes.OVERWORLD_TUNDRA) r.add(Biomes.OVERWORLD_LEGACY_TUNDRA);
        return r;
    }

    static final java.util.Map<Biome, Biome> BACK = new java.util.HashMap<>();

    public static synchronized Biome beta(Biome b) {
        if (BACK.isEmpty()) {
            for (Biome m : new Biome[] { get_rainforest(), get_swampland(), get_seasonalForest(), get_forest(), get_savanna(), get_shrubland(), get_taiga(), get_desert(), get_plains(), get_tundra(), get_hell() })
                for (Biome x : spread(m)) BACK.putIfAbsent(x, m);
        }
        return BACK.getOrDefault(b, b);
    }

    public static List<SpawnListEntry> get_spawnableMonsterList(Biome b) { return new Spawns(b, MobCategory.MONSTER); }
    public static List<SpawnListEntry> get_spawnableCreatureList(Biome b) { return new Spawns(b, MobCategory.CREATURE); }
    public static List<SpawnListEntry> get_spawnableWaterCreatureList(Biome b) { return new Spawns(b, MobCategory.WATER_CREATURE); }

    static final class Spawns extends java.util.AbstractList<SpawnListEntry> {
        final Biome b; final MobCategory t; final List<SpawnListEntry> l;
        Spawns(Biome b, MobCategory t) { this.b = b; this.t = t; l = b.getSpawnableList(t); }
        @Override public int size() { return l.size(); }
        @Override public SpawnListEntry get(int i) { return l.get(i); }
        @Override public SpawnListEntry set(int i, SpawnListEntry e) { SpawnListEntry o = remove(i); add(i, e); return o; }
        @Override public SpawnListEntry remove(int i) {
            SpawnListEntry o = l.remove(i);
            for (Biome x : spread(b)) if (x != b) x.getSpawnableList(t).removeIf(e -> e.entityClass == o.entityClass);
            return o;
        }
        @Override public void add(int i, SpawnListEntry e) {
            for (Biome x : spread(b)) {
                SpawnListEntry n = new SpawnListEntry(e.entityClass, e.spawnFrequency * heft(x, t));
                if (x == b) l.add(i, n); else x.getSpawnableList(t).add(n);
            }
        }
    }

    static final java.util.Map<Biome, Integer> HEFT = new java.util.HashMap<>();
    public static synchronized int heft(Biome b, MobCategory t) {
        if (t != MobCategory.CREATURE) return 1;
        return HEFT.computeIfAbsent(b, k -> {
            for (net.minecraft.core.entity.SpawnListEntry e : b.getSpawnableList(t)) if (e.entityClass == net.minecraft.core.entity.animal.MobPig.class) return Math.max(1, Math.round(e.spawnFrequency / 10f));
            return 1;
        });
    }
    private static final java.util.Map<Biome, byte[]> MADE = new java.util.concurrent.ConcurrentHashMap<>();

    public static Biome make() { Biome b = new Biome("beta_" + Beta.mod); own(b); return b; }
    private static byte[] own(Biome b) { return MADE.computeIfAbsent(b, k -> new byte[] { 2, 3 }); }
    public static void set_topBlock(Biome b, byte n) { own(b)[0] = n; }
    public static void set_fillerBlock(Biome b, byte n) { own(b)[1] = n; }
    private static final java.util.Map<Biome, String> NAMES = new java.util.concurrent.ConcurrentHashMap<>();
    public static Biome setBiomeName(Biome b, String s) { NAMES.put(b, s); openhouse.mod.beta.ml.ModLoader.AddLocalization(b.translationKey + ".name", s); return b; }

    static final String[] BETA = { "Rainforest", "Swampland", "Seasonal Forest", "Forest", "Savanna", "Shrubland", "Taiga", "Desert", "Plains", "Ice Desert", "Tundra", "Hell", "Sky" };
    public static String get_biomeName(Biome b) {
        String s = NAMES.get(b);
        if (s != null) return s;
        Biome m = beta(b); Biome[] of = { get_rainforest(), get_swampland(), get_seasonalForest(), get_forest(), get_savanna(), get_shrubland(), get_taiga(), get_desert(), get_plains(), get_iceDesert(), get_tundra(), get_hell(), get_sky() };
        for (int i = 0; i < of.length; i++) if (of[i] == m) return BETA[i];
        return openhouse.mod.beta.ml.ModLoader.translate(b.translationKey + ".name");
    }
    public static void set_biomeName(Biome b, String s) { setBiomeName(b, s); }
    public static Biome setColor(Biome b, int c) { b.color = c; return b; }
    public static byte get_topBlock(Biome b) { return MADE.containsKey(b) ? own(b)[0] : id(b.getSurfaceProperties() == null ? null : b.getSurfaceProperties().getTopBlock(), 2); }
    public static byte get_fillerBlock(Biome b) { return MADE.containsKey(b) ? own(b)[1] : id(b.getSurfaceProperties() == null ? null : b.getSurfaceProperties().getFillerBlock(), 3); }
    static byte id(net.minecraft.core.block.Block<?> b, int none) { int n = b == null ? 0 : Beta.to_beta(b.id()); return (byte) (n == 0 ? none : n); }

    private static final java.util.Map<Biome, Integer> LEAF = new java.util.concurrent.ConcurrentHashMap<>();
    public static int get_field_892(Biome b) { return LEAF.getOrDefault(b, 5169201); }
    public static Biome method_788(Biome b, int c) { LEAF.put(b, c); return b; }
    @SuppressWarnings("unchecked")
    public static Biome setEnableSnow(Biome b) { return b.withTags(net.minecraft.core.world.biome.BiomeTags.HAS_SURFACE_SNOW); }
    public static Biome setDisableRain(Biome b) { return b.withBlockedWeathers(net.minecraft.core.world.weather.Weathers.OVERWORLD_RAIN, net.minecraft.core.world.weather.Weathers.OVERWORLD_STORM); }
    public static boolean get_enableRain(Biome b) { return canSpawnLightningBolt(b); }
    public static void set_enableRain(Biome b, boolean on) { if (!on) setDisableRain(b); }
    public static boolean getEnableSnow(Biome b) { return b.hasTag(net.minecraft.core.world.biome.BiomeTags.HAS_SURFACE_SNOW); }
    public static boolean canSpawnLightningBolt(Biome b) { return !b.blockedWeathers.contains(net.minecraft.core.world.weather.Weathers.OVERWORLD_RAIN); }
    public static int getSkyColorByTemp(Biome b, float t) {
        t = Math.max(-1f, Math.min(1f, t / 3f));
        return java.awt.Color.getHSBColor(0.62222224f - t * 0.05f, 0.5f + t * 0.1f, 1f).getRGB();
    }

    public static Biome getBiomeFromLookup(double t, double h) { return getBiome((float) t, (float) h); }
    public static Biome getBiome(float t, float h) {
        h *= t;
        if (t < 0.1f) return get_tundra();
        if (h < 0.2f) return t < 0.5f ? get_tundra() : t < 0.95f ? get_savanna() : get_desert();
        if (h > 0.5f && t < 0.7f) return get_swampland();
        if (t < 0.5f) return get_taiga();
        if (t < 0.97f) return h < 0.35f ? get_shrubland() : get_forest();
        return h < 0.45f ? get_plains() : h < 0.9f ? get_seasonalForest() : get_rainforest();
    }

    public static openhouse.mod.beta.game.WorldGenerator getRandomWorldGenForTrees(Biome b, java.util.Random r) {
        net.minecraft.core.world.generate.feature.WorldFeature f = b.getTreeFeature(r);
        return new openhouse.mod.beta.game.WorldGenerator() {
            @Override public boolean generate(net.minecraft.core.world.World w, java.util.Random q, int x, int y, int z) { return f != null && f.place(w, q, new net.minecraft.core.world.pos.TilePos(x, y, z)); }
        };
    }

    public static final class Cat {
        private Cat() { }
        public static MobCategory get_monster() { return MobCategory.MONSTER; }
        public static MobCategory get_creature() { return MobCategory.CREATURE; }
        public static openhouse.mod.beta.game.Material getCreatureMaterial(MobCategory c) { return openhouse.mod.beta.game.Material.of(c.getSpawnMaterial()); }
        public static MobCategory get_waterCreature() { return MobCategory.WATER_CREATURE; }
    }
}
