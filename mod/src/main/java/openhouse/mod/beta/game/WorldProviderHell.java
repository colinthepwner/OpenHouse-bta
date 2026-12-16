package openhouse.mod.beta.game;

public class WorldProviderHell extends WorldProvider {
    @Override public void registerWorldChunkManager() {
        worldChunkMgr = new WorldChunkManagerHell(openhouse.mod.beta.SBiome.get_hell(), 1, 0);
        isNether = isHellWorld = hasNoSky = true;
        worldType = -1;
    }
    @Override public void generateLightBrightnessTable() {
        for (int i = 0; i <= 15; i++) { float f = 1f - i / 15f; lightBrightnessTable[i] = (1f - f) / (f * 3f + 1f) * 0.9f + 0.1f; }
    }
    @Override public float calculateCelestialAngle(long time, float f) { return 0.5f; }
    @Override public boolean canCoordinateBeSpawn(int x, int z) { int b = openhouse.mod.beta.SWorld.getFirstUncoveredBlock(worldObj, x, z); return b != Block.bedrock.blockID && b != 0; }
    @Override public boolean canRespawnHere() { return false; }
    @Override public net.minecraft.core.util.phys.Vec3 method_1762(float a, float f) { return openhouse.mod.beta.SVec3.make(0.2, 0.03, 0.03); }
}
