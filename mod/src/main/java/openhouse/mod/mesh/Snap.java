package openhouse.mod.mesh;

import java.util.List;
import net.minecraft.core.block.Block;
import net.minecraft.core.block.Blocks;
import net.minecraft.core.block.entity.TileEntity;
import net.minecraft.core.block.material.Material;
import net.minecraft.core.enums.LightLayer;
import net.minecraft.core.util.helper.LightIndexHelper;
import net.minecraft.core.world.Dimension;
import net.minecraft.core.world.World;
import net.minecraft.core.world.WorldSource;
import net.minecraft.core.world.biome.Biome;
import net.minecraft.core.world.chunk.Chunk;
import net.minecraft.core.world.chunk.ChunkSection;
import net.minecraft.core.world.pos.TilePosc;
import net.minecraft.core.world.season.Season;
import net.minecraft.core.world.season.SeasonManager;
import net.minecraft.core.world.type.WorldType;
import net.minecraft.core.world.weather.WeatherManager;
import org.jetbrains.annotations.NotNull;

public final class Snap implements WorldSource {

    public static final class Buf {
        final short[][] bl = new short[27][4096];
        final byte[][] dt = new byte[27][4096], li = new byte[27][4096];
        final boolean[] has_bl = new boolean[27], has_dt = new boolean[27], has_li = new boolean[27], bad_dt = new boolean[27];
        final double[][] tmp = new double[9][], hum = new double[9][], vry = new double[9][];
        { for (int i = 0; i < 9; i++) { tmp[i] = new double[256]; hum[i] = new double[256]; vry[i] = new double[256]; } }
    }

    final Buf b;
    final int cx0, cz0, sy0, height, sky_darken;
    final float[] ramp;
    final WorldType wt;
    final Dimension dim;
    final SeasonManager season;
    public boolean lit;
    final net.minecraft.core.world.pos.TilePos q = new net.minecraft.core.world.pos.TilePos();

    Snap(Buf b, int cx0, int cz0, int sy0, World w, SeasonManager season) {
        this.b = b; this.cx0 = cx0; this.cz0 = cz0; this.sy0 = sy0;
        height = w.getHeightBlocks();
        sky_darken = w.skyDarken;
        wt = w.getWorldType();
        ramp = wt.getBrightnessRamp();
        dim = w.getDimension();
        this.season = season;
    }

    static void fill(Buf b, Chunk[] chunks, int sy0) {
        for (int c = 0; c < 9; c++) {
            Chunk ch = chunks[c];
            ChunkSection[] secs = ch.getSectionsDirect();
            for (int k = 0; k < 3; k++) {
                int s = c * 3 + k, sy = sy0 + k;
                ChunkSection sec = sy >= 0 && sy < secs.length ? secs[sy] : null;
                short[] bl = sec == null ? null : sec.blocks;
                b.has_bl[s] = bl != null;
                if (bl != null) System.arraycopy(bl, 0, b.bl[s], 0, 4096);
                byte[] dt = sec == null || sec.data == null ? null : sec.data.data;
                b.has_dt[s] = sec != null && sec.data != null;
                b.bad_dt[s] = sec != null && sec.data != null && (dt == null || dt.length != 4096);
                if (dt != null && dt.length == 4096) System.arraycopy(dt, 0, b.dt[s], 0, 4096);
                byte[] li = sec == null ? null : sec.lightData;
                b.has_li[s] = li != null;
                if (li != null) System.arraycopy(li, 0, b.li[s], 0, 4096);
            }
            System.arraycopy(ch.temperature, 0, b.tmp[c], 0, 256);
            System.arraycopy(ch.humidity, 0, b.hum[c], 0, 256);
            System.arraycopy(ch.variety, 0, b.vry[c], 0, 256);
        }
    }

    boolean in_cache(int x, int z) {
        int cx = (x >> 4) - cx0, cz = (z >> 4) - cz0;
        return cx >= 0 && cz >= 0 && cx < 3 && cz < 3;
    }

