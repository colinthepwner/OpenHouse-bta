package openhouse.mod.beta;

import java.util.List;
import net.minecraft.core.block.Block;
import net.minecraft.core.block.entity.TileEntity;
import net.minecraft.core.block.material.Material;
import net.minecraft.core.block.support.ISupport;
import net.minecraft.core.entity.Entity;
import net.minecraft.core.entity.EntityItem;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.enums.EnumBlockSoundEffectType;
import net.minecraft.core.enums.LightLayer;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.sound.SoundCategory;
import net.minecraft.core.util.helper.Direction;
import net.minecraft.core.util.helper.Side;
import net.minecraft.core.world.biome.Biome;
import net.minecraft.core.world.chunk.Chunk;
import net.minecraft.core.world.pathfinder.Path;
import net.minecraft.core.world.pos.TilePos;
import net.minecraft.core.world.pos.TilePosc;
import net.minecraft.core.world.Explosion;
import net.minecraft.core.world.World;
import net.minecraft.core.world.chunk.provider.ChunkProvider;
import net.minecraft.core.world.save.LevelStorage;
import org.joml.primitives.AABBd;
import org.joml.primitives.AABBdc;

public final class LowWorld extends World {
    private World real;
    private int dy;

    private LowWorld() { super((World) null, null, null); }

    public static int up(World w) { return w instanceof LowWorld ? 0 : Math.max(0, up(w, openhouse.mod.beta.game.WorldProvider.of(w).isHellWorld)); }
    private static int up(World w, boolean nether) {
        int sea = w.getWorldType().getOceanY();
        return w.getWorldType().getMaxY(w) < 128 ? 0 : sea == 0 ? 64 : sea - (nether ? 32 : 64);
    }
    public static World of(World w, boolean nether) {
        int n = up(w, nether);
        if (n <= 0) return w;
        LowWorld l = Peek.blank(LowWorld.class, w);
        l.real = w; l.dy = n;
        return l;
    }

    public static void done(World w) { if (w instanceof LowWorld) ((LowWorld) w).dy = 0; }
    public static int dy(World w) { return w instanceof LowWorld ? ((LowWorld) w).dy : 0; }
    public static World real(World w) { return w instanceof LowWorld ? ((LowWorld) w).real : w; }

    private TilePos up(TilePosc p) { return new TilePos(p.x(), p.y() + dy, p.z()); }
    private AABBdc up(AABBdc b) { return new AABBd(b.minX(), b.minY() + dy, b.minZ(), b.maxX(), b.maxY() + dy, b.maxZ()); }

    @Override public boolean entityJoinedWorld(Entity e) {
        if (e.world == this) { e.world = real; e.moveTo(e.x, e.y + dy, e.z, e.yRot, e.xRot); }
        return real.entityJoinedWorld(e);
    }
    @Override public void setLightningFlicker(int n) { real.setLightningFlicker(n); }
    @Override protected ChunkProvider createChunkProvider(LevelStorage s) { return null; }

    @Override public int getTopBlock(int x, int z) { return real.getTopBlock(x, z); }
    @Override public Block<?> getBlockType(TilePosc tilePos) { return real.getBlockType(up(tilePos)); }

