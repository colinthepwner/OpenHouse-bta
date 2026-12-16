package openhouse.mod.beta.mp;

import net.minecraft.core.entity.Entity;
import net.minecraft.core.entity.Mob;
import net.minecraft.core.net.entity.EntityTracker;
import net.minecraft.core.net.entity.EntityTrackerEntry;
import net.minecraft.core.net.entity.IPacketEntry;
import net.minecraft.core.net.entity.ITrackedEntry;
import net.minecraft.core.net.entity.NetEntityHandler;
import net.minecraft.core.net.packet.Packet;
import net.minecraft.core.net.packet.PacketCustomPayload;
import net.minecraft.core.world.World;
import openhouse.mod.beta.Beta;
import openhouse.mod.beta.ml.ISpawnable;
import openhouse.mod.beta.ml.ModLoaderMp;
import openhouse.mod.beta.ml.NetClientHandlerEntity;
import openhouse.mod.beta.ml.Packet230ModLoader;

import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

public final class MpEntity<T extends Entity> implements IPacketEntry<T>, ITrackedEntry<T> {
    private static final Map<Class<?>, MpEntity<?>> all = Collections.synchronizedMap(new HashMap<>());
    private final Class<T> cls;
    private int far, delay;

    private MpEntity(Class<T> c) { cls = c; }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void add(Class<?> c, int far, int delay) {
        if (!Entity.class.isAssignableFrom(c) || Mob.class.isAssignableFrom(c)) return;
        MpEntity<?> e = all.get(c);
        if (e == null) { all.put(c, e = new MpEntity(c)); NetEntityHandler.registerNetworkEntry(e); }
        e.far = far; e.delay = Math.max(1, delay);
    }

    @Override public Class<T> getAppliedClass() { return cls; }
    @Override public int getTrackingDistance() { return far; }
    @Override public int getMovementPacketDelay() { return delay; }
    @Override public boolean sendMotionUpdates() { return true; }
    @Override public void onEntityTracked(EntityTracker t, EntityTrackerEntry at, T e) { }

    public static boolean knows(Class<?> c) { return all.containsKey(c) || id_of(c) != null; }
    static Integer id_of(Class<?> c) {
        for (int i = -128; i < 128; i++) { NetClientHandlerEntity n = ModLoaderMp.HandleNetClientHandlerEntities(i); if (n != null && n.entityClass == c) return i; }
        return null;
    }
    static Entity owner(Entity e) {
        try { Object o = e.getClass().getField("owner").get(e); return o instanceof Entity ? (Entity) o : null; } catch (ReflectiveOperationException x) { return null; }
    }

    @Override public Packet getSpawnPacket(EntityTrackerEntry at, T e) {
        Integer id = id_of(e.getClass());
        Packet230ModLoader more = null;
        try { if (e instanceof ISpawnable) more = ((ISpawnable) e).getSpawnPacket(); } catch (Throwable t) { Beta.log_once(e.getClass().getSimpleName() + " getSpawnPacket: " + t); }
        if (id == null) Beta.log_once(e.getClass().getSimpleName() + " has no id for clients: they won't see it");
        ByteArrayOutputStream b = new ByteArrayOutputStream();
        try {
            DataOutputStream o = new DataOutputStream(b);
            o.writeByte(0);
            o.writeByte(Wire.SPAWN);
            o.writeInt(e.id); o.writeInt(id == null ? Integer.MIN_VALUE : id);
            o.writeDouble(e.x); o.writeDouble(e.y); o.writeDouble(e.z);
            o.writeFloat(e.yRot); o.writeFloat(e.xRot);
            o.writeDouble(e.xd); o.writeDouble(e.yd); o.writeDouble(e.zd);
            Entity own = owner(e);
            o.writeInt(own == null ? -1 : own.id);
            o.writeBoolean(more != null);
            if (more != null) { more.modId = ModLoaderMp.SPAWN; if (id != null) more.packetType = id; more.writePacketData(o); }
        } catch (IOException x) { throw new IllegalStateException(x); }
        return new PacketCustomPayload(Wire.CHANNEL, b.toByteArray());
    }

    public static Entity read(World w, DataInputStream in) throws IOException {
        int eid = in.readInt(), id = in.readInt();
        double x = in.readDouble(), y = in.readDouble(), z = in.readDouble();
        float yaw = in.readFloat(), pitch = in.readFloat();
        double xd = in.readDouble(), yd = in.readDouble(), zd = in.readDouble();
        int own = in.readInt();
        Packet230ModLoader more = in.readBoolean() ? Wire.mod_packet(in) : null;
        NetClientHandlerEntity n = ModLoaderMp.HandleNetClientHandlerEntities(id);
        if (n == null) return null;
        Entity e;
        try {
            if (more != null && ISpawnable.class.isAssignableFrom(n.entityClass)) {
                e = (Entity) n.entityClass.getConstructor(World.class).newInstance(w);
                ((ISpawnable) e).spawn(more);
            } else {
                e = made(n.entityClass, w, x, y, z);
                if (n.entityHasOwner && own != -1) n.entityClass.getField("owner").set(e, w.getEntityByID(own));
            }
        } catch (Throwable t) {
            Beta.log_once("couldn't make " + n.entityClass.getSimpleName() + " for the server's: " + (t.getCause() != null ? t.getCause() : t));
            return null;
        }
        e.id = eid;
        e.serverPosX = floor(x); e.serverPosY = floor(y); e.serverPosZ = floor(z);
        e.absMoveTo(x, y, z, yaw, pitch);
        e.lerpMotion(xd, yd, zd);
        return e;
    }
    static int floor(double v) { return net.minecraft.core.util.helper.MathHelper.floor(v * 32.0); }
    static Entity made(Class<?> c, World w, double x, double y, double z) throws ReflectiveOperationException {
        try { return (Entity) c.getConstructor(World.class, double.class, double.class, double.class).newInstance(w, x, y, z); }
        catch (NoSuchMethodException e) { return (Entity) c.getConstructor(World.class).newInstance(w); }
    }
}
