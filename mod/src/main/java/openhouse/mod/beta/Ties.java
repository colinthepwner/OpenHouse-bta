package openhouse.mod.beta;

import net.minecraft.core.block.entity.TileEntity;
import net.minecraft.core.entity.Entity;
import net.minecraft.core.entity.Mob;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.world.World;

import openhouse.mod.beta.server.ServerGuis;

import org.joml.primitives.AABBd;
import org.joml.primitives.AABBdc;

import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

public final class Ties {
    static final int EVERY = 10, FAR = 160;
    static final ClassValue<Field[]> FIELDS = new ClassValue<Field[]>() {
        @Override protected Field[] computeValue(Class<?> c) {
            List<Field> l = new ArrayList<>();
            if (Wire.modded(c) && !Mob.class.isAssignableFrom(c) && !Player.class.isAssignableFrom(c)) for (Field f : Wire.fields(c).values()) {
                Class<?> t = f.getType();
                if (TileEntity.class.isAssignableFrom(t) || Wire.modded(t) && !Entity.class.isAssignableFrom(t) && !ml_(t)) l.add(f);
            }
            return l.toArray(new Field[0]);
        }
    };
    private static boolean ml_(Class<?> t) { return openhouse.mod.beta.ml.BaseMod.class.isAssignableFrom(t) || openhouse.mod.beta.game.Block.class.isAssignableFrom(t) || openhouse.mod.beta.game.Item.class.isAssignableFrom(t); }

    static final class Tie { World w; final List<Entity> who = new ArrayList<>(); final List<Field> at = new ArrayList<>(); }
    private static Map<Object, Tie> now = new IdentityHashMap<>();
    private static final Map<Player, Map<Object, Long>> SENT = new WeakHashMap<>();
    static int age;

    private static final Map<Entity, Integer> BORN = new WeakHashMap<>();
    private static int old(Entity e) { Integer b = BORN.putIfAbsent(e, age); return b == null ? 0 : age - b; }

    static void seen(Entity e) {
        Field[] fs = FIELDS.get(e.getClass());
        if (fs.length == 0) return;
        int old = old(e);
        if (age % EVERY != 0 && old > 2) return;
        if (old <= 2) under(e);
        for (Field f : fs) {
            Object v;
            try { v = f.get(e); } catch (IllegalAccessException x) { continue; }
            if (v == null) continue;
            Tie t = now.computeIfAbsent(v, k -> new Tie());
            t.w = e.world; t.who.add(e); t.at.add(f);
        }
    }
    public static void tick(List<Player> online) {
        age++;
        for (Player p : online) aboard(p);
        Map<Object, Tie> m = now;
        now = new IdentityHashMap<>();
        if (m.isEmpty()) return;
        for (Map.Entry<Object, Tie> e : m.entrySet()) try { one(e.getKey(), e.getValue(), online); } catch (Throwable t) { Beta.log_once("what " + e.getValue().who.get(0).getClass().getSimpleName() + " shares: " + t); }
        if (age % EVERY == 1) for (Map<Object, Long> s : SENT.values()) s.keySet().retainAll(m.keySet());
    }

