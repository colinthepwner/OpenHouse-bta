package openhouse.mod.beta.game;

import net.minecraft.core.util.phys.Vec3;
import net.minecraft.core.world.Dimension;
import net.minecraft.core.world.World;
import openhouse.mod.beta.Dims;
import openhouse.mod.beta.SVec3;
import openhouse.mod.beta.SWorld;

import java.util.Map;
import java.util.WeakHashMap;

public class WorldProvider {
    public static final Map<World, WorldProvider> MADE = new WeakHashMap<>();

    public World worldObj;
    public boolean isNether, isHellWorld, hasNoSky;
    public float[] lightBrightnessTable = new float[16];
    public int worldType;
    public WorldChunkManager worldChunkMgr;
    public final float[] colorsSunriseSunset = new float[4];

    public WorldProvider() { }

    public static WorldProvider of(World w) {
        WorldProvider p;
        synchronized (MADE) { p = MADE.get(w); }
        if (p != null) return p;
        if (w != null) p = Dims.make(w);
        if (p == null) {
            Dimension d = w == null ? null : w.dimension;
            boolean nether = d == Dimension.NETHER;
            p = nether ? new WorldProviderHell() : new WorldProviderSurface();
            p.worldObj = w;
            if (w != null) p.worldChunkMgr = WorldChunkManager.of(w);
            p.isNether = p.isHellWorld = p.hasNoSky = nether;
            p.worldType = nether ? -1 : d == Dimension.OVERWORLD || d == null ? 0 : d.id;
            p.generateLightBrightnessTable();
        }
        synchronized (MADE) { WorldProvider o = MADE.putIfAbsent(w, p); return o != null ? o : p; }
    }

    final void take(World w) { synchronized (MADE) { MADE.put(w, this); } registerWorld(w); }
    public final void registerWorld(World w) { worldObj = w; registerWorldChunkManager(); generateLightBrightnessTable(); }
    public void registerWorldChunkManager() { worldChunkMgr = new WorldChunkManager(worldObj); }
    public void generateLightBrightnessTable() {
        for (int i = 0; i <= 15; i++) { float f = 1f - i / 15f; lightBrightnessTable[i] = (1f - f) / (f * 3f + 1f) * 0.95f + 0.05f; }
    }
    public IChunkProvider getChunkProvider() { return IChunkProvider.of(worldObj); }
    public static WorldProvider getProviderForDimension(int n) {
        openhouse.mod.beta.ml.DimensionBase d = openhouse.mod.beta.ml.DimensionBase.getDimByNumber(n);
        return d == null ? null : d.getWorldProvider();
    }

    public float calculateCelestialAngle(long time, float f) {
        float a = ((int) (time % 24000L) + f) / 24000.0F - 0.25F;
        if (a < 0) a++;
        if (a > 1) a--;
        return a + (1.0F - (float) ((Math.cos(a * Math.PI) + 1.0) / 2.0) - a) / 3.0F;
    }
    public float[] calcSunriseSunsetColors(float a, float f) {
        float c = MathHelper.cos(a * 3.141593f * 2f);
        if (c < -0.4f || c > 0.4f) return null;
        float t = c / 0.4f * 0.5f + 0.5f, s = 1f - (1f - MathHelper.sin(t * 3.141593f)) * 0.99f;
        colorsSunriseSunset[0] = t * 0.3f + 0.7f; colorsSunriseSunset[1] = t * t * 0.7f + 0.2f; colorsSunriseSunset[2] = 0.2f; colorsSunriseSunset[3] = s * s;
        return colorsSunriseSunset;
    }

    public Vec3 method_1762(float a, float f) {
        float d = MathHelper.cos(a * 3.141593f * 2f) * 2f + 0.5f;
        d = d < 0 ? 0 : d > 1 ? 1 : d;
        return SVec3.make(0.7529412 * (d * 0.94 + 0.06), 0.8470588 * (d * 0.94 + 0.06), d * 0.91 + 0.09);
    }

    public boolean method_1763() { return true; }
    public float getCloudHeight() { return 108f; }
    public boolean canRespawnHere() { return true; }
    public boolean canCoordinateBeSpawn(int x, int z) { return worldObj == null || SWorld.getFirstUncoveredBlock(worldObj, x, z) == Block.sand.blockID; }
}
