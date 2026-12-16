package openhouse.mod.beta.game;

import net.minecraft.core.block.entity.TileEntity;
import net.minecraft.core.entity.Entity;
import net.minecraft.core.util.phys.AABB;
import net.minecraft.core.world.World;
import openhouse.mod.beta.Beta;
import openhouse.mod.beta.SWorld;

import java.util.List;
import java.util.Random;

public class Chunk {
    public static boolean isLit;
    public final net.minecraft.core.world.chunk.Chunk c;
    public final World worldObj;
    public final int xPosition, zPosition;
    public boolean isChunkLoaded, isTerrainPopulated, isModified, neverSave, hasEntities;
    public long lastSaveTime;

    Chunk(net.minecraft.core.world.chunk.Chunk c) {
        this.c = c; worldObj = c.world; xPosition = c.pos.x(); zPosition = c.pos.z();
        isChunkLoaded = c.isLoaded; isTerrainPopulated = c.isTerrainPopulated; isModified = c.isModified; neverSave = c.neverSave; hasEntities = c.hasEntities; lastSaveTime = c.lastSaveTime;
    }

    public byte[] blocks;
    public boolean dry;
    public Chunk(World w, byte[] blocks, int x, int z) { this(new net.minecraft.core.world.chunk.Chunk(w, x, z)); this.blocks = blocks; dry = true; }
    public Chunk pour() {
        if (!dry) return this;
        dry = false;
        net.minecraft.core.world.generate.chunk.ChunkGeneratorResult r = new net.minecraft.core.world.generate.chunk.ChunkGeneratorResult();
        int h = blocks.length / 256;
        for (int i = 0; i < blocks.length; i++) {
            if (blocks[i] == 0) continue;
            int id = blocks[i] & 255, t = Beta.to_bta(id, 0), m = Beta.to_bta_meta(id, 0);
            if (t <= 0) continue;
            r.setBlock(i / h >> 4, i % h, i / h & 15, t);
            if (m != 0) c.getSection(i % h >> 4).setData(i / h >> 4, i % h & 15, i / h & 15, m);
        }
        for (int s = 0; s < 16; s++) c.getSection(s).blocks = r.getSectionBlocks(s);
        return this;
    }
    public Chunk(World w, int x, int z) { this(new net.minecraft.core.world.chunk.Chunk(w, x, z)); }
    public static Chunk of(net.minecraft.core.world.chunk.Chunk c) { return c == null ? null : c instanceof net.minecraft.core.world.chunk.EmptyChunk ? new EmptyChunk(c) : new Chunk(c); }

    public World low;
    public static Chunk of(net.minecraft.core.world.chunk.Chunk c, World w) { Chunk r = of(c); if (r != null) r.low = w; return r; }
    private int up(int y) { return y + openhouse.mod.beta.LowWorld.dy(low); }

    private int real(int y) { if (y < 0) throw new ArrayIndexOutOfBoundsException(y); return up(y); }
    @Override public boolean equals(Object o) { return o instanceof Chunk && ((Chunk) o).c == c; }
    @Override public int hashCode() { return c.hashCode(); }

    public boolean isAtLocation(int x, int z) { return x == xPosition && z == zPosition; }
    public int getHeightValue(int x, int z) { pour(); return c.getHeightValue(x, z) - up(0); }
    public int getBlockID(int x, int y, int z) { pour(); return Beta.to_beta(c.getBlockID(x, real(y), z)); }
    public int getBlockMetadata(int x, int y, int z) { pour(); int r = real(y); return Beta.to_beta_meta(c.getBlockID(x, r, z), c.getBlockMetadata(x, r, z)); }
    public boolean setBlockID(int x, int y, int z, int id) { return setBlockIDWithMetadata(x, y, z, id, 0); }
    public boolean setBlockIDWithMetadata(int x, int y, int z, int id, int meta) { pour(); return c.setBlockIDWithMetadata(x, real(y), z, Beta.to_bta(id, meta), Beta.to_bta_meta(id, meta)); }
    public void setBlockMetadata(int x, int y, int z, int meta) { pour(); int r = real(y), t = c.getBlockID(x, r, z); c.setBlockMetadata(x, r, z, Beta.hung(t, Beta.to_beta(t), meta, c.getBlockMetadata(x, r, z))); }
    public int getSavedLightValue(EnumSkyBlock k, int x, int y, int z) { return c.getBrightness(k.bta(), x, up(y), z); }
    public void setLightValue(EnumSkyBlock k, int x, int y, int z, int n) { c.setBrightness(k.bta(), x, up(y), z, n); }
    public int getBlockLightValue(int x, int y, int z, int dark) { return c.getRawBrightness(x, up(y), z, dark); }
    public boolean canBlockSeeTheSky(int x, int y, int z) { return c.canBlockSeeTheSky(x, up(y), z); }
    public void addEntity(Entity e) { c.addEntity(e); }
    public void removeEntity(Entity e) { c.removeEntity(e); }
    public void removeEntityAtIndex(Entity e, int n) { c.removeEntityAtIndex(e, n); }
    public TileEntity getChunkBlockTileEntity(int x, int y, int z) { return c.getTileEntity(x, up(y), z); }
    public void addTileEntity(TileEntity t) { c.addTileEntity(t); }
    public void setChunkBlockTileEntity(int x, int y, int z, TileEntity t) { c.setTileEntity(x, up(y), z, t); }
    public void removeChunkBlockTileEntity(int x, int y, int z) { c.removeTileEntity(x, up(y), z); }
    public void setChunkModified() { c.setChunkModified(); }
    public void method_857() { }
    public void generateHeightMap() { pour(); c.recalcHeightmapOnly(); }
    public void method_873() { pour(); c.recalcHeightmapAndLightmap(); }
    public void method_878() { }
    public void onChunkLoad() { c.onLoad(); }
    public void onChunkUnload() { c.onUnload(); }
    public void getEntitiesWithinAABBForEntity(Entity e, AABB b, List<Entity> out) { c.getEntitiesWithin(e, SWorld.jbb(b), out); }
    @SuppressWarnings({"rawtypes", "unchecked"})
    public void getEntitiesOfTypeWithinAAAB(Class k, AABB b, List out) { c.getEntitiesWithin(k, SWorld.jbb(b), out); }
    public boolean needsSaving(boolean all) { return c.needsSaving(all); }
    public Random method_863(long n) { return c.getChunkRandom(n); }
    public boolean method_886() { return c.isChunkEmpty(); }
    public void method_890() { }
}