    @Override public int getBlockId(int x, int y, int z) { return real.getBlockId(x, y + dy, z); }
    public void scheduleBlockUpdate(int x, int y, int z, int id, int delay) { real.scheduleBlockUpdate(x, y + dy, z, id, delay); }
    @Override public double getBlockTemperature(TilePosc tilePos) { return real.getBlockTemperature(up(tilePos)); }
    @Override public double getBlockHumidity(TilePosc tilePos) { return real.getBlockHumidity(up(tilePos)); }
    @Override public double getBlockVariety(TilePosc tilePos) { return real.getBlockVariety(up(tilePos)); }
    @Override public Biome getBlockBiome(TilePosc tilePos) { return real.getBlockBiome(up(tilePos)); }
    @Override public boolean getBlockLitInteriorSurface(TilePosc tilePos) { return real.getBlockLitInteriorSurface(up(tilePos)); }
    @Override public boolean isAirBlock(TilePosc tilePos) { return real.isAirBlock(up(tilePos)); }
    @Override public boolean isBlockLoaded(TilePosc tilePos) { return real.isBlockLoaded(up(tilePos)); }
    @Override public Chunk getChunk(TilePosc tilePos) { return real.getChunk(up(tilePos)); }
    @Override public boolean setBlockTypeData(TilePosc tilePos, Block<?> block, int data) { return real.setBlockTypeData(up(tilePos), block, data); }
    @Override public boolean setBlockTypeDataEntity(TilePosc tilePos, Block<?> block, int data, TileEntity entity) { return real.setBlockTypeDataEntity(up(tilePos), block, data, entity); }
    @Override public boolean setBlockTypeRaw(TilePosc tilePos, Block<?> block) { return real.setBlockTypeRaw(up(tilePos), block); }
    @Override public boolean setBlockTypeDataRaw(TilePosc tilePos, Block<?> block, int data) { return real.setBlockTypeDataRaw(up(tilePos), block, data); }
    @Override public boolean setBlockTypeEntity(TilePosc tilePos, Block<?> block, TileEntity entity) { return real.setBlockTypeEntity(up(tilePos), block, entity); }
    @Override public boolean setBlockType(TilePosc tilePos, Block<?> block) { return real.setBlockType(up(tilePos), block); }
    @Override public Material getBlockMaterial(TilePosc tilePos) { return real.getBlockMaterial(up(tilePos)); }
    @Override public int getBlockData(TilePosc tilePos) { return real.getBlockData(up(tilePos)); }
    @Override public boolean setBlockDataNotify(TilePosc tilePos, int data) { return real.setBlockDataNotify(up(tilePos), data); }
    @Override public boolean setBlockData(TilePosc tilePos, int data) { return real.setBlockData(up(tilePos), data); }
    @Override public boolean setBlockTypeEntityNotify(TilePosc tilePos, Block<?> block, TileEntity entity) { return real.setBlockTypeEntityNotify(up(tilePos), block, entity); }
    @Override public boolean setBlockTypeNotify(TilePosc tilePos, Block<?> block) { return real.setBlockTypeNotify(up(tilePos), block); }
    @Override public boolean setBlockTypeDataEntityNotify(TilePosc tilePos, Block<?> block, int data, TileEntity entity) { return real.setBlockTypeDataEntityNotify(up(tilePos), block, data, entity); }
    @Override public boolean setBlockTypeDataNotify(TilePosc tilePos, Block<?> block, int data) { return real.setBlockTypeDataNotify(up(tilePos), block, data); }
    @Override public void markBlockNeedsUpdate(TilePosc tilePos) { real.markBlockNeedsUpdate(up(tilePos)); }
    @Override public void notifyBlockChange(TilePosc tilePos, Block<?> block) { real.notifyBlockChange(up(tilePos), block); }
    @Override public void markBlockDirty(TilePosc tilePos) { real.markBlockDirty(up(tilePos)); }
    @Override public void markBlocksDirty(TilePosc min, TilePosc max) { real.markBlocksDirty(up(min), up(max)); }
    @Override public void notifyBlocksOfNeighborChange(TilePosc tilePos, Block<?> block) { real.notifyBlocksOfNeighborChange(up(tilePos), block); }
    @Override public void notifyBlocksInRadiusOfNeighborChange(int radius, TilePosc tilePos, Block<?> block) { real.notifyBlocksInRadiusOfNeighborChange(radius, up(tilePos), block); }
    @Override public void notifyShellBlocksInRadiusOfNeighborChange(int radius, TilePosc tilePos, Block<?> block) { real.notifyShellBlocksInRadiusOfNeighborChange(radius, up(tilePos), block); }
    @Override public void notifyBlocksInCapsuleOfNeighborChange(Direction direction, TilePosc tilePos, Block<?> block) { real.notifyBlocksInCapsuleOfNeighborChange(direction, up(tilePos), block); }
    @Override public void notifyBlocksInCapsuleOfNeighborChange(Side side, TilePosc tilePos, Block<?> block) { real.notifyBlocksInCapsuleOfNeighborChange(side, up(tilePos), block); }
    @Override public boolean canBlockSeeSky(TilePosc tilePos) { return real.canBlockSeeSky(up(tilePos)); }
    @Override public int getFullBlockLightValue(TilePosc tilePos) { return real.getFullBlockLightValue(up(tilePos)); }
    @Override public int getBlockLightValue(TilePosc tilePos) { return real.getBlockLightValue(up(tilePos)); }
    @Override public boolean canLoadedBlockSeeSky(TilePosc tilePos) { return real.canLoadedBlockSeeSky(up(tilePos)); }
    @Override public int getHeightValue(int x, int z) { return real.getHeightValue(x, z) - dy; }
    @Override public int getSavedLightValue(LightLayer lightLayer, TilePosc tilePos) { return real.getSavedLightValue(lightLayer, up(tilePos)); }
    @Override public byte getSavedLightIndex(TilePosc tilePos) { return real.getSavedLightIndex(up(tilePos)); }
    @Override public void setLightValue(LightLayer lightLayer, TilePosc tilePos, int value) { real.setLightValue(lightLayer, up(tilePos), value); }
    @Override public float getBrightness(TilePosc tilePos, int lightEmission) { return real.getBrightness(up(tilePos), lightEmission); }
    @Override public byte getLightIndex(TilePosc tilePos, int lightEmission) { return real.getLightIndex(up(tilePos), lightEmission); }
    @Override public float getLightBrightness(TilePosc tilePos) { return real.getLightBrightness(up(tilePos)); }
    @Override public void playSoundEffect(Entity player, SoundCategory category, double x, double y, double z, String soundPath, float volume, float pitch) { real.playSoundEffect(player, category, x, y + dy, z, soundPath, volume, pitch); }
    @Override public void playSoundEffectAtTile(Entity player, SoundCategory category, TilePosc tilePosc, String soundPath, float volume, float pitch) { real.playSoundEffectAtTile(player, category, up(tilePosc), soundPath, volume, pitch); }
    @Override public void playBlockSoundEffect(Entity player, double x, double y, double z, Block<?> block, EnumBlockSoundEffectType soundType) { real.playBlockSoundEffect(player, x, y + dy, z, block, soundType); }
    @Override public void playRecord(String soundPath, String author, TilePos tilePos) { real.playRecord(soundPath, author, up(tilePos)); }
    @Override public void spawnParticle(String particleKey, double x, double y, double z, double motionX, double motionY, double motionZ, int data, double maxDistance, boolean serverSided) { real.spawnParticle(particleKey, x, y + dy, z, motionX, motionY, motionZ, data, maxDistance, serverSided); }
    @Override public void spawnParticle(String particleKey, double x, double y, double z, double motionX, double motionY, double motionZ, int data, boolean serverSided) { real.spawnParticle(particleKey, x, y + dy, z, motionX, motionY, motionZ, data, serverSided); }
    @Override public int findTopSolidBlock(int x, int z) { return real.findTopSolidBlock(x, z) - dy; }
    @Override public int findTopSolidNonLiquidBlock(int x, int z) { return real.findTopSolidNonLiquidBlock(x, z) - dy; }
    @Override public void scheduleBlockUpdate(TilePosc tilePos, Block<?> block, long delay) { real.scheduleBlockUpdate(up(tilePos), block, delay); }
    @Override public Explosion createExplosion(Entity entity, double x, double y, double z, float explosionSize) { return real.createExplosion(entity, x, y + dy, z, explosionSize); }
    @Override public Explosion createExplosion(Entity entity, double x, double y, double z, float explosionSize, boolean flaming, boolean isCannonBall) { return real.createExplosion(entity, x, y + dy, z, explosionSize, flaming, isCannonBall); }
    @Override public void onBlockHit(Player player, TilePosc tilePos, Side side) { real.onBlockHit(player, up(tilePos), side); }
    @Override public TileEntity getTileEntity(TilePosc tilePos) { return real.getTileEntity(up(tilePos)); }
    @Override public void setTileEntity(TilePosc tilePos, TileEntity tileEntity) { real.setTileEntity(up(tilePos), tileEntity); }
    @Override public void removeTileEntity(TilePosc tilePos) { real.removeTileEntity(up(tilePos)); }
    @Override public boolean isBlockOpaqueCube(TilePosc tilePos) { return real.isBlockOpaqueCube(up(tilePos)); }
    @Override public ISupport getSupport(TilePos tilePos, Side side) { return real.getSupport(up(tilePos), side); }
    @Override public boolean isBlockNormalCube(TilePosc tilePos) { return real.isBlockNormalCube(up(tilePos)); }
    @Override public boolean canPlaceInsideBlock(TilePosc tilePos) { return real.canPlaceInsideBlock(up(tilePos)); }
    @Override public void scheduleLightingUpdate(LightLayer lightLayer, TilePos tilePos) { real.scheduleLightingUpdate(lightLayer, up(tilePos)); }
    @Override public void scheduleLightingUpdate(LightLayer lightLayer, TilePos min, TilePos max) { real.scheduleLightingUpdate(lightLayer, up(min), up(max)); }
    @Override public void randomDisplayUpdates(TilePos tilePos) { real.randomDisplayUpdates(up(tilePos)); }
    @Override public List<Entity> getCollidableEntitiesWithinAABB(AABBdc aabb) { return real.getCollidableEntitiesWithinAABB(up(aabb)); }
    @Override public List<Entity> getEntitiesWithinAABBExcludingEntity(Entity entity, AABBdc aabb) { return real.getEntitiesWithinAABBExcludingEntity(entity, up(aabb)); }
    @Override public <T extends Entity> List<T> getEntitiesWithinAABB(Class<T> ofClass, AABBdc aabb) { return real.getEntitiesWithinAABB(ofClass, up(aabb)); }
    @Override public <T extends Entity> List<T> getEntitiesWithinRadius(Class<T> ofClass, double x, double y, double z, double radius) { return real.getEntitiesWithinRadius(ofClass, x, y + dy, z, radius); }
    @Override public void updateTileEntityChunkAndSendToPlayer(TilePos tilePos, TileEntity tileEntity) { real.updateTileEntityChunkAndSendToPlayer(up(tilePos), tileEntity); }
    @Override public boolean canBlockIdBePlacedAt(int id, TilePosc tilePos, boolean ignoreCollision, Side side) { return real.canBlockIdBePlacedAt(id, up(tilePos), ignoreCollision, side); }
    @Override public Path getEntityPathToTilePos(Entity entity, TilePos tilePos, float distance) { return real.getEntityPathToTilePos(entity, up(tilePos), distance); }
    @Override public boolean hasDirectSignal(TilePosc tilePos, Side side) { return real.hasDirectSignal(up(tilePos), side); }
    @Override public boolean hasDirectSignal(TilePosc tilePos) { return real.hasDirectSignal(up(tilePos)); }
    @Override public boolean hasSignal(TilePosc tilePos, Side side) { return real.hasSignal(up(tilePos), side); }
    @Override public boolean pumpkinHasDirectSignal(TilePosc tilePos) { return real.pumpkinHasDirectSignal(up(tilePos)); }
    @Override public boolean hasNeighborSignal(TilePosc tilePos) { return real.hasNeighborSignal(up(tilePos)); }
    @Override public Player getClosestPlayer(double x, double y, double z, double radius) { return real.getClosestPlayer(x, y + dy, z, radius); }
    @Override public List<Player> getPlayersWithinRange(double x, double y, double z, double radius) { return real.getPlayersWithinRange(x, y + dy, z, radius); }
    @Override public void setChunkData(int x, int y, int z, int width, int height, int length, byte[] data) { real.setChunkData(x, y + dy, z, width, height, length, data); }
    @Override public byte[] getChunkData(int x, int y, int z, int xSize, int ySize, int zSize) { return real.getChunkData(x, y + dy, z, xSize, ySize, zSize); }
    @Override public boolean canMineBlock(Player player, TilePosc tilePos) { return real.canMineBlock(player, up(tilePos)); }
    @Override public void triggerEvent(TilePosc tilePos, int index, int data) { real.triggerEvent(up(tilePos), index, data); }
    @Override public boolean isBlockBeingRainedOn(TilePosc tilePos) { return real.isBlockBeingRainedOn(up(tilePos)); }
    @Override public void playBlockEvent(TilePosc tilePos, int id, int data) { real.playBlockEvent(up(tilePos), id, data); }
    @Override public void playBlockEvent(Player player, TilePosc tilePos, int id, int data) { real.playBlockEvent(player, up(tilePos), id, data); }
    @Override public EntityItem dropItem(double x, double y, double z, ItemStack itemStack, double radius) { return real.dropItem(x, y + dy, z, itemStack, radius); }
    @Override public EntityItem dropItem(TilePosc tilePos, ItemStack itemStack) { return real.dropItem(up(tilePos), itemStack); }
}
