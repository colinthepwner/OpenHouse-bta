package openhouse.mod.beta;

import net.minecraft.core.entity.Entity;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.world.Dimension;
import net.minecraft.core.world.World;
import net.minecraft.core.world.type.WorldTypes;
import net.minecraft.core.world.pos.TilePosc;
import openhouse.mod.beta.game.Block;
import openhouse.mod.beta.game.BlockPortal;
import openhouse.mod.beta.game.IChunkProvider;
import openhouse.mod.beta.game.Teleporter;
import openhouse.mod.beta.game.WorldProvider;
import openhouse.mod.beta.ml.DimensionBase;
import openhouse.mod.beta.ml.Loc;
import openhouse.mod.beta.ml.ModLoader;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class Dims {
    private Dims() { }
    static final Map<Integer, DimensionBase> mine = new ConcurrentHashMap<>();

    static int id(int beta) { return beta == 0 ? 0 : beta == -1 ? 1 : beta > 2 && beta < 100 ? beta : 100 + Math.floorMod(beta, 27); }
    public static boolean mine(Dimension d) { return d != null && mine.containsKey(d.id); }
    private static final java.util.List<net.minecraft.core.world.type.WorldType> types = new java.util.concurrent.CopyOnWriteArrayList<>();
    public static java.util.List<net.minecraft.core.world.type.WorldType> types() { return types; }
    static String key(DimensionBase d) { return openhouse.vt.BetaTex.ns(Beta.mod) + "_" + id(d.number); }

    static boolean taken(int id) {
        try { return ((Map<?, ?>) Dimension.class.getMethod("getDimensionList").invoke(null)).containsKey(id); }
        catch (ReflectiveOperationException e) { return id <= 2 || mine.containsKey(id); }
    }
    public static void add(DimensionBase d) {
        int id = id(d.number);
        if (taken(id)) { Beta.log("dimension " + d.number + " (" + d.worldProvider.getSimpleName() + ") is taken, left out"); return; }
        float scale = 1f;
        try { scale = (float) d.getDistanceScale(new Loc(1.0, 1.0), false).x; } catch (Throwable t) { Beta.log_once("scale of dimension " + d.number + ": " + t); }
        try {
            mine.put(id, d);
            BetaDim t = new BetaDim(d, d.getWorldProvider(), key(d));
            WorldTypes.register(key(d).replaceFirst("_(\\d+)$", ":dim_$1"), t);
            Dimension.registerDimension(id, new Dimension(key(d), Dimension.OVERWORLD, scale, null, t));
            names.put(key(d), d);
            types.add(t);
            Beta.log("dimension " + d.number + " (" + d.worldProvider.getSimpleName() + ") is " + id + " here");
        } catch (Throwable t) { mine.remove(id); Beta.log("dimension " + d.number + ": " + t); }
    }

    private static final Map<String, DimensionBase> names = new ConcurrentHashMap<>();
    public static void name_all() { for (Map.Entry<String, DimensionBase> e : names.entrySet()) ModLoader.AddLocalization("dimension." + e.getKey() + ".name", e.getValue().name); }

    public static WorldProvider make(World w) {
        DimensionBase d = w.dimension == null ? null : mine.get(w.dimension.id);
        WorldProvider p = d == null ? null : d.getWorldProvider();
        if (p != null) { p.registerWorld(w); if (p.worldType == 0) p.worldType = d.number; }
        return p;
    }
    static IChunkProvider chunks(World w) {
        try { WorldProvider p = make(w); return p == null ? null : p.getChunkProvider(); }
        catch (Exception | LinkageError t) { Beta.log_once("generator of " + w.dimension + ": " + t); return null; }
    }

    private static final WorldProvider PLAIN = new openhouse.mod.beta.game.WorldProviderSurface();
    public static <T> T ask(World w, java.util.function.Function<WorldProvider, T> f) {
        try { return f.apply(WorldProvider.of(w)); }
        catch (Exception | LinkageError t) { Beta.log_once("provider of " + (w == null ? null : w.dimension) + ": " + t); return f.apply(PLAIN); }
    }

    private static final ThreadLocal<Player> WHO = new ThreadLocal<>();

    public static Player by(Entity e) { Player was = WHO.get(); WHO.set(e instanceof Player ? (Player) e : null); return was; }
    public static void done(Player was) { if (was == null) WHO.remove(); else WHO.set(was); }
    public static Player who() {
        Player p = WHO.get();
        return p != null ? p : openhouse.mod.beta.game.Minecraft.theMinecraft.field_2806;
    }

    public static boolean used(Block b, World w, TilePosc at, Player p) {
        Player was = by(p);
        boolean echo = Guis.echo(w, 1);
        try { return b.blockActivated(w, at.x(), at.y(), at.z(), p); } finally { done(was); if (echo) Guis.echo(w, -1); }
    }
    private static final ThreadLocal<Block> IN = new ThreadLocal<>();
    public static void touched(Block b, World w, TilePosc at, Entity e) {
        Player was = by(e);
        IN.set(b);
        try { b.onEntityCollidedWithBlock(w, at.x(), at.y(), at.z(), e); } finally { IN.remove(); done(was); }
    }

    private static final Map<Entity, long[]> stood = java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());
    static void standing(Entity e) {
        Block b = IN.get();
        if (!(e instanceof Player) || !(b instanceof BlockPortal) || e.world == null || e.world.isClientSide) return;
        long[] s = stood.computeIfAbsent(e, k -> new long[3]);
        long now = e.tickCount;
        if (now == s[0]) return;
        boolean out = now < s[0] || now - s[0] > 10;
        s[0] = now;
        if (out) { s[1] = 0; s[2] = 0; }
        if (s[2] != 0 || ++s[1] < 80) return;
        s[2] = 1;
        go((Player) e, ((BlockPortal) b).getDimNumber());
    }

    public static void arrived(Player p) { stood.put(p, new long[] { p.tickCount, 0, 1 }); }

    public static void go(Player p, int beta) {
        if (p == null || p.world == null || p.world.isClientSide) return;
        int to = id(beta);
        if (p.dimension == to) to = 0;
        if (!taken(to)) { Beta.log_once("no dimension " + beta + " here"); return; }
        if (Beta.server()) openhouse.mod.beta.server.MpServer.travel(p, to);
        else openhouse.mod.beta.client.MpClient.travel(p, to);
    }

    private static WorldProvider aim;
    public static World world_of(World here, WorldProvider p) {
        aim = p;
        Dimension d = Dimension.getDimensionList().get(aimed());
        World w = d == null || !Beta.server() ? null : openhouse.mod.beta.server.MpServer.world(d.id);
        return w == null ? here : w;
    }
    private static int aimed() {
        if (aim == null) return 0;
        for (Map.Entry<Integer, DimensionBase> e : mine.entrySet()) if (e.getValue().worldProvider == aim.getClass()) return e.getKey();
        return aim.isHellWorld ? 1 : 0;
    }
    public static void change(Player p) {
        if (p == null || p.world == null || p.world.isClientSide) return;
        int to = aimed();
        if (Beta.server()) openhouse.mod.beta.server.MpServer.travel(p, to); else openhouse.mod.beta.client.MpClient.travel(p, to);
    }

    public static void land(World w, Entity e, Dimension from, Dimension to) {
        DimensionBase a = mine.get(to.id), b = mine.get(from.id);
        Teleporter t = a == null ? null : a.getTeleporter();
        if (t == null && b != null) t = b.getTeleporter();
        if (t == null) t = new Teleporter();
        try { t.method_1530(w, e); } catch (Throwable x) { Beta.log_once(t.getClass().getSimpleName() + ": " + x); }
        if (e instanceof Player) { new_in = (Player) e; landed = e.y; }
    }
    private static Player new_in;
    private static double landed;

    public static boolean lift(Player p) {
        if (new_in != p) return false;
        new_in = null;
        int up = p.world == null || mine(p.world.dimension) || p.dimension == 1 ? 0 : LowWorld.up(p.world);
        if (up <= 0 || p.y == landed || p.y < 120 || p.y > 130) return false;
        for (Entity e : new java.util.ArrayList<>(p.world.getLoadedEntityList())) if (e != p && e.tickCount == 0 && !(e instanceof Player) && e.distanceToSqr(p) < 16) e.setPos(e.x, e.y + up, e.z);
        p.setPos(p.x, p.y + up, p.z);
        return true;
    }
}