    int slot(int x, int y, int z) {
        int cx = (x >> 4) - cx0, cz = (z >> 4) - cz0, k = (y >> 4) - sy0;
        if (cx < 0 || cz < 0 || cx > 2 || cz > 2 || k < 0 || k > 2) throw Mesh.bail("read past the copy");
        return (cz * 3 + cx) * 3 + k;
    }
    static int idx(int x, int y, int z) { return (y & 15) << 8 | (z & 15) << 4 | (x & 15); }

    int id_at(int x, int y, int z) {
        if (y >= 256) return 0;
        int s = slot(x, y, z);
        return b.has_bl[s] ? b.bl[s][idx(x, y, z)] & 16383 : 0;
    }
    int data_at(int x, int y, int z) {
        if (y >= 256) return 0;
        int s = slot(x, y, z);
        if (!b.has_bl[s] || !b.has_dt[s]) return 0;
        if (b.bad_dt[s]) throw Mesh.bail("bad data array");
        return b.dt[s][idx(x, y, z)] & 255;
    }
    byte light_at(int x, int y, int z) {
        if (y >= 256) return 0;
        int s = slot(x, y, z);
        return b.has_li[s] ? b.li[s][idx(x, y, z)] : 0;
    }
    int level_at(LightLayer l, int x, int y, int z) {
        if (y >= 256) return 0;
        int s = slot(x, y, z);
        if (!b.has_li[s]) return 0;
        switch (l) {
            case Sky: return LightIndexHelper.skyLightFromIndex(b.li[s][idx(x, y, z)]);
            case Block: return LightIndexHelper.blockLightFromIndex(b.li[s][idx(x, y, z)]);
            default: return 0;
        }
    }

    @Override public int getHeightBlocks() { return height; }

    @NotNull @Override
    public Block<?> getBlockType(@NotNull TilePosc p) {
        int y = p.y();
        if (y < 0 || y >= height) return Blocks.AIR;
        if (!in_cache(p.x(), p.z())) return Blocks.AIR;
        Block<?> bk = Blocks.getBlock(id_at(p.x(), y, p.z()));
        if (!Mesh.safe(bk)) throw Mesh.bail("unaudited block " + bk.getKey());
        return bk;
    }

    @Override public TileEntity getTileEntity(@NotNull TilePosc p) {

        int id = 0;
        try { id = p.y() >= 0 && p.y() < height && in_cache(p.x(), p.z()) ? id_at(p.x(), p.y(), p.z()) : 0; } catch (Mesh.Bail b) { }
        if (Thread.currentThread() instanceof Mesh.Worker w) w.te_id = id;
        throw Mesh.bail("tile entity");
    }

    boolean lit_surface(TilePosc p) {
        return !p.inBounds(this) ? true : Block.getIsLitInteriorSurface(this, p);
    }

    @Override public float getBrightness(@NotNull TilePosc p, int emission) {
        int v = getBlockLightValue(p);
        return ramp[Math.max(v, emission)];
    }

    @Override public byte getLightIndex(@NotNull TilePosc p, int emission) {
        byte li = getSavedLightIndex(p);
        li = LightIndexHelper.max(li, (byte) emission);
        if (lit_surface(p)) {
            li = LightIndexHelper.max(li, getSavedLightIndex(p.up(q)));
            li = LightIndexHelper.max(li, getSavedLightIndex(p.down(q)));
            li = LightIndexHelper.max(li, getSavedLightIndex(p.east(q)));
            li = LightIndexHelper.max(li, getSavedLightIndex(p.west(q)));
            li = LightIndexHelper.max(li, getSavedLightIndex(p.south(q)));
            li = LightIndexHelper.max(li, getSavedLightIndex(p.north(q)));
        }
        return li;
    }

    @Override public float getLightBrightness(@NotNull TilePosc p) { return ramp[getBlockLightValue(p)]; }

    public int getBlockLightValue(@NotNull TilePosc p) { return light_do(p, true); }

