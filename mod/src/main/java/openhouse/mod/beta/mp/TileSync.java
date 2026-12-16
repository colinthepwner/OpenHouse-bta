package openhouse.mod.beta.mp;

import com.mojang.nbt.NbtIo;
import com.mojang.nbt.tags.CompoundTag;
import net.minecraft.core.block.entity.TileEntity;
import net.minecraft.core.world.World;
import openhouse.mod.beta.Beta;
import openhouse.mod.beta.Tile;

import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.lang.reflect.Array;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

public final class TileSync {
    private TileSync() { }

    static final int EVERY = 10;
    static final double NEAR = 64;

    static final class Last { byte[] sent; int at; boolean own = true, up; }
    private static final Map<TileEntity, Last> last = Collections.synchronizedMap(new WeakHashMap<>());
    private static Last of(TileEntity t) {
        return last.computeIfAbsent(t, k -> { Last n = new Last(); n.at = k.tilePos == null ? 0 : (k.tilePos.x * 7 + k.tilePos.y * 3 + k.tilePos.z * 5 & 0xffff) % EVERY; return n; });
    }

    public static void loaded(TileEntity t) { if (Beta.server()) of(t).up = true; }
    public static boolean up(TileEntity t) { if (!Beta.server()) return true; Last l = last.get(t); return l != null && l.up; }

    public static net.minecraft.core.net.packet.Packet packet(TileEntity t) {
        if (t.worldObj == null || t.worldObj.isClientSide) return null;

        if (!up(t)) return null;
        of(t).own = true;
        try {
            net.minecraft.core.net.packet.PacketTileEntityData p = new net.minecraft.core.net.packet.PacketTileEntityData(t);
            look(t, p.tag);
            return p;
        }
        catch (Throwable e) { Beta.log_once(t.getClass().getSimpleName() + " wouldn't save for the clients: " + e); return null; }
    }

    public static void ticked(TileEntity t) {
        World w = t.worldObj;
        if (w == null || w.isClientSide) return;
        Last l = of(t);
        boolean born = !l.up;
        l.up = true;
        if (++l.at % EVERY != 0 && !born || t.isInvalid()) return;
        if (!openhouse.mod.beta.server.MpServer.near(t, NEAR)) return;
        byte[] now = saved(t);
        boolean same = now == null || Arrays.equals(now, l.sent), first = l.sent == null;
        if (same && !l.own) return;
        l.own = false;
        if (same) { own(t, p -> openhouse.mod.beta.server.MpServer.tile(t, p)); return; }
        l.sent = now;

        if (!first || born) openhouse.mod.beta.server.MpServer.tile(t, now);
        own(t, p -> openhouse.mod.beta.server.MpServer.tile(t, p));
    }

    private static final Map<Class<?>, java.util.Optional<java.lang.reflect.Method>> OWN = Collections.synchronizedMap(new WeakHashMap<>());
    static void own(TileEntity t, java.util.function.Consumer<byte[]> to) {
        java.lang.reflect.Method m = OWN.computeIfAbsent(t.getClass(), c -> {
            for (java.lang.reflect.Method x : c.getMethods()) if (x.getName().equals("getDescriptionPacket") && x.getParameterCount() == 0 && openhouse.mod.beta.game.Packet.class.isAssignableFrom(x.getReturnType())) return java.util.Optional.of(x);
            return java.util.Optional.empty();
        }).orElse(null);
        if (m == null) return;
        try {
            Object p = m.invoke(t);
            byte[] d = p == null ? null : Wire.packet((openhouse.mod.beta.game.Packet) p);
            if (d != null) to.accept(d);
        } catch (Throwable e) { Beta.log_once(t.getClass().getSimpleName() + " has no packet for the clients: " + e); }
    }
    static byte[] saved(TileEntity t) {
        try {
            CompoundTag tag = new CompoundTag();
            t.writeToNBT(tag);
            look(t, tag);
            ByteArrayOutputStream b = new ByteArrayOutputStream();
            DataOutputStream o = new DataOutputStream(b);
            o.writeByte(Wire.TILE);
            NbtIo.write(tag, o);
            return b.toByteArray();
        } catch (Throwable e) { Beta.log_once(t.getClass().getSimpleName() + " wouldn't save for the clients: " + e); return null; }
    }

