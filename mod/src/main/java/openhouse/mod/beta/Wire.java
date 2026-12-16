package openhouse.mod.beta;

import com.mojang.nbt.NbtIo;
import com.mojang.nbt.tags.CompoundTag;
import net.minecraft.core.block.entity.TileEntity;
import net.minecraft.core.entity.Entity;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.Item;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.player.inventory.container.ContainerInventory;
import net.minecraft.core.player.inventory.menu.MenuAbstract;
import net.minecraft.core.player.inventory.slot.Slot;
import net.minecraft.core.world.World;
import openhouse.mod.beta.game.BetaWorld;
import openhouse.mod.beta.game.Block;
import openhouse.mod.beta.game.Minecraft;
import openhouse.mod.beta.ml.BaseMod;
import openhouse.mod.beta.ml.ModLoader;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.lang.reflect.Array;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Collection;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class Wire {
    static final int MAX_DEPTH = 5, MAX_OBJ = 1500;
    public static final int BIG = 2 << 20;

    static final int[] HOW_MANY = { 6000, 1500, 300, 60 };
    Map<Object, Boolean> near;
    int deepest, lost;
    boolean by_id;
    public static void args(Player me, DataOutputStream o, Object[] args) throws IOException {
        java.io.ByteArrayOutputStream bo = null;
        for (int n : HOW_MANY) {
            Wire w = new Wire(me);
            w.near = w.nearest(args, n);
            if (w.near.size() >= n) { w.know = w.statics(w.near); w.near = w.nearest(args, n); }
            bo = new java.io.ByteArrayOutputStream();
            DataOutputStream d = new DataOutputStream(bo);
            for (Object a : args) w.put(d, a);
            if (bo.size() < BIG / 2 && w.deepest < 400) break;
        }
        bo.writeTo(o);
    }
    Map<Object, Boolean> nearest(Object[] roots, int n) {
        Map<Object, Boolean> in = new IdentityHashMap<>();
        java.util.ArrayDeque<Object> q = new java.util.ArrayDeque<>();
        for (Object r : roots) if (big(r) && in.put(r, true) == null) q.add(r);
        while (!q.isEmpty() && in.size() < n) {
            Object v = q.poll();
            if (!known(v)) for (Object x : inside(v)) if (big(x) && in.size() < n && in.put(x, true) == null) q.add(x);
        }
        return in;
    }

    static final class At { final Object of, step; At(Object of, Object step) { this.of = of; this.step = step; } }
    Map<Object, At> know;
    final Map<Object, Boolean> heavy = new IdentityHashMap<>();
    boolean known(Object v) {
        if (know == null || !know.containsKey(v)) return false;
        Boolean b = heavy.get(v);
        if (b == null) { Wire w = new Wire(me); heavy.put(v, b = w.nearest(new Object[]{ v }, 40).size() >= 40); }
        return b;
    }
    static boolean live(Object v) { return v instanceof Entity || v instanceof TileEntity || v instanceof ItemStack || v instanceof World || v instanceof Guis.Made; }
    Map<Object, At> statics(Map<Object, Boolean> seen_) {
        java.util.Set<Class<?>> cs = new java.util.LinkedHashSet<>();
        for (Object v : seen_.keySet()) for (Class<?> c = v.getClass(); c != null && ours(c); c = c.getSuperclass()) { cs.add(c); cs.add(c.getNestHost()); }
        Map<Object, At> m = new IdentityHashMap<>();
        java.util.ArrayDeque<Object> q = new java.util.ArrayDeque<>();
        for (Class<?> c : cs) if (modded(c)) for (Field f : c.getDeclaredFields()) {
            if (!Modifier.isStatic(f.getModifiers()) || f.getType().isPrimitive()) continue;
            try { f.setAccessible(true); Object v = f.get(null); if (big(v) && !live(v) && m.putIfAbsent(v, new At(c, f.getName())) == null) q.add(v); } catch (Exception | LinkageError ignored) { }
        }
        while (!q.isEmpty() && m.size() < 40000) {
            Object v = q.poll();
            if (v instanceof Map) { for (Map.Entry<?, ?> e : ((Map<?, ?>) v).entrySet()) if (e.getKey() instanceof String || e.getKey() instanceof Integer) step(m, q, v, e.getKey(), e.getValue()); }
            else if (v instanceof List) { int i = 0; for (Object x : (List<?>) v) step(m, q, v, i++, x); }
            else if (v instanceof Object[]) { int i = 0; for (Object x : (Object[]) v) step(m, q, v, i++, x); }
            else if (!(v instanceof Collection) && ours(v.getClass())) for (Map.Entry<String, Field> e : fields(v.getClass()).entrySet()) try { step(m, q, v, e.getKey(), e.getValue().get(v)); } catch (IllegalAccessException ignored) { }
        }
        return m;
    }
    private void step(Map<Object, At> m, java.util.ArrayDeque<Object> q, Object of, Object how, Object v) {
        if (big(v) && !live(v) && m.putIfAbsent(v, new At(of, how)) == null) q.add(v);
    }
    private void where(DataOutputStream o, Object v) throws IOException {
        java.util.ArrayDeque<Object> steps = new java.util.ArrayDeque<>();
        Object at = v;
        for (; !(at instanceof Class); at = know.get(at).of) steps.push(know.get(at).step);
        str(o, ((Class<?>) at).getName());
        o.writeInt(steps.size());
        for (Object s : steps) put(o, s);
    }
    private Object there(DataInputStream i) throws IOException {
        Class<?> c = find_ours(str(i));
        Object at = null;
        boolean top = true;
        for (int n = i.readInt(); n > 0; n--, top = false) {
            Object s = get(i);
            try {
                if (top) { Field f = c.getDeclaredField((String) s); f.setAccessible(true); at = f.get(null); }
                else if (at instanceof Map) at = ((Map<?, ?>) at).get(s);
                else if (at instanceof List) at = ((List<?>) at).get((Integer) s);
                else if (at instanceof Object[]) at = ((Object[]) at)[(Integer) s];
                else at = at == null ? null : fields(at.getClass()).get(s).get(at);
            } catch (Exception | LinkageError e) { Beta.log_once("no " + s + " in " + c.getName() + " here: " + e); at = null; }
        }
        return at;
    }

    boolean big(Object v) {
        return v != null && v != me && can(v) && !leaf(v) && !(v instanceof ContainerInventory || v instanceof World && !(v instanceof BetaWorld) || v instanceof Minecraft || v instanceof java.util.Random || v instanceof Block || v instanceof Item || v instanceof BaseMod);
    }
    static List<Object> inside(Object v) {
        List<Object> r = new ArrayList<>();
        if (v instanceof ItemStack || v instanceof net.minecraft.core.util.phys.AABB) return r;
        if (v instanceof Object[]) r.addAll(java.util.Arrays.asList((Object[]) v));
        else if (v.getClass().isArray()) return r;
        else if (v instanceof Collection) r.addAll((Collection<?>) v);
        else if (v instanceof Map) { r.addAll(((Map<?, ?>) v).keySet()); r.addAll(((Map<?, ?>) v).values()); }
        else if (Guis.MADE.containsKey(v)) r.addAll(java.util.Arrays.asList(Guis.MADE.get(v).args));
        else for (Field f : fields(v.getClass()).values()) try { if (!f.getType().isPrimitive()) r.add(f.get(v)); } catch (IllegalAccessException ignored) { }
        return r;
    }
    boolean fits(Object v) { return near != null ? !big(v) || near.containsKey(v) || know != null && know.containsKey(v) : leaf(v) || depth < MAX_DEPTH; }

    static final int PIECE = 30000;
    public static List<byte[]> pieces(byte[] b) {
        List<byte[]> r = new ArrayList<>();
        if (b.length <= PIECE) { r.add(b); return r; }
        java.util.zip.Deflater z = new java.util.zip.Deflater(java.util.zip.Deflater.BEST_SPEED);
        z.setInput(b); z.finish();
        byte[] buf = new byte[PIECE];
        for (boolean more = true; more; ) {
            int n = z.deflate(buf, 2, PIECE - 2);
            more = !z.finished();
            buf[0] = 'P'; buf[1] = (byte) (more ? 1 : 0);
            r.add(java.util.Arrays.copyOf(buf, n + 2));
        }
        z.end();
        return r;
    }
    static final java.io.ByteArrayOutputStream PART = new java.io.ByteArrayOutputStream();

    public static byte[] joined(DataInputStream i) throws IOException {
        boolean more = i.readBoolean();
        PART.write(i.readAllBytes());
        if (more && PART.size() < BIG) return null;
        byte[] b = PART.toByteArray();
        PART.reset();
        if (more) throw new IOException("over " + BIG + " bytes");
        b = new java.util.zip.InflaterInputStream(new java.io.ByteArrayInputStream(b)).readNBytes(BIG + 1);
        if (b.length > BIG || b.length > 0 && b[0] == 'P') throw new IOException("odd screen message");
        return b;
    }
    final Player me;
    final Map<Object, Integer> seen = new IdentityHashMap<>();
    final List<Object> got = new ArrayList<>();
    int depth;

    public Wire(Player me) { this.me = me; }

    static final Map<Class<?>, Boolean> OURS = new ConcurrentHashMap<>();

    static boolean ours(Class<?> c) {
        Boolean b = OURS.get(c);
        if (b == null) OURS.put(c, b = whose(c));
        return b;
    }

    public static boolean modded(Class<?> c) { return !c.getName().startsWith("openhouse.") && ours(c); }
    static boolean whose(Class<?> k) {
        if (k.isArray() || k.isPrimitive()) return false;
        String n = k.getName();
        if (n.startsWith(Beta.GAME) || n.startsWith("rubeb.")) return true;
        if (n.startsWith("java.") || n.startsWith("net.minecraft.core.") || n.startsWith("openhouse.")) return false;
        return mod_of(k) != null;
    }

    static BaseMod mod_of(Class<?> k) {
        java.security.CodeSource at = k.getProtectionDomain() == null ? null : k.getProtectionDomain().getCodeSource();
        if (at == null || at.getLocation() == null) return null;
        for (BaseMod m : ModLoader.getLoadedMods()) {
            java.security.CodeSource s = m.getClass().getProtectionDomain().getCodeSource();
            if (s != null && at.getLocation().equals(s.getLocation())) return m;
        }
        return null;
    }
    static Class<?> find(String n) throws ClassNotFoundException { return Class.forName(n, false, Wire.class.getClassLoader()); }
    static Class<?> find_ours(String n) throws IOException {
        try { Class<?> c = find(n); if (ours(c)) return c; } catch (ClassNotFoundException e) { throw new IOException("no class " + n + " here"); }
        throw new IOException(n + " isn't a mod's class");
    }

    static final Map<Class<?>, Map<String, Field>> FIELDS = new ConcurrentHashMap<>();
    static Map<String, Field> fields(Class<?> c) {
        Map<String, Field> m = FIELDS.get(c);
        if (m != null) return m;
        m = new LinkedHashMap<>();
        int lv = 0;
        for (Class<?> p = c; p != null && ours(p); p = p.getSuperclass(), lv++) for (Field f : p.getDeclaredFields()) {
            if (Modifier.isStatic(f.getModifiers()) || f.isSynthetic()) continue;
            try { f.setAccessible(true); } catch (RuntimeException e) { continue; }
            m.put(m.containsKey(f.getName()) ? f.getName() + "@" + lv : f.getName(), f);
        }
        FIELDS.put(c, m);
        return m;
    }

    static final sun.misc.Unsafe U = unsafe();
    static sun.misc.Unsafe unsafe() {
        try { Field f = sun.misc.Unsafe.class.getDeclaredField("theUnsafe"); f.setAccessible(true); return (sun.misc.Unsafe) f.get(null); } catch (Exception e) { return null; }
    }

    public static void str(DataOutputStream o, String s) throws IOException { byte[] b = s.getBytes(java.nio.charset.StandardCharsets.UTF_8); o.writeInt(b.length); o.write(b); }
    public static String str(DataInputStream i) throws IOException {
        int n = i.readInt();
        if (n < 0 || n > 40000) throw new IOException("string of " + n);
        byte[] b = new byte[n];
        i.readFully(b);
        return new String(b, java.nio.charset.StandardCharsets.UTF_8);
    }

    static boolean leaf(Object x) { return x instanceof Number || x instanceof Boolean || x instanceof Character || x instanceof String || x instanceof Enum; }
    static boolean can(Object v) {
        if (v == null || leaf(v)) return true;
        if (v instanceof net.minecraft.core.util.phys.AABB || v.getClass() == java.util.HashSet.class || v.getClass() == java.util.TreeSet.class) return true;
        if (v instanceof World || v instanceof Entity || v instanceof TileEntity || v instanceof ItemStack || v instanceof Item || v instanceof Minecraft) return true;
        if (v instanceof ContainerInventory || v instanceof java.util.Random || v instanceof java.util.Vector || v instanceof ArrayList || v instanceof java.util.LinkedList || v instanceof java.util.HashMap) return true;
        if (v.getClass().isArray()) { Class<?> e = v.getClass().getComponentType(); while (e.isArray()) e = e.getComponentType(); return e.isPrimitive() || e == String.class || e == ItemStack.class || ours(e); }
        return Guis.MADE.containsKey(v) || ours(v.getClass()) && !(v instanceof MenuAbstract) && !(v instanceof Slot);
    }

    public void put(DataOutputStream o, Object v) throws IOException {
        if (v == null || !can(v) || near == null && (depth > MAX_DEPTH || seen.size() > MAX_OBJ) || near != null && !fits(v)) { o.writeByte(0); return; }
        if (v instanceof Boolean) { o.writeByte(1); o.writeBoolean((Boolean) v); return; }
        if (v instanceof Integer) { o.writeByte(2); o.writeInt((Integer) v); return; }
        if (v instanceof Float) { o.writeByte(3); o.writeFloat((Float) v); return; }
        if (v instanceof Double) { o.writeByte(4); o.writeDouble((Double) v); return; }
        if (v instanceof Long) { o.writeByte(5); o.writeLong((Long) v); return; }
        if (v instanceof Short) { o.writeByte(6); o.writeShort((Short) v); return; }
        if (v instanceof Byte) { o.writeByte(7); o.writeByte((Byte) v); return; }
        if (v instanceof Character) { o.writeByte(8); o.writeChar((Character) v); return; }
        if (v instanceof String) { o.writeByte(9); str(o, (String) v); return; }
        if (v instanceof Enum) { o.writeByte(10); str(o, ((Enum<?>) v).getDeclaringClass().getName()); str(o, ((Enum<?>) v).name()); return; }
        if (v == me) { o.writeByte(11); return; }
        if (v instanceof ContainerInventory) { o.writeByte(12); o.writeInt(((ContainerInventory) v).player.id); return; }
        if (v instanceof World && !(v instanceof BetaWorld)) { o.writeByte(13); return; }
        if (v instanceof Minecraft) { o.writeByte(14); return; }
        if (v instanceof java.util.Random) { o.writeByte(15); return; }
        if (v instanceof Block) { o.writeByte(16); o.writeInt(((Block) v).blockID); return; }
        if (v instanceof Item) { o.writeByte(17); o.writeInt(((Item) v).id); return; }
        if (v instanceof BaseMod) { o.writeByte(18); str(o, v.getClass().getName()); return; }
        if ((deepest = Math.max(deepest, depth + 1)) > 400 && near != null) { o.writeByte(0); return; }
        Integer at = seen.get(v);
        if (at != null) { o.writeByte(19); o.writeInt(at); return; }
        seen.put(v, seen.size());

        if (near != null && (known(v) || !near.containsKey(v))) { o.writeByte(28); where(o, v); return; }
        depth++;
        try { big(o, v); } finally { depth--; }
    }
    private void big(DataOutputStream o, Object v) throws IOException {
        if (v instanceof ItemStack) {
            o.writeByte(20);
            int slot = -1;
            for (int i = 0; i < me.inventory.getContainerSize(); i++) if (me.inventory.getItem(i) == v) slot = i;
            o.writeInt(slot);
            NbtIo.write(((ItemStack) v).writeToNBT(new CompoundTag()), o);
        } else if (v instanceof Entity) {
            o.writeByte(21); o.writeInt(((Entity) v).id); if (by_id) o.writeInt(0); else put_fields(o, v);
        } else if (v instanceof net.minecraft.core.util.phys.AABB) {
            net.minecraft.core.util.phys.AABB b = (net.minecraft.core.util.phys.AABB) v;
            o.writeByte(29);
            for (double d : new double[]{ b.minX, b.minY, b.minZ, b.maxX, b.maxY, b.maxZ }) o.writeDouble(d);
        } else if (v instanceof TileEntity) {
            TileEntity t = (TileEntity) v;
            o.writeByte(22); str(o, v.getClass().getName());
            o.writeInt(t.tilePos.x); o.writeInt(t.tilePos.y); o.writeInt(t.tilePos.z);
            put_fields(o, v);
        } else if (v.getClass().isArray()) {
            int n = Array.getLength(v);
            o.writeByte(23); str(o, v.getClass().getName()); o.writeInt(n);
            for (int i = 0; i < n; i++) put(o, Array.get(v, i));
        } else if (v instanceof Collection) {
            o.writeByte(24); str(o, v instanceof java.util.LinkedList ? "l" : v instanceof java.util.TreeSet ? "t" : v instanceof java.util.HashSet ? "s" : v instanceof java.util.Vector ? "v" : "a"); o.writeInt(((Collection<?>) v).size());
            for (Object x : (Collection<?>) v) put(o, x);
        } else if (v instanceof Map) {
            o.writeByte(25); o.writeInt(((Map<?, ?>) v).size());
            for (Map.Entry<?, ?> e : ((Map<?, ?>) v).entrySet()) { put(o, e.getKey()); put(o, e.getValue()); }
        } else if (Guis.MADE.containsKey(v)) {
            Guis.Made m = Guis.MADE.get(v);
            o.writeByte(26); str(o, m.cls); str(o, m.desc); o.writeInt(m.args.length);
            for (Object a : m.args) put(o, a);
        } else { o.writeByte(27); str(o, v.getClass().getName()); put_fields(o, v); }
    }
    private void put_fields(DataOutputStream o, Object v) throws IOException {
        for (Map.Entry<String, Field> e : fields(v.getClass()).entrySet()) {
            Object x;
            try { x = e.getValue().get(v); } catch (IllegalAccessException ex) { continue; }
            if (!can(x) || x != null && !fits(x)) continue;
            str(o, e.getKey());
            put(o, x);
        }
        o.writeInt(0);
    }

    public Object get(DataInputStream i) throws IOException {
        int k = i.readUnsignedByte();
        switch (k) {
            case 0: return null;
            case 1: return i.readBoolean();
            case 2: return i.readInt();
            case 3: return i.readFloat();
            case 4: return i.readDouble();
            case 5: return i.readLong();
            case 6: return i.readShort();
            case 7: return i.readByte();
            case 8: return i.readChar();
            case 9: return str(i);
            case 10: return an_enum(str(i), str(i));
            case 11: return me;
            case 12: { Entity e = entity(i.readInt()); return e instanceof Player ? ((Player) e).inventory : me.inventory; }
            case 13: return me.world;
            case 14: return Minecraft.theMinecraft;
            case 15: return new java.util.Random();
            case 16: { int id = i.readInt(); return id >= 0 && id < Block.blocksList.length ? Block.blocksList[id] : null; }
            case 17: { int id = i.readInt(); return id >= 0 && id < Item.itemsList.length ? Item.itemsList[id] : null; }
            case 18: { String c = str(i); for (BaseMod m : ModLoader.getLoadedMods()) if (m.getClass().getName().equals(c)) return m; return null; }
            case 19: { int n = i.readInt(); return n >= 0 && n < got.size() ? got.get(n) : null; }
            default:
        }
        int at = got.size();
        got.add(null);
        switch (k) {
            case 20: {
                int slot = i.readInt();
                ItemStack s = ItemStack.readItemStackFromNbt(NbtIo.read(i));

                ItemStack in = slot >= 0 && slot < me.inventory.getContainerSize() ? me.inventory.getItem(slot) : null;
                return done(at, in != null && s != null && in.itemID == s.itemID ? in : s);
            }
            case 21: { Entity e = entity(i.readInt()); if (!by_id) e = stand_in(e); done(at, e); get_fields(i, e); return e; }
            case 22: {
                TileEntity t = a_tile(str(i));
                int x = i.readInt(), y = i.readInt(), z = i.readInt();
                if (t != null) { t.worldObj = me.world; t.tilePos = new net.minecraft.core.world.pos.TilePos(x, y, z); }
                done(at, t);
                get_fields(i, t);
                return t;
            }
            case 23: {
                String c = str(i);
                int n = i.readInt();
                if (n < 0 || n > 70000) throw new IOException("array of " + n);
                Object a;
                try { a = Array.newInstance(find(c).getComponentType(), n); } catch (ClassNotFoundException e) { throw new IOException(c); }
                done(at, a);
                for (int j = 0; j < n; j++) { Object v = get(i); if (v != null) try { Array.set(a, j, v); } catch (IllegalArgumentException ignored) { } }
                return a;
            }
            case 24: {
                String c = str(i);
                Collection<Object> l = c.equals("l") ? new java.util.LinkedList<>() : c.equals("t") ? new java.util.TreeSet<>() : c.equals("s") ? new java.util.HashSet<>() : c.equals("v") ? new java.util.Vector<>() : new ArrayList<>();
                done(at, l);
                for (int n = i.readInt(); n > 0; n--) { Object x = get(i); if (x != null || l instanceof List) l.add(x); }
                return l;
            }
            case 25: {
                Map<Object, Object> m = new java.util.HashMap<>();
                done(at, m);
                for (int n = i.readInt(); n > 0; n--) { Object a = get(i); m.put(a, get(i)); }
                return m;
            }
            case 26: return done(at, a_made(i));
            case 27: {
                Class<?> c = find_ours(str(i));
                Object v;
                try { v = BetaWorld.class.isAssignableFrom(c) ? BetaWorld.empty(c.asSubclass(BetaWorld.class)) : U.allocateInstance(c); } catch (InstantiationException e) { throw new IOException(c.getName() + ": " + e); }
                done(at, v);
                get_fields(i, v);
                return v;
            }
            case 29: return done(at, net.minecraft.core.util.phys.AABB.getPermanentBB(i.readDouble(), i.readDouble(), i.readDouble(), i.readDouble(), i.readDouble(), i.readDouble()));
            case 28: return done(at, there(i));
            default: throw new IOException("kind " + k);
        }
    }
    private Object a_made(DataInputStream i) throws IOException {
        String c = str(i), d = str(i);
        int n = i.readInt();
        if (n < 0 || n > 64) throw new IOException(n + " arguments");
        Object[] a = new Object[n];
        for (int j = 0; j < n; j++) a[j] = get(i);
        find_ours(c.replace('/', '.'));
        return Guis.make(c, d, a);
    }
    private static Object an_enum(String c, String n) {
        try { Class<?> e = find(c); if (e.isEnum()) for (Object x : e.getEnumConstants()) if (((Enum<?>) x).name().equals(n)) return x; } catch (ClassNotFoundException ignored) { }
        return null;
    }
    private static TileEntity a_tile(String c) {
        try {
            Class<?> tc = find(c);
            if (!TileEntity.class.isAssignableFrom(tc)) return null;
            try { java.lang.reflect.Constructor<?> nk = tc.getDeclaredConstructor(); nk.setAccessible(true); return (TileEntity) nk.newInstance(); }
            catch (ReflectiveOperationException e) { return (TileEntity) U.allocateInstance(tc); }
        } catch (ReflectiveOperationException e) { Beta.log_once("no tile entity " + c + " for a screen: " + e); return null; }
    }

    private Entity stand_in(Entity e) {
        if (!(e instanceof net.minecraft.core.entity.Mob) || e instanceof Player || !ours(e.getClass())) return e;
        try {
            Entity n = (Entity) U.allocateInstance(e.getClass());
            for (Class<?> c = e.getClass(); c != Object.class; c = c.getSuperclass()) for (Field f : c.getDeclaredFields()) if (!Modifier.isStatic(f.getModifiers())) { f.setAccessible(true); f.set(n, f.get(e)); }
            return n;
        } catch (ReflectiveOperationException | RuntimeException x) { Beta.log_once("no copy of " + e.getClass().getName() + ": " + x); return e; }
    }
    private Object done(int at, Object v) { got.set(at, v); return v; }
    private void get_fields(DataInputStream i, Object v) throws IOException {
        Map<String, Field> fs = v == null ? java.util.Collections.emptyMap() : fields(v.getClass());
        for (String n; !(n = str(i)).isEmpty(); ) {
            Object x = get(i);
            Field f = fs.get(n);
            if (f != null && (x != null || !f.getType().isPrimitive())) set(f, v, x);
        }
    }
    static void set(Field f, Object on, Object x) {
        try { f.set(on, x); } catch (IllegalAccessException | IllegalArgumentException ignored) { }
    }
    Entity entity(int id) {
        if (id == me.id) return me;
        for (Entity e : me.world.entities) if (e.id == id) return e;
        lost++;
        return null;
    }

    public static final Object NIL = new Object();

    public static void leaves(Object[] roots, Map<String, Object> out) {
        Map<Object, Boolean> been = new IdentityHashMap<>();
        for (int i = 0; i < roots.length; i++) walk(i + "", roots[i], 0, out, been);
    }
    static boolean deep(Object v) { return v != null && !(v instanceof BaseMod) && !(v instanceof Minecraft) && !(v instanceof Block) && !(v instanceof Item) && !v.getClass().isArray() && !leaf(v) && (ours(v.getClass()) || Guis.MADE.containsKey(v)); }
    static void walk(String path, Object v, int d, Map<String, Object> out, Map<Object, Boolean> been) {
        if (!deep(v) || d > 3 || out.size() > 600 || been.put(v, true) != null) return;

        Guis.Made m = Guis.MADE.get(v);
        if (m != null) { for (int i = 0; i < m.args.length; i++) walk(path + "." + i, m.args[i], d + 1, out, been); return; }
        for (Map.Entry<String, Field> e : fields(v.getClass()).entrySet()) {
            Object x;
            try { x = e.getValue().get(v); } catch (IllegalAccessException ex) { continue; }
            String p = path + "." + e.getKey();
            if (x == null ? thing(e.getValue().getType()) : deep(x) && thing(x.getClass())) out.put(p + "!", new Thing(x));
            if (x == null) { if (e.getValue().getType() == String.class) out.put(p, NIL); }
            else if (leaf(x)) out.put(p, x);
            else if (x.getClass().isArray() && x.getClass().getComponentType().isPrimitive() && Array.getLength(x) <= 256) out.put(p, copy(x));
            else walk(p, x, d + 1, out, been);
        }
    }

    public static final class Thing {
        public final Object it;
        Thing(Object o) { it = o; }
        @Override public boolean equals(Object o) { return o instanceof Thing && kind(((Thing) o).it) == kind(it); }
        @Override public int hashCode() { return java.util.Objects.hashCode(kind(it)); }
        static Class<?> kind(Object o) { return o == null ? null : o.getClass(); }
    }
    static boolean thing(Class<?> c) {
        return ours(c) && !TileEntity.class.isAssignableFrom(c) && !Entity.class.isAssignableFrom(c) && !MenuAbstract.class.isAssignableFrom(c) && !BaseMod.class.isAssignableFrom(c)
            && !Item.class.isAssignableFrom(c) && !Block.class.isAssignableFrom(c) && !openhouse.mod.beta.game.GuiScreen.class.isAssignableFrom(c);
    }
    static Object copy(Object a) { int n = Array.getLength(a); Object c = Array.newInstance(a.getClass().getComponentType(), n); System.arraycopy(a, 0, c, 0, n); return c; }
    public static boolean same(Object a, Object b) { return a == b || a != null && b != null && java.util.Arrays.deepEquals(new Object[]{ a }, new Object[]{ b }); }

    public static void apply(Object[] roots, String path, Object v) {
        if (path.endsWith("!")) path = path.substring(0, path.length() - 1);
        String[] s = path.split("\\.");
        int i = Integer.parseInt(s[0]);
        Object at = i < roots.length ? roots[i] : null;
        for (int k = 1; at != null && k < s.length; k++) {
            Guis.Made m = Guis.MADE.get(at);
            if (m != null) { int n = Integer.parseInt(s[k]); at = n < m.args.length ? m.args[n] : null; continue; }
            Field f = fields(at.getClass()).get(s[k]);
            if (f == null) return;
            if (k == s.length - 1) { set(f, at, v); return; }
            try { at = f.get(at); } catch (IllegalAccessException e) { return; }
        }
    }
}
