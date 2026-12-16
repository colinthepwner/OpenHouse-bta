package openhouse.mod.beta.game;

import net.minecraft.core.block.Blocks;
import net.minecraft.core.block.entity.TileEntity;
import net.minecraft.core.entity.Entity;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.enums.LightLayer;
import net.minecraft.core.sound.SoundCategory;
import net.minecraft.core.util.helper.LightIndexHelper;
import net.minecraft.core.util.helper.Side;
import net.minecraft.core.util.phys.AABB;
import net.minecraft.core.world.Dimension;
import net.minecraft.core.world.World;
import net.minecraft.core.world.biome.Biome;
import net.minecraft.core.world.biome.Biomes;
import net.minecraft.core.world.save.DimensionData;
import net.minecraft.core.world.save.LevelData;
import net.minecraft.core.world.save.LevelStorage;
import net.minecraft.core.world.settings.WorldConfiguration;

import openhouse.mod.beta.Beta;
import openhouse.mod.beta.SWorld;

import org.joml.primitives.AABBdc;

import java.util.ArrayList;
import java.util.List;

public abstract class BetaWorld extends World {
    public final boolean up;

    public BetaWorld(ISaveHandler s, String name, WorldProvider p, long seed) {
        super(Dimension.OVERWORLD, null, null, new LevelData(seed, name), new DimensionData(Dimension.OVERWORLD, new WorldConfiguration()));
        World w = real();
        isClientSide = w != null && w.isClientSide;
        up = true;
    }
    public BetaWorld(ISaveHandler s, String name, long seed) { this(s, name, (WorldProvider) null, seed); }
    public BetaWorld(ISaveHandler s, String name, long seed, WorldProvider p) { this(s, name, p, seed); }

    public BetaWorld(World here, WorldProvider p) {
        this(null, "", p, here == null ? 0 : here.getRandomSeed());
        openhouse.mod.beta.Dims.world_of(here, p);
        if (p != null) p.take(this);
    }

    public static BetaWorld empty(Class<? extends BetaWorld> c) { return openhouse.mod.beta.Peek.blank(c, new BetaWorld(null, "", 0L) { }); }

    static World real() {
        Minecraft mc = Minecraft.theMinecraft;
        return mc == null ? null : mc.field_2804 != null ? mc.field_2804 : mc.field_2806 == null ? null : mc.field_2806.world;
    }

    public int beta_getBlockId(int x, int y, int z) { return 0; }
    public int beta_getBlockMetadata(int x, int y, int z) { return 0; }
    public TileEntity beta_getBlockTileEntity(int x, int y, int z) { return null; }
    public void beta_setBlockTileEntity(int x, int y, int z, TileEntity t) { }
    public void beta_removeBlockTileEntity(int x, int y, int z) { }
    public boolean beta_setBlock(int x, int y, int z, int id) { return false; }
    public boolean beta_setBlockAndMetadata(int x, int y, int z, int id, int meta) { return false; }
    public boolean beta_setBlockMetadata(int x, int y, int z, int meta) { return false; }
    public boolean beta_blockExists(int x, int y, int z) { return true; }
    public int beta_getLightValue(int x, int y, int z) { return beta_getBlockLightValue(x, y, z); }
    public int beta_getBlockLightValue(int x, int y, int z) { return beta_getBlockLightValue_do(x, y, z, true); }
    public int beta_getBlockLightValue_do(int x, int y, int z, boolean near) { return 15; }
    public float beta_getBrightness(int x, int y, int z, int min) { return ramp(Math.max(min, beta_getLightValue(x, y, z))); }
    public float beta_getLightBrightness(int x, int y, int z) { return ramp(beta_getLightValue(x, y, z)); }
    private float ramp(int n) { return getWorldType().getBrightnessRamp()[Math.max(0, Math.min(15, n))]; }
    public int beta_getHeightValue(int x, int z) { return 0; }
    public boolean beta_canBlockSeeTheSky(int x, int y, int z) { return true; }
    public void beta_markBlockNeedsUpdate(int x, int y, int z) { }
    public void beta_markBlocksDirty(int x0, int y0, int z0, int x1, int y1, int z1) { }
    public void beta_notifyBlockChange(int x, int y, int z, int id) { super.notifyBlockChange(at(x, y, z), bta(id, 0)); }
    public void beta_notifyBlocksOfNeighborChange(int x, int y, int z, int id) { super.notifyBlocksOfNeighborChange(at(x, y, z), bta(id, 0)); }
    public void beta_scheduleBlockUpdate(int x, int y, int z, int id, int delay) { }
    public void beta_tick() { }
    public long beta_getWorldTime() { World w = real(); return w == null ? 0 : w.getWorldTime(); }
    public boolean beta_entityJoinedWorld(Entity e) { return false; }
    public void beta_spawnParticle(String s, double x, double y, double z, double vx, double vy, double vz) { }
    public void beta_playSoundEffect(double x, double y, double z, String s, float vol, float pitch) { }
    public List beta_getEntitiesWithinAABBExcludingEntity(Entity e, AABB b) { return new ArrayList<>(); }
    public List beta_getEntitiesWithinAABB(Class c, AABB b) { return new ArrayList<>(); }
    public boolean beta_canBlockBePlacedAt(int id, int x, int y, int z, boolean no_ents, int side) { return beta_getBlockId(x, y, z) == 0; }
    public void beta_method_173(Player p, int ev, int x, int y, int z, int data) { }
    public WorldChunkManager beta_getWorldChunkManager() { return null; }
    public IChunkProvider beta_getChunkProvider() { return null; }
    public void beta_calculateInitialSkylight() { }
    public void beta_method_203(int x, int y, int z, TileEntity t) { }

