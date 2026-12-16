package openhouse.mod.beta;

import com.mojang.nbt.tags.CompoundTag;
import net.minecraft.core.entity.Entity;
import net.minecraft.core.entity.projectile.Projectile;
import net.minecraft.core.net.entity.EntityTracker;
import net.minecraft.core.net.entity.EntityTrackerEntry;
import net.minecraft.core.net.entity.ITrackedEntry;
import net.minecraft.core.net.entity.IVehicleEntry;
import net.minecraft.core.net.entity.NetEntityHandler;
import net.minecraft.core.net.packet.PacketAddEntity;
import net.minecraft.core.world.World;
import openhouse.mod.beta.game.*;

import java.lang.reflect.Constructor;

public final class BetaNet {
    private BetaNet() { }
    static final int FIRST = 7300;
    static boolean done;

    public static synchronized void init() {
        if (done) return;
        done = true;

        Class<?>[] all = { openhouse.mod.beta.game.Entity.class, EntityArrow.class, EntitySnowball.class, EntityEgg.class, EntityFireball.class, EntityTNTPrimed.class,
            EntityMinecart.class, EntityBoat.class, EntityLightningBolt.class, EntityItem.class, EntityPainting.class, EntityFallingSand.class, EntityFish.class };
        for (int i = 0; i < all.length; i++) add(all[i].asSubclass(Entity.class), FIRST + i);
    }
    static <T extends Entity> void add(Class<T> c, int type) { NetEntityHandler.registerNetworkEntry(new Entry<>(c), type); }

    static final class Entry<T extends Entity> implements IVehicleEntry<T>, ITrackedEntry<T> {
        final Class<T> c;
        Entry(Class<T> c) { this.c = c; }
        @Override public Class<T> getAppliedClass() { return c; }
        @Override public int getTrackingDistance() { return 160; }
        @Override public int getMovementPacketDelay() { return 3; }
        @Override public boolean sendMotionUpdates() { return true; }

        @Override public void onEntityTracked(EntityTracker t, EntityTrackerEntry te, T e) { e.sendAdditionalData = true; }
        @Override public PacketAddEntity getSpawnPacket(EntityTrackerEntry te, T e) {
            CompoundTag t = new CompoundTag();
            t.putString("beta", e.getClass().getName());
            Mirror m = e instanceof SEntity.Beta ? ((SEntity.Beta) e).mirror() : null;
            if (m != null) t.putString("fields", m.all());
            int owner = e instanceof Projectile && ((Projectile) e).owner != null ? ((Projectile) e).owner.id : -1;
            return new PacketAddEntity(e, -1, owner, lim(e.xd), lim(e.yd), lim(e.zd), t);
        }
        @Override public Entity getEntity(World w, double x, double y, double z, int meta, boolean has_vel, double xd, double yd, double zd, Entity owner, CompoundTag tag) {
            String n = tag == null ? "" : tag.getString("beta");
            try {
                if (n.isEmpty()) return null;
                Class<?> k = Class.forName(n, false, BetaNet.class.getClassLoader());
                if (!c.isAssignableFrom(k) || local(k)) return null;
                Entity e = make(k, w, x, y, z);
                if (e == null) { Beta.log_once("no constructor of " + n + " to make the client's copy with"); return null; }
                Mirror m = e instanceof SEntity.Beta ? ((SEntity.Beta) e).mirror() : null;
                if (m != null && !tag.getString("fields").isEmpty()) m.all(tag.getString("fields"));
                e.moveTo(x, y, z, 0, 0);
                return e;
            } catch (Throwable t) { Beta.log_once("client copy of " + n + ": " + t); return null; }
        }
    }

    private static final java.util.Map<Class<?>, Boolean> locals = new java.util.concurrent.ConcurrentHashMap<>();
    public static boolean local(Class<?> k) {
        return locals.computeIfAbsent(k, c -> Wire.ours(c) && Wire.mod_of(c) instanceof openhouse.mod.beta.ml.BaseModMp && !openhouse.mod.beta.mp.MpEntity.knows(c));
    }

    static double lim(double d) { return Math.max(-3.9, Math.min(3.9, d)); }

    public static Entity make(Class<?> k, World w, double x, double y, double z) {
        Constructor<?> at = null, any = null;
        for (Constructor<?> c : k.getDeclaredConstructors()) {
            Class<?>[] p = c.getParameterTypes();
            if (p.length == 0 || p[0] != World.class) continue;
            if (p.length == 1) { Entity e = with(c, w); if (e != null) return e; }
            else if (p.length == 4 && p[1] == double.class && p[2] == double.class && p[3] == double.class) at = c;
            else if (any == null || p.length < any.getParameterCount()) any = c;
        }
        Entity e = at == null ? null : with(at, w, x, y, z);
        if (e != null || any == null) return e;
        Class<?>[] p = any.getParameterTypes();
        Object[] a = new Object[p.length];
        a[0] = w;
        for (int i = 1; i < p.length; i++) a[i] = p[i].isPrimitive() ? java.lang.reflect.Array.get(java.lang.reflect.Array.newInstance(p[i], 1), 0) : null;
        return with(any, a);
    }
    static Entity with(Constructor<?> c, Object... a) {
        try { c.setAccessible(true); return (Entity) c.newInstance(a); } catch (Throwable t) { return null; }
    }
}
