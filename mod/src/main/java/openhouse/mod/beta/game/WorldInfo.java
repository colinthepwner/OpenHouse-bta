package openhouse.mod.beta.game;

import com.mojang.nbt.tags.CompoundTag;
import net.minecraft.core.world.World;
import net.minecraft.core.world.save.LevelData;
import net.minecraft.core.world.weather.Weather;
import net.minecraft.core.world.weather.Weathers;

import java.util.Map;
import java.util.WeakHashMap;

public class WorldInfo {
    public static final Map<World, WorldInfo> MADE = new WeakHashMap<>();
    public final World w;
    public final LevelData d;

    public WorldInfo(long seed, String name) { w = null; d = new LevelData(seed, name); }
    public WorldInfo(WorldInfo o) { w = null; d = new LevelData(o.d); }
    WorldInfo(World w) { this.w = w; d = w.getLevelData(); }

    private WorldInfo(LevelData d) { w = null; this.d = d; }
    public static WorldInfo of(LevelData d) { return d == null ? null : new WorldInfo(d); }
    public static synchronized WorldInfo of(World w) {
        if (w == null || w.getLevelData() == null) return null;
        WorldInfo i = MADE.get(w);
        if (i == null || i.d != w.getLevelData()) MADE.put(w, i = new WorldInfo(w));
        return i;
    }

    public long getRandomSeed() { return d.getRandomSeed(); }
    public int getSpawnX() { return d.getSpawnPos().x; }
    public int getSpawnY() { return d.getSpawnPos().y; }
    public int getSpawnZ() { return d.getSpawnPos().z; }
    public void setSpawnX(int n) { d.getSpawnPos().x = n; }
    public void setSpawnY(int n) { d.getSpawnPos().y = n; }
    public void setSpawnZ(int n) { d.getSpawnPos().z = n; }
    public void setSpawn(int x, int y, int z) { d.getSpawnPos().set(x, y, z); }
    public long getWorldTime() { return openhouse.mod.beta.SWorld.clock(d); }
    public void setWorldTime(long t) { d.setWorldTime(t); }
    public long getSizeOnDisk() { return d.getSizeOnDisk(); }
    public void setSizeOnDisk(long n) { d.setSizeOnDisk(n); }
    public CompoundTag getPlayerNBTTagCompound() { return d.getPlayerTag(); }
    public int getDimension() { return w == null ? 0 : WorldProvider.of(w).worldType; }
    public String getWorldName() { return d.getWorldName(); }
    public int getSaveVersion() { return d.getSaveVersion(); }
    public void setSaveVersion(int n) { d.setSaveVersion(n); }
    public long getLastTimePlayed() { return d.getLastTimePlayed(); }
    public CompoundTag getNBTTagCompound() { return LevelData.serialize(d, d.getPlayerTag()); }

    Weather now() { return w == null ? null : w.getWeatherManager().getCurrentWeather(); }
    public boolean getThundering() { return now() == Weathers.OVERWORLD_STORM; }

    static java.lang.reflect.Field falls;
    static { try { falls = Weather.class.getField("isPrecipitation"); } catch (ReflectiveOperationException ignored) { } }
    public static boolean wet(Weather n) {
        if (falls == null || n == null) return n instanceof net.minecraft.core.world.weather.IPrecipitation;
        try { return falls.getBoolean(n); } catch (ReflectiveOperationException e) { return false; }
    }
    public boolean getRaining() { return wet(now()); }
    public int getRainTime() { return w == null ? 0 : (int) w.getWeatherManager().getWeatherDuration(); }
    public int getThunderTime() { return getRainTime(); }
    public void setRaining(boolean b) { if (w != null && !w.isClientSide && b != getRaining()) w.getWeatherManager().overrideWeather(b ? Weathers.OVERWORLD_RAIN : Weathers.OVERWORLD_CLEAR); }
    public void setThundering(boolean b) { if (w != null && !w.isClientSide && b != getThundering()) w.getWeatherManager().overrideWeather(b ? Weathers.OVERWORLD_STORM : getRaining() ? Weathers.OVERWORLD_RAIN : Weathers.OVERWORLD_CLEAR); }
    public void setRainTime(int n) { if (w != null && !w.isClientSide && now() != null) w.getWeatherManager().overrideWeather(now(), n); }
    public void setThunderTime(int n) { if (getThundering()) setRainTime(n); }
}
