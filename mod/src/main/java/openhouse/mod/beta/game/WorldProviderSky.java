package openhouse.mod.beta.game;

public class WorldProviderSky extends WorldProvider {
    @Override public void registerWorldChunkManager() { worldChunkMgr = new WorldChunkManagerHell(openhouse.mod.beta.SBiome.get_plains(), 0.5, 0); worldType = 1; }
    @Override public IChunkProvider getChunkProvider() { return new ChunkProviderSky(worldObj, worldObj.getRandomSeed()); }
    @Override public float calculateCelestialAngle(long time, float f) { return 0f; }
    @Override public float[] calcSunriseSunsetColors(float a, float f) { return null; }
    @Override public net.minecraft.core.util.phys.Vec3 method_1762(float a, float f) {
        float d = MathHelper.cos(a * 3.141593f * 2f) * 2f + 0.5f;
        d = d < 0 ? 0 : d > 1 ? 1 : d;
        return openhouse.mod.beta.SVec3.make(0.502 * (d * 0.94 + 0.06), 0.502 * (d * 0.94 + 0.06), 0.627 * (d * 0.91 + 0.09));
    }
    @Override public boolean method_1763() { return false; }
    @Override public float getCloudHeight() { return 8f; }
    @Override public boolean canCoordinateBeSpawn(int x, int z) {
        int b = openhouse.mod.beta.SWorld.getFirstUncoveredBlock(worldObj, x, z);
        return b != 0 && Block.blocksList[b] != null && Block.blocksList[b].blockMaterial.getIsSolid();
    }
}
