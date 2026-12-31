package openhouse.mod.beta;

import net.minecraft.core.block.Block;
import net.minecraft.core.block.entity.TileEntity;
import net.minecraft.core.entity.Entity;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.sound.SoundCategory;
import net.minecraft.core.util.phys.AABB;
import net.minecraft.core.world.World;
import net.minecraft.core.world.WorldSource;
import net.minecraft.core.world.pos.TilePos;
import org.joml.primitives.AABBd;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public final class SWorld {
    private SWorld() { }

    public static void load(WorldSource ws, int x, int z) {
        if (!(ws instanceof World)) return;
        World w = (World) ws;
        if (w.isClientSide || w.isChunkLoaded(x >> 4, z >> 4) || openhouse.mod.beta.ml.ModLoader.GEN.get() > 0) return;
        try { w.getChunkProvider().prepareChunk(new net.minecraft.core.world.pos.ChunkPos(x >> 4, z >> 4), true); }
        catch (Throwable t) { Beta.log_once("loading chunk " + (x >> 4) + "," + (z >> 4) + " for a mod: " + t); }
    }
    public static int getBlockId(WorldSource w, int x, int y, int z) { load(w, x, z); return Beta.to_beta(w.getBlockId(x, y, z)); }
    public static int getBlockMetadata(WorldSource w, int x, int y, int z) { load(w, x, z);
        int id = w.getBlockId(x, y, z);
        return Beta.to_beta_meta(id, w.getBlockMetadata(x, y, z));
    }
    public static openhouse.mod.beta.game.Material getBlockMaterial(WorldSource w, int x, int y, int z) {
        net.minecraft.core.block.material.Material m = w.getBlockMaterial(x, y, z);

        for (Object q : openhouse.mod.beta.game.Material.mixed) if (q == m) {
            openhouse.mod.beta.game.Material own = openhouse.mod.beta.game.Material.own(w.getBlockId(x, y, z));
            if (own != null) return own;
            break;
        }
        return openhouse.mod.beta.game.Material.of(m);
    }
    public static boolean isAirBlock(WorldSource w, int x, int y, int z) { return w.getBlockId(x, y, z) == 0; }
    public static boolean isAirBlock(World w, int x, int y, int z) { return w.isAirBlock(x, y, z); }
    public static boolean isBlockOpaqueCube(WorldSource w, int x, int y, int z) {
        Block<?> b = w.getBlock(x, y, z);
        return b != null && b.isSolidRender();
    }
    public static boolean isBlockNormalCube(WorldSource w, int x, int y, int z) { return w.isBlockNormalCube(x, y, z); }
    public static TileEntity getBlockTileEntity(WorldSource w, int x, int y, int z) { load(w, x, z); return w.getTileEntity(x, y, z); }
    public static float getBrightness(WorldSource w, int x, int y, int z, int min) { return Light.on() ? Light.at(w, x, y, z, min) : w.getBrightness(x, y, z, min); }
    public static float getLightBrightness(WorldSource w, int x, int y, int z) { return Light.on() ? Light.at(w, x, y, z, 0) : w.getLightBrightness(x, y, z); }
    public static boolean blockExists(World w, int x, int y, int z) { return y >= 0 && y < 256 && w.isChunkLoaded(x >> 4, z >> 4); }
    public static boolean checkChunksExist(World w, int x0, int y0, int z0, int x1, int y1, int z1) { return w.areBlocksLoaded(x0, y0, z0, x1, y1, z1); }
    public static int getBlockLightValue(World w, int x, int y, int z) { return w.getBlockLightValue(x, y, z); }
    public static int getBlockLightValue_do(World w, int x, int y, int z, boolean first) {
        if (first) return w.getBlockLightValue(x, y, z);
        if (y < 0 || !w.isBlockLoaded(new net.minecraft.core.world.pos.TilePos(x, 0, z))) return 0;
        return w.getChunk(new net.minecraft.core.world.pos.TilePos(x, y, z)).getRawSkyLightLevel(new net.minecraft.core.world.pos.ChunkTilePos(x & 15, Math.min(y, w.getHeightBlocks() - 1), z & 15), w.skyDarken);
    }
    public static int getFullBlockLightValue(World w, int x, int y, int z) { return w.getFullBlockLightValue(x, y, z); }
    public static boolean canBlockSeeTheSky(World w, int x, int y, int z) { return w.canBlockSeeTheSky(x, y, z); }
    public static int getHeightValue(World w, int x, int z) { return w.getHeightValue(x, z); }
    public static int getFirstUncoveredBlock(World w, int x, int z) { return Beta.to_beta(w.getTopBlock(x, z)); }

    public static boolean setBlock(World w, int x, int y, int z, int id) { load(w, x, z); return w.setBlock(x, y, z, Beta.to_bta(id, 0)); }
    public static boolean setBlockWithNotify(World w, int x, int y, int z, int id) { load(w, x, z); return w.setBlockWithNotify(x, y, z, Beta.to_bta(id, 0)); }
    public static boolean setBlockAndMetadata(World w, int x, int y, int z, int id, int meta) { load(w, x, z);
        return w.setBlockAndMetadata(x, y, z, Beta.to_bta(id, meta), Beta.to_bta_meta(id, meta));
    }
    public static boolean setBlockAndMetadataWithNotify(World w, int x, int y, int z, int id, int meta) { load(w, x, z);
        return w.setBlockAndMetadataWithNotify(x, y, z, Beta.to_bta(id, meta), Beta.to_bta_meta(id, meta));
    }

    public static boolean setBlockMetadata(World w, int x, int y, int z, int meta) {
        int t = w.getBlockId(x, y, z), b = Beta.to_beta(t), was = w.getBlockMetadata(x, y, z), nt = Beta.turned(t, b, meta, was);
        if (nt != t) return w.setBlockAndMetadata(x, y, z, nt, Beta.to_bta_meta(b, meta));
        return w.setBlockMetadata(x, y, z, Beta.hung(t, b, meta, was));
    }
    public static void setBlockMetadataWithNotify(World w, int x, int y, int z, int meta) {
        int t = w.getBlockId(x, y, z), b = Beta.to_beta(t), was = w.getBlockMetadata(x, y, z), nt = Beta.turned(t, b, meta, was);
        if (nt != t) w.setBlockAndMetadataWithNotify(x, y, z, nt, Beta.to_bta_meta(b, meta));
        else w.setBlockMetadataWithNotify(x, y, z, Beta.hung(t, b, meta, was));
    }
    public static void notifyBlocksOfNeighborChange(World w, int x, int y, int z, int id) { w.notifyBlocksOfNeighborChange(x, y, z, Beta.to_bta(id, 0)); }
    public static void notifyBlockChange(World w, int x, int y, int z, int id) { w.notifyBlockChange(x, y, z, Beta.to_bta(id, 0)); }
    public static void scheduleBlockUpdate(World w, int x, int y, int z, int id, int delay) { w.scheduleBlockUpdate(x, y, z, Beta.to_bta(id, 0), delay); }
    public static void markBlockNeedsUpdate(World w, int x, int y, int z) { w.markBlockNeedsUpdate(x, y, z); }
    public static void markBlocksDirty(World w, int x0, int y0, int z0, int x1, int y1, int z1) { w.markBlocksDirty(x0, y0, z0, x1, y1, z1); }
    public static void setBlockTileEntity(World w, int x, int y, int z, TileEntity t) { load(w, x, z);

        TilePos p = new TilePos(x, y, z);
        if (t != null && !t.isInvalid() && w.getChunk(p).tileEntityMap.get(new net.minecraft.core.world.pos.ChunkTilePos(p)) == t) return;
        if (t != null) w.setTileEntity(p, t);
    }
    public static openhouse.mod.beta.game.ISaveHandler get_saveHandler(World w) { return w == null ? null : new openhouse.mod.beta.game.SaveHandler(w.getLevelStorage()); }
    public static void removeBlockTileEntity(World w, int x, int y, int z) { w.removeTileEntity(new TilePos(x, y, z)); }

    public static boolean canBlockBePlacedAt(World w, int id, int x, int y, int z, boolean no_ents, int side) {
        openhouse.mod.beta.game.Block b = openhouse.mod.beta.game.Block.blocksList[id & 255];
        int here = getBlockId(w, x, y, z);
        openhouse.mod.beta.game.Block hb = openhouse.mod.beta.game.Block.blocksList[here & 255];
        if (hb != null && hb.blockMaterial != null && !hb.blockMaterial.getIsGroundCover() && here != 0) return false;
        if (!no_ents && b != null) {
            AABB box = b.getCollisionBoundingBoxFromPool(w, x, y, z);
            if (box != null && !w.checkIfAABBIsClear(new AABBd(box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ))) return false;
        }
        return id > 0 && b != null && b.canPlaceBlockOnSide(w, x, y, z, side);
    }

    public static boolean get_editingBlocks(World w) { return LowWorld.real(w).noNeighborUpdate; }
    public static void set_editingBlocks(World w, boolean on) { LowWorld.real(w).noNeighborUpdate = on; }

    public static boolean isBlockIndirectlyProvidingPowerTo(World w, int x, int y, int z, int side) { return w.getSignal(x, y, z, net.minecraft.core.util.helper.Side.fromId(side)); }
    public static boolean isBlockIndirectlyGettingPowered(World w, int x, int y, int z) { return w.hasNeighborSignal(x, y, z); }
    public static boolean isBlockGettingPowered(World w, int x, int y, int z) { return w.hasDirectSignal(x, y, z); }
    public static long getWorldTime(World w) { return clock(w.getLevelData()); }

    public static long clock(net.minecraft.core.world.save.LevelData d) {
        return d.getWorldTime() + (d.getGameRules().getValue(net.minecraft.core.data.gamerule.GameRules.DO_DAY_CYCLE) ? 0 : d.getTotalWorldTime() % 1200);
    }
    public static long getRandomSeed(World w) { return w.getRandomSeed(); }
    public static boolean isDaytime(World w) { return w.isDaytime(); }

    public static boolean entityJoinedWorld(World w, Entity e) {

        if (e != null && e.addedToChunk && e.world == w && !e.removed && !w.entities.contains(e)) return w.entities.add(e);
        return (!w.isClientSide || e instanceof Player || BetaNet.local(e.getClass())) && w.entityJoinedWorld(e);
    }

    public static void spawnParticle(World w, String name, double x, double y, double z, double vx, double vy, double vz) {
        int data = 0;
        if (name == null) name = "smoke";
        else if (name.equals("slime")) name = "slimechunk";
        else if (name.equals("snowballpoof")) { name = "item"; data = net.minecraft.core.item.Items.AMMO_SNOWBALL.id; }
        else if (name.equals("reddust")) { name = "puffrgb"; data = -1; if (vx == 0) vx = 1; }
        w.spawnParticle(name, x, y, z, vx, vy, vz, data, false);
    }
    public static void playSoundEffect(World w, double x, double y, double z, String name, float vol, float pitch) {
        w.playSoundEffect(null, SoundCategory.WORLD_SOUNDS, x, y, z, name, vol, pitch);
    }
    public static void playSoundAtEntity(World w, Entity e, String name, float vol, float pitch) { w.playSoundAtEntity(null, e, name, vol, pitch); }
    public static void onBlockHit(World w, Player p, int x, int y, int z, int side) { if (side >= 0 && side < 6) w.onBlockHit(p, new TilePos(x, y, z), net.minecraft.core.util.helper.Side.fromId(side)); }

    static final ThreadLocal<ArrayList<Entity>> NEAR = ThreadLocal.withInitial(ArrayList::new);
    public static List<Entity> getEntitiesWithinAABBExcludingEntity(World w, Entity e, AABB b) {
        List<Entity> r = NEAR.get(), now = w.getEntitiesWithinAABBExcludingEntity(e, jbb(b));
        r.clear(); r.addAll(now);
        return r;
    }
    @SuppressWarnings({"rawtypes", "unchecked"})
    public static List getEntitiesWithinAABB(World w, Class c, AABB b) { return new ArrayList(w.getEntitiesWithinAABB(c, jbb(b))); }
    public static boolean checkIfAABBIsClear(World w, AABB b) { return w.checkIfAABBIsClear(jbb(b)); }
    public static boolean getIsAnyLiquid(World w, AABB b) { return w.getIsAnyLiquid(jbb(b)); }
    public static Player getClosestPlayerToEntity(World w, Entity e, double r) { return w.getClosestPlayerToEntity(e, r); }
    public static Player getClosestPlayer(World w, double x, double y, double z, double r) { return w.getClosestPlayer(x, y, z, r); }
    public static Player getPlayerEntityByName(World w, String n) { return w.getPlayerEntityByName(n); }
    public static openhouse.mod.beta.game.Explosion createExplosion(World w, Entity e, double x, double y, double z, float power) { return newExplosion(w, e, x, y, z, power, false); }
    public static openhouse.mod.beta.game.Explosion newExplosion(World w, Entity e, double x, double y, double z, float power, boolean fire) {
        openhouse.mod.beta.game.Explosion r = new openhouse.mod.beta.game.Explosion(w, e, x, y, z, power);
        r.isFlaming = fire;
        if (w.isClientSide) return r;
        for (TilePos p : w.createExplosion(e, x, y, z, power, fire, false).destroyedBlockPositions) r.destroyedBlockPositions.add(new openhouse.mod.beta.game.ChunkPosition(p.x, p.y, p.z));
        return r;
    }

    public static boolean tell_blast(openhouse.mod.beta.game.Explosion b, World w) {
        if (!Beta.server()) return false;
        try { Srv.blast(b, w); } catch (Throwable t) { Beta.log_once("explosion packet: " + t); }
        return true;
    }

    static final class Srv {
        static void blast(openhouse.mod.beta.game.Explosion b, World w) {
            java.util.Set<TilePos> s = new java.util.HashSet<>();
            for (Object o : b.destroyedBlockPositions) { openhouse.mod.beta.game.ChunkPosition p = (openhouse.mod.beta.game.ChunkPosition) o; s.add(new TilePos(p.x, p.y, p.z)); }
            net.minecraft.server.MinecraftServer.getInstance().playerList.sendPacketToPlayersAroundPoint(b.explosionX, b.explosionY, b.explosionZ, 64.0, w.dimension.id,
                new net.minecraft.core.net.packet.PacketExplosion(b.explosionX, b.explosionY, b.explosionZ, b.explosionSize, s, false));
        }
    }

    public static Random get_rand(World w) { return w.rand; }

    public static void set_rand(World w, Random r) {
        try { java.lang.reflect.Field f = World.class.getDeclaredField("rand"); f.setAccessible(true); f.set(w, r); } catch (ReflectiveOperationException e) { Beta.log_once("world.rand: " + e); }
    }
    public static boolean get_multiplayerWorld(World w) { return w.isClientSide; }
    public static List<Entity> get_loadedEntityList(World w) { return w.getLoadedEntityList(); }
    public static List<Player> get_playerEntities(World w) { return w.players; }
    public static int get_difficultySetting(World w) { try { return w.getDifficulty().id(); } catch (Throwable t) { return 2; } }
    public static openhouse.mod.beta.game.WorldProvider get_worldProvider(World w) { return openhouse.mod.beta.game.WorldProvider.of(w); }

    public static AABBd jbb(AABB b) { return new AABBd(b.minX, b.minY, b.minZ, b.maxX, b.maxY, b.maxZ); }
    public static AABB bb(org.joml.primitives.AABBdc b) { return b == null ? null : AABB.getPermanentBB(b.minX(), b.minY(), b.minZ(), b.maxX(), b.maxY(), b.maxZ()); }

    static org.joml.Vector3d jv(net.minecraft.core.util.phys.Vec3 v) { return new org.joml.Vector3d(v.x, v.y, v.z); }
    public static openhouse.mod.beta.game.MovingObjectPosition rayTraceBlocks(World w, net.minecraft.core.util.phys.Vec3 a, net.minecraft.core.util.phys.Vec3 b) {
        return openhouse.mod.beta.game.MovingObjectPosition.of(w.checkBlockCollisionBetweenPoints(jv(a), jv(b)));
    }
    public static openhouse.mod.beta.game.MovingObjectPosition rayTraceBlocks_do(World w, net.minecraft.core.util.phys.Vec3 a, net.minecraft.core.util.phys.Vec3 b, boolean liquid) {
        return openhouse.mod.beta.game.MovingObjectPosition.of(w.checkBlockCollisionBetweenPoints(jv(a), jv(b), liquid));
    }
    public static openhouse.mod.beta.game.MovingObjectPosition func_28105_a(World w, net.minecraft.core.util.phys.Vec3 a, net.minecraft.core.util.phys.Vec3 b, boolean liquid, boolean no_box) {
        return openhouse.mod.beta.game.MovingObjectPosition.of(w.checkBlockCollisionBetweenPoints(jv(a), jv(b), liquid, no_box, false));
    }

    public static boolean isBlockSolidOnSide(World w, int x, int y, int z, int side) {
        openhouse.mod.beta.game.Block b = openhouse.mod.beta.game.Block.blocksList[getBlockId(w, x, y, z) & 255];
        return b != null && (b.view ? isBlockNormalCube(w, x, y, z) : b.isBlockSolidOnSide(w, x, y, z, side));
    }

    public static openhouse.mod.beta.game.MovingObjectPosition method_162(World w, net.minecraft.core.util.phys.Vec3 a, net.minecraft.core.util.phys.Vec3 b, boolean liquid, boolean no_box) { return func_28105_a(w, a, b, liquid, no_box); }

    public static float method_163(World w, net.minecraft.core.util.phys.Vec3 v, AABB b) { return w.getSeenPercent(jv(v), jbb(b)); }
    public static List<AABB> getCollidingBoundingBoxes(World w, Entity e, AABB b) {
        List<AABB> r = new ArrayList<>();
        for (org.joml.primitives.AABBdc c : w.getCubes(e, jbb(b))) r.add(bb(c));
        return r;
    }
    public static boolean isAABBInMaterial(World w, AABB b, openhouse.mod.beta.game.Material m) { return m != null && w.isAABBInMaterial(jbb(b), m.bta()); }
    public static boolean isMaterialInBB(World w, AABB b, openhouse.mod.beta.game.Material m) { return m != null && w.isMaterialInBB(jbb(b), m.bta()); }
    public static boolean handleMaterialAcceleration(World w, AABB b, openhouse.mod.beta.game.Material m, Entity e) { return m != null && w.handleMaterialAcceleration(jbb(b), m.bta(), e, true); }
    public static boolean isBoundingBoxBurning(World w, AABB b) { return w.isBoundingBoxBurning(jbb(b)); }
    public static void method_185(World w, Entity e, byte what) { w.sendTrackedEntityStatusUpdatePacket(e, what); }
    public static boolean doChunksNearChunkExist(World w, int x, int y, int z, int r) { return w.areBlocksLoaded(x - r, y - r, z - r, x + r, y + r, z + r); }
    public static void updateAllPlayersSleepingFlag(World w) { w.updateEnoughPlayersSleepingFlag(null); }
    public static void method_230(World w, int x, int y, int z, int event, int data) { w.playBlockEvent(null, new TilePos(x, y, z), event, data); }

    public static int getSavedLightValue(WorldSource w, openhouse.mod.beta.game.EnumSkyBlock k, int x, int y, int z) { return w.getSavedLightValue(k.bta(), x, y, z); }
    public static void setLightValue(World w, openhouse.mod.beta.game.EnumSkyBlock k, int x, int y, int z, int n) { w.setLightValue(k.bta(), new TilePos(x, y, z), n); }
    public static void scheduleLightingUpdate(World w, openhouse.mod.beta.game.EnumSkyBlock k, int x0, int y0, int z0, int x1, int y1, int z1) { w.scheduleLightingUpdate(k.bta(), x0, y0, z0, x1, y1, z1); }

    public static float method_221(World w, float f) {
        net.minecraft.core.world.weather.WeatherManager m = w.getWeatherManager();
        return m != null && openhouse.mod.beta.game.WorldInfo.wet(m.getCurrentWeather()) ? Math.min(1f, m.getWeatherIntensity() * m.getWeatherPower()) : 0f;
    }
    public static float method_213(World w, float f) { return openhouse.mod.beta.game.WorldInfo.of(w).getThundering() ? method_221(w, f) : 0f; }

    public static boolean method_269(World w) { return method_213(w, 1f) > 0.9f; }
    public static boolean method_270(World w) { return method_221(w, 1f) > 0.2f; }

    public static net.minecraft.core.util.phys.Vec3 method_279(World w, Entity e, float f) {
        float day = Math.max(0f, Math.min(1f, (float) Math.cos(w.getCelestialAngle(f) * Math.PI * 2) * 2f + 0.5f));
        int x = (int) Math.floor(e.x), z = (int) Math.floor(e.z);
        int c = SBiome.getSkyColorByTemp(null, (float) w.getBlockTemperature(x, z));
        float r = (c >> 16 & 255) / 255f * day, g = (c >> 8 & 255) / 255f * day, b = (c & 255) / 255f * day;
        for (int i = 0; i < 2; i++) {
            float k = i == 0 ? method_221(w, f) : method_213(w, f);
            if (k <= 0) continue;
            float grey = (r * 0.3f + g * 0.59f + b * 0.11f) * (i == 0 ? 0.6f : 0.2f), left = 1f - k * 0.75f;
            r = r * left + grey * (1f - left); g = g * left + grey * (1f - left); b = b * left + grey * (1f - left);
        }
        if (w.lightningFlicker > 0) {
            float k = Math.min(1f, w.lightningFlicker - f) * 0.45f;
            r = r * (1f - k) + 0.8f * k; g = g * (1f - k) + 0.8f * k; b = b * (1f - k) + k;
        }
        return SVec3.make(r, g, b);
    }

    public static openhouse.mod.beta.game.WorldChunkManager getWorldChunkManager(WorldSource w) { return openhouse.mod.beta.game.WorldChunkManager.of(w); }
    public static openhouse.mod.beta.game.Chunk getChunkFromChunkCoords(World w, int x, int z) { load(w, x << 4, z << 4); return openhouse.mod.beta.game.Chunk.of(w.getChunkFromChunkCoords(x, z), w); }
    public static openhouse.mod.beta.game.Chunk getChunkFromBlockCoords(World w, int x, int z) { return getChunkFromChunkCoords(w, x >> 4, z >> 4); }
    public static openhouse.mod.beta.game.IChunkProvider getIChunkProvider(World w) { return openhouse.mod.beta.game.IChunkProvider.of(w); }
    public static openhouse.mod.beta.game.IChunkProvider get_chunkProvider(World w) { return openhouse.mod.beta.game.IChunkProvider.of(w); }
    public static openhouse.mod.beta.game.WorldInfo getWorldInfo(World w) { return openhouse.mod.beta.game.WorldInfo.of(w); }
    public static openhouse.mod.beta.game.WorldInfo get_worldInfo(World w) { return openhouse.mod.beta.game.WorldInfo.of(w); }
    public static openhouse.mod.beta.game.ChunkCoordinates getSpawnPoint(World w) { TilePos p = w.getSpawnPoint(); return new openhouse.mod.beta.game.ChunkCoordinates(p.x, p.y, p.z); }
    public static void setSpawnPoint(World w, openhouse.mod.beta.game.ChunkCoordinates c) { w.setSpawnPoint(new net.minecraft.core.world.chunk.ChunkCoordinates(c.x, c.y, c.z)); }
    public static World make(World here, openhouse.mod.beta.game.WorldProvider p) { return Dims.world_of(here, p); }
    public static void playRecord(World w, String name, int x, int y, int z) { w.playRecord(name, null, x, y, z); }

    public static void saveWorld(World w, boolean now, openhouse.mod.beta.game.IProgressUpdate p) { w.saveWorld(now, null, true); }
    public static void saveWorldIndirectly(World w, openhouse.mod.beta.game.IProgressUpdate p) { w.saveWorldIndirectly(null); }

    public static void set_field_204(World w, int n) { }

    public static int get_autosavePeriod(World w) { return 40; }
    public static void set_autosavePeriod(World w, int n) { }
}