    private static final class Came { final double x, y, z; int n, put; Came(Player p) { x = p.x; y = p.y; z = p.z; } }
    private static final Map<Player, Came> CAME = new WeakHashMap<>();
    private static void under(Entity e) {
        AABBdc b;
        try { b = e.getCollisionAABB(); } catch (Throwable t) { return; }
        if (b != null) for (Player p : e.world.players) if (Math.abs(b.maxY() - p.bb.minY) < 0.3 && b.minX() < p.bb.maxX && b.maxX() > p.bb.minX && b.minZ() < p.bb.maxZ && b.maxZ() > p.bb.minZ) CAME.put(p, new Came(p));
    }
    private static void aboard(Player p) {
        Came c = CAME.get(p);
        if (c == null) CAME.put(p, c = new Came(p));
        if (c.n > 100 || c.put > 2 || ++c.n < 10 || p.vehicle != null || !p.isAlive() || p.y > c.y - 0.5 || Math.abs(p.x - c.x) + Math.abs(p.z - c.z) > 2) return;
        for (Entity e : p.world.getEntitiesWithinAABB(Entity.class, new AABBd(c.x - 0.3, c.y - 1.5, c.z - 0.3, c.x + 0.3, c.y + 0.1, c.z + 0.3))) {
            if (e instanceof Mob || !Wire.modded(e.getClass()) || old(e) < 10) continue;
            AABBdc b;
            try { b = e.getCollisionAABB(); } catch (Throwable t) { continue; }
            if (b == null || b.maxY() > c.y + 0.1) continue;
            c.put++;
            p.fallDistance = 0;
            ((net.minecraft.server.entity.player.PlayerServer) p).playerNetServerHandler.teleport(c.x, c.y + 0.1, c.z);
            return;
        }
    }
    private static void one(Object v, Tie t, List<Player> online) throws IOException {
        Wire w = null;
        long is = 0;
        for (Player p : online) {
            if (p.world != t.w || !near(p, t.who)) continue;
            if (w == null) {
                w = new Wire(p);
                w.by_id = true;
                w.near = w.nearest(new Object[]{ v }, 30000);
                is = 31L * t.who.size() + t.at.size();
                for (Object o : w.near.keySet()) is += o instanceof Entity ? ((Entity) o).id * 2654435761L : o instanceof java.util.Collection ? 7919L * ((java.util.Collection<?>) o).size() : o.getClass().getName().hashCode();
            }
            Map<Object, Long> had = SENT.computeIfAbsent(p, k -> new IdentityHashMap<>());
            Long was = had.put(v, is);
            if (was != null && was == is) continue;
            Wire o = new Wire(p);
            o.by_id = true; o.near = w.near;
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            DataOutputStream d = new DataOutputStream(bo);
            d.writeByte('T');
            d.writeInt(t.who.size());
            for (int i = 0; i < t.who.size(); i++) { d.writeInt(t.who.get(i).id); Wire.str(d, name(t.who.get(i), t.at.get(i))); }
            o.put(d, v);
            if (bo.size() > Wire.BIG) { Beta.log_once(v.getClass().getName() + " is " + bo.size() + " bytes, the players' games can't have it"); continue; }
            ServerGuis.send((net.minecraft.server.entity.player.PlayerServer) p, bo);
        }
    }
    private static String name(Entity e, Field f) { for (Map.Entry<String, Field> x : Wire.fields(e.getClass()).entrySet()) if (x.getValue().equals(f)) return x.getKey(); return ""; }
    private static boolean near(Player p, List<Entity> l) { for (Entity e : l) if (p.distanceToSqr(e) < FAR * FAR) return true; return false; }

    private static final class Late { byte[] b; int left = 60; }
    private static final List<Late> LATE = new ArrayList<>();
    public static void got(Player me, byte[] b) {
        Late l = new Late();
        l.b = b;
        if (!put(me, l)) LATE.add(l);
    }

    public static void client_tick(Player me) {
        if (me == null) { LATE.clear(); return; }
        stand(me);
        if (LATE.isEmpty()) return;
        for (Iterator<Late> i = LATE.iterator(); i.hasNext(); ) if (put(me, i.next())) i.remove();
    }

    private static Entity deck;
    private static int deck_left;
    private static double top(Player me, Entity e) {
        AABBdc b;
        try { b = e.getCollisionAABB(); } catch (Throwable t) { return Double.NaN; }
        return b == null || b.maxX() <= me.bb.minX || b.minX() >= me.bb.maxX || b.maxZ() <= me.bb.minZ || b.minZ() >= me.bb.maxZ ? Double.NaN : b.maxY() - me.bb.minY;
    }
    private static void stand(Player me) {
        if (me.vehicle != null || me.isRemoved()) { deck = null; return; }
        if (deck != null && (--deck_left < 0 || deck.removed || deck.world != me.world)) deck = null;
        if (me.yd > 0.1) return;
        double up = deck == null ? 0 : top(me, deck);
        if (!(up > 0 && up <= 3)) up = 0;
        for (Entity e : me.world.getEntitiesWithinAABB(Entity.class, new AABBd(me.bb.minX - 0.1, me.bb.minY - 0.6, me.bb.minZ - 0.1, me.bb.maxX + 0.1, me.bb.minY + 0.6, me.bb.maxZ + 0.1))) {
            if (e instanceof Mob || !Wire.modded(e.getClass()) || FIELDS.get(e.getClass()).length == 0) continue;
            double d = top(me, e);
            if (d > up && d <= 0.5) up = d;
            if (d > -0.1 && d <= 0.5) { deck = e; deck_left = 20; }
        }
        if (up < 1e-6) return;
        me.setPos(me.x, me.y + up, me.z);
        me.yd = Math.max(me.yd, 0);
    }
    private static boolean put(Player me, Late l) {
        try {
            DataInputStream i = new DataInputStream(new java.io.ByteArrayInputStream(l.b));
            i.readByte();
            Wire w = new Wire(me);
            w.by_id = true;
            int n = i.readInt();
            Entity[] who = new Entity[n];
            String[] at = new String[n];
            for (int k = 0; k < n; k++) { who[k] = w.entity(i.readInt()); at[k] = Wire.str(i); }
            Object v = w.get(i);
            if (w.lost > 0 && --l.left > 0) return false;
            for (int k = 0; k < n; k++) { Field f = who[k] == null ? null : Wire.fields(who[k].getClass()).get(at[k]); if (f != null) Wire.set(f, who[k], v); }
        } catch (Throwable t) { Beta.log_once("what some entities share: " + t); }
        return true;
    }
}