    int light_do(TilePosc p, boolean first) {
        int x = p.x(), y = p.y(), z = p.z();
        if (x < -32000000 || z < -32000000 || x >= 32000000 || z > 32000000) return 15;
        if (first && lit_surface(p)) {
            int up = light_do(p.up(q), false);
            int east = light_do(p.east(q), false);
            int west = light_do(p.west(q), false);
            int south = light_do(p.south(q), false);
            int north = light_do(p.north(q), false);
            return Math.max(up, Math.max(east, Math.max(west, Math.max(south, north))));
        }
        if (y < 0) return 0;
        if (y >= height) { int br = 15 - sky_darken; return br < 0 ? 0 : br; }

        if (y >= 256) return 0;
        int v = Math.max(level_at(LightLayer.Sky, x, y, z) - sky_darken, level_at(LightLayer.Block, x, y, z));
        if (v > 0) lit = true;
        return v;
    }

    @Override public int getBlockData(@NotNull TilePosc p) {
        int y = p.y();
        return y >= 0 && y < height ? data_at(p.x(), y, p.z()) : 0;
    }

    @NotNull @Override public Material getBlockMaterial(@NotNull TilePosc p) { return getBlockType(p).getMaterial(); }
    @Override public boolean isBlockOpaqueCube(@NotNull TilePosc p) { return getBlockType(p).isSolidRender(); }
    @Override public boolean isBlockNormalCube(@NotNull TilePosc p) {
        Block<?> bk = getBlockType(p);
        return bk.getMaterial().isSolidBlocking() && bk.renderAsNormalBlockOnCondition(this, p);
    }

    double column(double[][] arr, TilePosc p) {
        int x = p.x(), z = p.z();
        if (x < -32000000 || z < -32000000 || x > 32000000 || z > 32000000) return 0.0;
        int cx = Math.floorDiv(x, 16) - cx0, cz = Math.floorDiv(z, 16) - cz0;
        if (cx < 0 || cz < 0 || cx > 2 || cz > 2) throw Mesh.bail("column past the copy");
        double v = arr[cz * 3 + cx][(x & 15) * 16 + (z & 15)];
        if (v == Double.NEGATIVE_INFINITY) throw Mesh.bail("column not worked out");
        return v;
    }
    @Override public double getBlockTemperature(@NotNull TilePosc p) { return column(b.tmp, p); }
    @Override public double getBlockHumidity(@NotNull TilePosc p) { return column(b.hum, p); }
    @Override public double getBlockVariety(@NotNull TilePosc p) { return column(b.vry, p); }

    @NotNull @Override public SeasonManager getSeasonManager() { if (season == null) throw Mesh.bail("season"); return season; }
    @NotNull @Override public WeatherManager getWeatherManager() { throw Mesh.bail("weather"); }
    @NotNull @Override public Biome getBlockBiome(@NotNull TilePosc p) { throw Mesh.bail("biome"); }

    @Override public int getSavedLightValue(@NotNull LightLayer l, @NotNull TilePosc p) {
        int y = p.y();
        if (y < 0 || y >= height) return l.defaultLightLevel;
        return !in_cache(p.x(), p.z()) ? 0 : level_at(l, p.x(), y, p.z());
    }
    @Override public byte getSavedLightIndex(@NotNull TilePosc p) {
        int y = p.y();
        if (y < 0 || y >= height) return LightLayer.DEFAULT_LIGHT_INDEX;
        return !in_cache(p.x(), p.z()) ? 0 : light_at(p.x(), y, p.z());
    }

    @NotNull @Override public Dimension getDimension() { return dim; }
    @NotNull @Override public WorldType getWorldType() { return wt; }

    static final class Frozen extends SeasonManager {
        final List<Season> seasons; final Season prev, cur, next; final float progress; final int day;
        Frozen(World w, SeasonManager s) {
            super(w);
            seasons = s.getSeasons(); cur = s.getCurrentSeason(); prev = s.getPreviousSeason(); next = s.getNextSeason();
            progress = s.getSeasonProgress(); day = s.getDayInSeason();
        }
        @Override public List<Season> getSeasons() { return seasons; }
        @Override public Season getPreviousSeason() { return prev; }
        @Override public Season getCurrentSeason() { return cur; }
        @Override public Season getNextSeason() { return next; }
        @Override public float getSeasonProgress() { return progress; }
        @Override public int getDayInSeason() { return day; }
    }
}