    static final String LOOK = "rube_look";
    private static final Map<Class<?>, List<Field>> drawn = Collections.synchronizedMap(new WeakHashMap<>());
    static List<Field> drawn(Class<?> c) {
        return drawn.computeIfAbsent(c, k -> { List<Field> l = new ArrayList<>(); for (Field f : fields(k)) if (f.isAnnotationPresent(Drawn.class)) l.add(f); return l; });
    }
    static void look(TileEntity t, CompoundTag tag) throws IllegalAccessException {
        List<Field> l = drawn(t.getClass());
        if (l.isEmpty()) return;
        CompoundTag d = new CompoundTag();
        for (Field f : l) {
            Object v = f.get(t);
            if (v instanceof String) d.putString(f.getName(), (String) v);
            else if (v instanceof Boolean) d.putByte(f.getName(), (byte) ((Boolean) v ? 1 : 0));
            else if (v instanceof Character) d.putInt(f.getName(), (Character) v);
            else if (v != null) d.putLong(f.getName(), ((Number) v).longValue());
        }
        tag.putCompound(LOOK, d);
    }
    public static void looks(TileEntity t, CompoundTag tag) {
        if (!tag.containsKey(LOOK)) return;
        CompoundTag d = tag.getCompound(LOOK);
        boolean other = false;
        for (Field f : drawn(t.getClass())) try {
            String n = f.getName();
            Class<?> k = f.getType();
            if (!d.containsKey(n)) continue;
            Object was = f.get(t);
            if (k == String.class) f.set(t, d.getString(n));
            else if (k == boolean.class) f.setBoolean(t, d.getByte(n) != 0);
            else if (k == char.class) f.setChar(t, (char) d.getInteger(n));
            else if (k == byte.class) f.setByte(t, (byte) d.getLong(n));
            else if (k == short.class) f.setShort(t, (short) d.getLong(n));
            else if (k == int.class) f.setInt(t, (int) d.getLong(n));
            else f.setLong(t, d.getLong(n));
            other |= !f.get(t).equals(was);
        } catch (ReflectiveOperationException | RuntimeException e) { Beta.log_once(t.getClass().getSimpleName() + " look: " + e); }
        if (other && t.worldObj != null) t.worldObj.markBlockNeedsUpdate(t.tilePos.x, t.tilePos.y, t.tilePos.z);
    }

    public static void got(World w, DataInputStream in) throws IOException {
        CompoundTag tag = NbtIo.read(in);
        if (w == null) return;
        TileEntity t = w.getTileEntity(tag.getInteger("x"), tag.getInteger("y"), tag.getInteger("z"));
        if (t instanceof Tile) t.readFromNBT(tag);
    }

    private static final Map<Class<?>, Set<Field>> read_by = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<Class<?>, Integer> probed = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<Class<?>, List<Field>> fields = Collections.synchronizedMap(new WeakHashMap<>());

    public static void again(TileEntity live, CompoundTag tag) {
        int was = face(live);
        renew(live, tag);
        looks(live, tag);
        if (face(live) != was) live.worldObj.markBlockNeedsUpdate(live.tilePos.x, live.tilePos.y, live.tilePos.z);
    }
    static int face(TileEntity t) {
        openhouse.mod.beta.game.Block b = openhouse.mod.beta.STileEntity.getBlockType(t);
        int h = 0;
        if (b != null) try { for (int i = 0; i < 6; i++) h = h * 31 + b.getBlockTexture(t.worldObj, t.tilePos.x, t.tilePos.y, t.tilePos.z, i); } catch (Throwable ignored) { }
        return h;
    }
    static void renew(TileEntity live, CompoundTag tag) {
        Class<?> c = live.getClass();
        TileEntity fresh, bare;
        try { fresh = made(live); bare = made(live); }
        catch (Throwable e) { ((Tile) live).beta_readFromNBT(tag); return; }
        ((Tile) fresh).beta_readFromNBT(tag);
        Set<Field> hit = read_by.computeIfAbsent(c, k -> Collections.synchronizedSet(new HashSet<>()));
        try {
            for (Field f : fields(c)) if (!hit.contains(f) && !same(f.get(bare), f.get(fresh))) hit.add(f);

            if (probed.merge(c, 1, Integer::sum) <= 3) probe(live, tag, hit);
            for (Field f : fields(c)) if (hit.contains(f)) {
                Object v = f.get(fresh), old = f.get(live);
                if (v instanceof Object[] && old instanceof Object[] && v.getClass() == old.getClass() && ((Object[]) v).length == ((Object[]) old).length) {

                    moved(v, fresh, live, new IdentityHashMap<>(), 0);
                    System.arraycopy(v, 0, old, 0, ((Object[]) v).length);
                } else if (Modifier.isFinal(f.getModifiers())) refill(old, v, fresh, live);
                else {
                    if (ours(v) && old != null && old.getClass() == v.getClass()) unsaved(old, v);

                    if (v != old && ours(old) && old instanceof net.minecraft.core.entity.Entity) ((net.minecraft.core.entity.Entity) old).remove();
                    f.set(live, moved(v, fresh, live, new IdentityHashMap<>(), 0));
                }
            } else if (f.get(live) instanceof Collection || f.get(live) instanceof Map) {

                refill(f.get(live), f.get(fresh), fresh, live);
            }
        } catch (ReflectiveOperationException e) { Beta.log_once(c.getSimpleName() + " sync: " + e); }
    }