    static net.minecraft.core.world.pos.TilePos at(int x, int y, int z) { return new net.minecraft.core.world.pos.TilePos(x, y, z); }
    static net.minecraft.core.block.Block<?> bta(int id, int meta) {
        int n = id <= 0 ? 0 : Beta.to_bta(id, meta);
        net.minecraft.core.block.Block<?> b = n > 0 && n < Blocks.blocksList.length ? Blocks.blocksList[n] : null;
        return b == null ? Blocks.AIR : b;
    }
    private static int beta(net.minecraft.core.block.Block<?> b) { return b == null ? 0 : Beta.to_beta(b.id()); }

    @Override public net.minecraft.core.block.Block<?> getBlockType(net.minecraft.core.world.pos.TilePosc p) {
        int id = up ? beta_getBlockId(p.x(), p.y(), p.z()) : 0;
        return id == 0 ? Blocks.AIR : bta(id, beta_getBlockMetadata(p.x(), p.y(), p.z()));
    }
    @Override public int getBlockData(net.minecraft.core.world.pos.TilePosc p) {
        int id = beta_getBlockId(p.x(), p.y(), p.z());
        return id == 0 ? 0 : Beta.to_bta_meta(id, beta_getBlockMetadata(p.x(), p.y(), p.z()));
    }
    @Override public net.minecraft.core.block.material.Material getBlockMaterial(net.minecraft.core.world.pos.TilePosc p) { return getBlockType(p).getMaterial(); }
    @Override public TileEntity getTileEntity(net.minecraft.core.world.pos.TilePosc p) { return beta_getBlockTileEntity(p.x(), p.y(), p.z()); }
    @Override public void setTileEntity(net.minecraft.core.world.pos.TilePosc p, TileEntity t) { beta_setBlockTileEntity(p.x(), p.y(), p.z(), t); }
    @Override public void removeTileEntity(net.minecraft.core.world.pos.TilePosc p) { beta_removeBlockTileEntity(p.x(), p.y(), p.z()); }
    @Override public boolean setBlockTypeDataRaw(net.minecraft.core.world.pos.TilePosc p, net.minecraft.core.block.Block<?> b, int data) { return setBlockTypeData(p, b, data); }
    @Override public boolean setBlockType(net.minecraft.core.world.pos.TilePosc p, net.minecraft.core.block.Block<?> b) { return beta_setBlock(p.x(), p.y(), p.z(), beta(b)); }
    @Override public boolean setBlockTypeData(net.minecraft.core.world.pos.TilePosc p, net.minecraft.core.block.Block<?> b, int data) {
        return beta_setBlockAndMetadata(p.x(), p.y(), p.z(), beta(b), b == null ? 0 : Beta.to_beta_meta(b.id(), data));
    }
    @Override public boolean setBlockTypeDataEntity(net.minecraft.core.world.pos.TilePosc p, net.minecraft.core.block.Block<?> b, int data, TileEntity t) {
        boolean r = setBlockTypeData(p, b, data);
        if (t != null) setTileEntity(p, t);
        return r;
    }
    @Override public boolean setBlockTypeEntity(net.minecraft.core.world.pos.TilePosc p, net.minecraft.core.block.Block<?> b, TileEntity t) { return setBlockTypeDataEntity(p, b, 0, t); }
    @Override public boolean setBlockData(net.minecraft.core.world.pos.TilePosc p, int data) { return beta_setBlockMetadata(p.x(), p.y(), p.z(), Beta.to_beta_meta(getBlockType(p).id(), data)); }
    @Override public void markBlockNeedsUpdate(net.minecraft.core.world.pos.TilePosc p) { beta_markBlockNeedsUpdate(p.x(), p.y(), p.z()); }
    @Override public void markBlockDirty(net.minecraft.core.world.pos.TilePosc p) { beta_markBlocksDirty(p.x(), p.y(), p.z(), p.x(), p.y(), p.z()); }
    @Override public void markBlocksDirty(net.minecraft.core.world.pos.TilePosc a, net.minecraft.core.world.pos.TilePosc b) { beta_markBlocksDirty(a.x(), a.y(), a.z(), b.x(), b.y(), b.z()); }
    @Override public void markBlocksDirtyVertical(int x, int z, int y0, int y1) { }
    @Override public void notifyBlockChange(net.minecraft.core.world.pos.TilePosc p, net.minecraft.core.block.Block<?> b) { beta_notifyBlockChange(p.x(), p.y(), p.z(), beta(b)); }
    @Override public void notifyBlocksOfNeighborChange(net.minecraft.core.world.pos.TilePosc p, net.minecraft.core.block.Block<?> b) { beta_notifyBlocksOfNeighborChange(p.x(), p.y(), p.z(), beta(b)); }
    @Override public void scheduleBlockUpdate(net.minecraft.core.world.pos.TilePosc p, net.minecraft.core.block.Block<?> b, long delay) { beta_scheduleBlockUpdate(p.x(), p.y(), p.z(), beta(b), (int) delay); }

