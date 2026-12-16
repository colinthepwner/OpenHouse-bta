package openhouse.mod.beta.game;

import net.minecraft.core.data.registry.Registries;
import net.minecraft.core.enums.MobCategory;
import net.minecraft.core.world.biome.Biome;
import net.minecraft.core.world.biome.Biomes;
import openhouse.mod.beta.Beta;
import openhouse.mod.beta.SBiome;

import java.util.Random;

public class BiomeGenBase extends Biome {
    public static int n;
    public BiomeGenBase() {
        super(openhouse.vt.BetaTex.ns(Beta.mod) + "." + n++);
        getSpawnableList(MobCategory.AMBIENT).clear();
        String key = openhouse.vt.BetaTex.ns(Beta.mod) + ":" + getClass().getSimpleName().toLowerCase(java.util.Locale.ROOT), k = key;
        for (int i = 2; Registries.BIOMES.getItem(k) != null; i++) k = key + "_" + i;
        Biomes.register(k, this);
    }
    public int getSkyColorByTemp(float t) { return SBiome.getSkyColorByTemp(this, t); }
    @Override public int getSkyColor(float t) { return getSkyColorByTemp(t); }
    public WorldGenerator getRandomWorldGenForTrees(Random r) { return SBiome.getRandomWorldGenForTrees(this, r); }
}