    static void unsaved(Object old, Object v) throws IllegalAccessException {
        for (Field f : fields(old.getClass())) {
            Object o = f.get(old);
            if (f.getType().isPrimitive() || Modifier.isFinal(f.getModifiers()) || o == null || f.get(v) != null) continue;
            if (o instanceof net.minecraft.core.entity.Entity || o instanceof net.minecraft.core.entity.Entity[]) f.set(v, o);
        }
    }

    public static void gone(TileEntity t) {
        if (t.worldObj == null || !t.worldObj.isClientSide) return;
        Set<net.minecraft.core.entity.Entity> l = new HashSet<>();
        try { held(t, l, new IdentityHashMap<>(), 0); } catch (IllegalAccessException | RuntimeException e) { Beta.log_once(t.getClass().getSimpleName() + " unload: " + e); }
        for (net.minecraft.core.entity.Entity e : l) t.worldObj.setEntityDead(e);
    }
    static void held(Object o, Set<net.minecraft.core.entity.Entity> l, IdentityHashMap<Object, Object> seen, int deep) throws IllegalAccessException {
        if (o == null || deep > 5 || seen.put(o, o) != null) return;
        if (o instanceof Object[]) { for (Object x : (Object[]) o) held(x, l, seen, deep + 1); return; }
        if (o instanceof Collection) { for (Object x : (Collection<?>) o) held(x, l, seen, deep + 1); return; }
        if (!ours(o) || deep > 0 && o instanceof TileEntity) return;
        if (o instanceof net.minecraft.core.entity.Entity) {
            if (!openhouse.mod.beta.BetaNet.local(o.getClass())) return;
            l.add((net.minecraft.core.entity.Entity) o);
        }
        for (Field f : fields(o.getClass())) if (!f.getType().isPrimitive()) held(f.get(o), l, seen, deep + 1);
    }
    @SuppressWarnings({"unchecked", "rawtypes"})
    static void refill(Object old, Object v, TileEntity fresh, TileEntity live) {
        moved(v, fresh, live, new IdentityHashMap<>(), 0);
        try {
            if (old instanceof Collection && v instanceof Collection) { ((Collection) old).clear(); ((Collection) old).addAll((Collection) v); }
            else if (old instanceof Map && v instanceof Map) { ((Map) old).clear(); ((Map) old).putAll((Map) v); }
        } catch (UnsupportedOperationException ignored) { }
    }
    static TileEntity made(TileEntity like) throws ReflectiveOperationException {
        java.lang.reflect.Constructor<? extends TileEntity> k = like.getClass().getDeclaredConstructor();
        k.setAccessible(true);
        TileEntity t = k.newInstance();
        t.worldObj = like.worldObj;
        t.tilePos = like.tilePos;
        return t;
    }
    static List<Field> fields(Class<?> c) {
        return fields.computeIfAbsent(c, k -> {
            List<Field> l = new ArrayList<>();
            for (Class<?> x = k; x != null && x != TileEntity.class && x != openhouse.mod.beta.game.TileEntity.class; x = x.getSuperclass()) for (Field f : x.getDeclaredFields()) {
                if (Modifier.isStatic(f.getModifiers())) continue;
                f.setAccessible(true);
                l.add(f);
            }
            return l;
        });
    }
    static void probe(TileEntity live, CompoundTag tag, Set<Field> hit) {
        try {
            TileEntity odd = made(live);
            Map<Field, Object> was = new java.util.HashMap<>();
            for (Field f : fields(live.getClass())) {
                if (Modifier.isFinal(f.getModifiers()) || hit.contains(f)) continue;
                Class<?> t = f.getType();
                if (t == int.class) f.setInt(odd, 77); else if (t == short.class) f.setShort(odd, (short) 77); else if (t == byte.class) f.setByte(odd, (byte) 77);
                else if (t == long.class) f.setLong(odd, 77); else if (t == float.class) f.setFloat(odd, 77); else if (t == double.class) f.setDouble(odd, 77);
                else if (t == boolean.class) f.setBoolean(odd, !f.getBoolean(odd));
                else continue;
                was.put(f, f.get(odd));
            }
            ((Tile) odd).beta_readFromNBT(tag);
            for (Map.Entry<Field, Object> e : was.entrySet()) if (!e.getValue().equals(e.getKey().get(odd))) hit.add(e.getKey());
        } catch (Throwable ignored) { }
    }