    @Override public boolean isBlockLoaded(net.minecraft.core.world.pos.TilePosc p) { return beta_blockExists(p.x(), p.y(), p.z()); }
    @Override public boolean areBlocksLoaded(net.minecraft.core.world.pos.TilePosc p, int r) { return true; }
    @Override public boolean areBlocksLoaded(net.minecraft.core.world.pos.TilePosc a, net.minecraft.core.world.pos.TilePosc b) { return true; }
    @Override public boolean isChunkLoaded(net.minecraft.core.world.pos.ChunkPosc p) { return true; }
    @Override public net.minecraft.core.world.chunk.Chunk getChunk(net.minecraft.core.world.pos.ChunkPosc p, boolean now) { return new net.minecraft.core.world.chunk.EmptyChunk(this, p.x(), p.z()); }
    @Override public net.minecraft.core.world.chunk.Chunk getChunk(net.minecraft.core.world.pos.ChunkPosc p) { return getChunk(p, false); }
    @Override public net.minecraft.core.world.chunk.Chunk getChunk(net.minecraft.core.world.pos.TilePosc p) { return getChunk(new net.minecraft.core.world.pos.ChunkPos(p), false); }
    @Override public int getHeightValue(int x, int z) { return beta_getHeightValue(x, z); }
    @Override public boolean canBlockSeeSky(net.minecraft.core.world.pos.TilePosc p) { return beta_canBlockSeeTheSky(p.x(), p.y(), p.z()); }
    @Override public boolean canLoadedBlockSeeSky(net.minecraft.core.world.pos.TilePosc p) { return canBlockSeeSky(p); }
    @Override public int getFullBlockLightValue(net.minecraft.core.world.pos.TilePosc p) { return beta_getBlockLightValue(p.x(), p.y(), p.z()); }
    @Override public int getBlockLightValue(net.minecraft.core.world.pos.TilePosc p) { return beta_getLightValue(p.x(), p.y(), p.z()); }
    @Override public int getSavedLightValue(LightLayer l, net.minecraft.core.world.pos.TilePosc p) { return l == LightLayer.Sky ? sky(p) : 0; }

    private int sky(net.minecraft.core.world.pos.TilePosc p) { World w = real(); return Math.max(0, Math.min(15, beta_getLightValue(p.x(), p.y(), p.z()) + (w == null ? 0 : w.skyDarken))); }
    @Override public byte getSavedLightIndex(net.minecraft.core.world.pos.TilePosc p) { return LightIndexHelper.lightIndex2i(sky(p), 0); }
    @Override public void setLightValue(LightLayer l, net.minecraft.core.world.pos.TilePosc p, int n) { }
    @Override public float getBrightness(net.minecraft.core.world.pos.TilePosc p, int min) { return beta_getBrightness(p.x(), p.y(), p.z(), min); }
    @Override public float getLightBrightness(net.minecraft.core.world.pos.TilePosc p) { return beta_getLightBrightness(p.x(), p.y(), p.z()); }
    @Override public void scheduleLightingUpdate(LightLayer l, net.minecraft.core.world.pos.TilePos p) { }
    @Override public void scheduleLightingUpdate(LightLayer l, net.minecraft.core.world.pos.TilePos a, net.minecraft.core.world.pos.TilePos b) { }
    @Override public void updateSkyBrightness() { }