    static boolean same(Object a, Object b) {
        if (a == b) return true;
        if (a == null || b == null) return false;
        if (a.getClass().isArray()) {
            if (a.getClass() != b.getClass() || Array.getLength(a) != Array.getLength(b)) return false;
            for (int i = 0; i < Array.getLength(a); i++) if (!same(Array.get(a, i), Array.get(b, i))) return false;
            return true;
        }
        if (a instanceof Number || a instanceof Boolean || a instanceof Character || a instanceof String || a instanceof Enum) return a.equals(b);
        if (a instanceof Collection) return b instanceof Collection && ((Collection<?>) a).isEmpty() && ((Collection<?>) b).isEmpty();
        if (a instanceof Map) return b instanceof Map && ((Map<?, ?>) a).isEmpty() && ((Map<?, ?>) b).isEmpty();
        if (!ours(a) || a.getClass() != b.getClass()) return false;

        return alike(a, b, 0);
    }
    static boolean alike(Object a, Object b, int deep) {
        if (deep > 2) return true;
        try {
            for (Field f : fields(a.getClass())) {
                Object x = f.get(a), y = f.get(b);
                if (x == y || x instanceof TileEntity && y instanceof TileEntity) continue;
                if (x != null && y != null && ours(x) && x.getClass() == y.getClass()) { if (!alike(x, y, deep + 1)) return false; }
                else if (!same(x, y)) return false;
            }
            return true;
        } catch (IllegalAccessException e) { return false; }
    }

    static boolean ours(Object o) {
        if (o == null || o instanceof Enum || o.getClass().isArray()) return false;
        String n = o.getClass().getName();
        return !n.startsWith("java.") && !n.startsWith("net.minecraft.") && !n.startsWith("com.mojang.") && !n.startsWith("openhouse.") && !n.startsWith("it.unimi.");
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    static Object moved(Object v, TileEntity from, TileEntity to, IdentityHashMap<Object, Object> seen, int deep) {
        if (v == from) return to;
        if (v == null || deep > 6 || seen.put(v, v) != null) return v;
        if (v instanceof Object[]) { Object[] a = (Object[]) v; for (int i = 0; i < a.length; i++) { Object n = moved(a[i], from, to, seen, deep + 1); if (n != a[i]) a[i] = n; } }
        else if (v instanceof List) { List l = (List) v; for (int i = 0; i < l.size(); i++) { Object o = l.get(i), n = moved(o, from, to, seen, deep + 1); if (n != o) l.set(i, n); } }
        else if (v instanceof Map) { for (Map.Entry e : ((Map<Object, Object>) v).entrySet()) { Object n = moved(e.getValue(), from, to, seen, deep + 1); if (n != e.getValue()) e.setValue(n); } }
        else if (v instanceof Collection) { for (Object o : (Collection) v) moved(o, from, to, seen, deep + 1); }
        else if (ours(v) && !(v instanceof TileEntity)) try {
            for (Field f : fields(v.getClass())) {
                if (f.getType().isPrimitive()) continue;
                Object o = f.get(v), n = moved(o, from, to, seen, deep + 1);
                if (n != o && !Modifier.isFinal(f.getModifiers())) f.set(v, n);
            }
        } catch (IllegalAccessException ignored) { }
        return v;
    }
}