    @Override public double getBlockTemperature(net.minecraft.core.world.pos.TilePosc p) { return 0.5; }
    @Override public double getBlockHumidity(net.minecraft.core.world.pos.TilePosc p) { return 0.5; }
    @Override public double getBlockVariety(net.minecraft.core.world.pos.TilePosc p) { return 0.5; }
    @Override public Biome getBlockBiome(net.minecraft.core.world.pos.TilePosc p) { return Biomes.OVERWORLD_PLAINS; }
    @Override public boolean isBlockBeingRainedOn(net.minecraft.core.world.pos.TilePosc p) { return false; }

    @Override public void tick() { beta_tick(); }
    @Override public long getWorldTime() { return up ? beta_getWorldTime() : 0; }
    @Override public boolean entityJoinedWorld(Entity e) { return beta_entityJoinedWorld(e); }
    @Override public List<Entity> getEntitiesWithinAABBExcludingEntity(Entity e, AABBdc b) { return beta_getEntitiesWithinAABBExcludingEntity(e, SWorld.bb(b)); }
    @Override public <T extends Entity> List<T> getEntitiesWithinAABB(Class<T> c, AABBdc b) { return beta_getEntitiesWithinAABB(c, SWorld.bb(b)); }
    @Override public List<Entity> getCollidableEntitiesWithinAABB(AABBdc b) { return new ArrayList<>(); }
    @Override public void spawnParticle(String s, double x, double y, double z, double vx, double vy, double vz, int data, double far, boolean server) { beta_spawnParticle(s, x, y, z, vx, vy, vz); }
    @Override public void spawnParticle(String s, double x, double y, double z, double vx, double vy, double vz, int data, boolean server) { beta_spawnParticle(s, x, y, z, vx, vy, vz); }
    @Override public void playSoundEffect(Entity p, SoundCategory c, double x, double y, double z, String s, float vol, float pitch) { beta_playSoundEffect(x, y, z, s, vol, pitch); }
    @Override public void playSoundEffectAtTile(Entity p, SoundCategory c, net.minecraft.core.world.pos.TilePosc t, String s, float vol, float pitch) { beta_playSoundEffect(t.x() + 0.5, t.y() + 0.5, t.z() + 0.5, s, vol, pitch); }
    @Override public boolean canBlockIdBePlacedAt(int id, net.minecraft.core.world.pos.TilePosc p, boolean no_ents, Side s) { return beta_canBlockBePlacedAt(Beta.to_beta(id), p.x(), p.y(), p.z(), no_ents, s == null ? 1 : s.id); }
    @Override public void playBlockEvent(net.minecraft.core.world.pos.TilePosc p, int ev, int data) { beta_method_173(null, ev, p.x(), p.y(), p.z(), data); }
    @Override public void playBlockEvent(Player who, net.minecraft.core.world.pos.TilePosc p, int ev, int data) { beta_method_173(who, ev, p.x(), p.y(), p.z(), data); }
    @Override public void setLightningFlicker(int n) { }
    @Override public boolean canMineBlock(Player p, net.minecraft.core.world.pos.TilePosc t) { return true; }
    @Override public void checkSessionLock() { }
    @Override public void saveWorld(boolean now, net.minecraft.core.world.ProgressListener l, boolean data) { }

    @Override public net.minecraft.core.world.chunk.provider.ChunkProvider createChunkProvider(LevelStorage s) { return new NoChunks(this); }
    private static final class NoChunks implements net.minecraft.core.world.chunk.provider.ChunkProvider {
        final World w;
        NoChunks(World w) { this.w = w; }
        public boolean isChunkLoaded(net.minecraft.core.world.pos.ChunkPosc p) { return true; }
        public net.minecraft.core.world.chunk.Chunk provideChunk(net.minecraft.core.world.pos.ChunkPosc p, boolean now) { return w.getChunk(p, now); }
        public net.minecraft.core.world.chunk.Chunk prepareChunk(net.minecraft.core.world.pos.ChunkPosc p, boolean now) { return w.getChunk(p, now); }
        public void regenerateChunk(net.minecraft.core.world.pos.ChunkPosc p) { }
        public void populate(net.minecraft.core.world.pos.ChunkPosc p) { }
        public void setCurrentChunkOver(net.minecraft.core.world.pos.ChunkPosc p) { }
        public boolean saveChunks(boolean now, net.minecraft.core.world.ProgressListener l) { return true; }
        public boolean tick() { return false; }
        public boolean canSave() { return false; }
        public String getInfoString() { return "nothing"; }
        public void unloadAllChunks() { }
    }
}
