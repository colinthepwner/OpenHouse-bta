package openhouse.mod.beta;

import net.minecraft.core.entity.Entity;
import net.minecraft.core.entity.player.Player;
import openhouse.mod.beta.ml.BaseMod;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class Turns {
    private Turns() { }

    private static final class F { final Field f; final Object on; final boolean told, seen; final int id; F(Field f, Object on, String how, String s) { this.f = f; this.on = on; told = !how.isEmpty(); seen = how.equals("seen"); id = s.hashCode(); } }
    private static final List<F> all = new ArrayList<>();

    private static final Set<String> mp = new HashSet<>();

    public static void load(String id, ClassLoader cl, List<BaseMod> mods) {
        try (InputStream in = cl.getResourceAsStream("rubeb/" + id + "/turns.txt")) {
            if (in == null) return;
            for (String l : new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\n")) {
                String[] t = l.trim().split(" ");
                if (t[0].equals("mp")) mp.add(id);
                if (t.length < 2) continue;
                try {
                    Class<?> c = Class.forName(t[0], false, cl);
                    Field f = c.getDeclaredField(t[1]);
                    f.setAccessible(true);
                    if (Modifier.isStatic(f.getModifiers())) all.add(new F(f, null, t.length > 2 ? t[2] : "", t[0] + " " + t[1]));
                    else for (BaseMod m : mods) if (c.isInstance(m)) all.add(new F(f, m, t.length > 2 ? t[2] : "", t[0] + " " + t[1]));
                } catch (Throwable e) { Beta.log_once("no " + t[1] + " in " + t[0] + ": " + e); }
            }
        } catch (IOException e) { Beta.log_once(id + " turns: " + e); }
    }
    public static boolean mp(BaseMod m) { if (!mp.isEmpty()) for (String id : mp) if (m.getClass().getName().startsWith("rubeb." + id + ".")) return true; return false; }
    public static boolean any_mp() { return !mp.isEmpty(); }

    private static Object[] clean;
    private static final Map<String, Object[]> his = new HashMap<>();
    private static String in;
    public static void to(Player p) {
        if (p == null || p.username == null || p.username.equals(in) || all.isEmpty()) return;
        if (clean == null) clean = read();
        else { his.put(in, read()); write(his.getOrDefault(p.username, clean)); }
        in = p.username;
    }

    private static Object[] read() {
        Object[] o = new Object[all.size()];
        for (int i = 0; i < o.length; i++) try { o[i] = all.get(i).f.get(all.get(i).on); } catch (Throwable t) { all.remove(i); return read(); }
        return o;
    }
    private static void write(Object[] o) { for (int i = 0; i < o.length && i < all.size(); i++) if (!all.get(i).seen) try { all.get(i).f.set(all.get(i).on, o[i]); } catch (Throwable ignored) { } }

    private static final Map<String, Map<Integer, Object>> sent = new HashMap<>();
    public static void left(String name) { sent.remove(name); }
    public static List<Object[]> news(Player p) {
        Map<Integer, Object> was = sent.computeIfAbsent(p.username, k -> new HashMap<>());
        List<Object[]> r = new ArrayList<>();
        for (F f : all) if (f.told) try {
            Object v = f.f.get(f.on);
            if (f.seen) v = v instanceof Entity && ((Entity) v).world == p.world && !((Entity) v).removed ? ((Entity) v).id : 0;
            if (!v.equals(was.put(f.id, v))) r.add(new Object[]{ f.id, v });
        } catch (Throwable ignored) { }
        return r;
    }
    public static void put(DataOutputStream o, List<Object[]> l) throws IOException {
        o.writeShort(l.size());
        for (Object[] e : l) {
            o.writeInt((Integer) e[0]);
            Object v = e[1];
            if (v instanceof Boolean) { o.writeByte('Z'); o.writeBoolean((Boolean) v); }
            else if (v instanceof Character) { o.writeByte('C'); o.writeChar((Character) v); }
            else if (v instanceof Float) { o.writeByte('F'); o.writeFloat((Float) v); }
            else if (v instanceof Double) { o.writeByte('D'); o.writeDouble((Double) v); }
            else if (v instanceof Long) { o.writeByte('J'); o.writeLong((Long) v); }
            else { o.writeByte('I'); o.writeInt(((Number) v).intValue()); }
        }
    }

    private static final Map<F, Integer> late = new HashMap<>();
    public static void find(net.minecraft.core.world.World w) {
        if (late.isEmpty() || w == null) return;
        for (Entity e : new ArrayList<>(w.getLoadedEntityList())) for (F f : new ArrayList<>(late.keySet())) if (e.id == late.get(f)) { late.remove(f); try { f.f.set(f.on, e); } catch (Throwable ignored) { } }
    }
    public static void got(DataInputStream i) throws IOException {
        for (int n = i.readUnsignedShort(); n > 0; n--) {
            int id = i.readInt();
            Object v;
            switch (i.readByte()) {
                case 'Z': v = i.readBoolean(); break;
                case 'C': v = i.readChar(); break;
                case 'F': v = i.readFloat(); break;
                case 'D': v = i.readDouble(); break;
                case 'J': v = i.readLong(); break;
                default: v = i.readInt();
            }
            for (F f : all) if (f.id == id) try {
                if (f.seen) { if ((Integer) v == 0) { late.remove(f); f.f.set(f.on, null); } else late.put(f, (Integer) v); continue; }
                Class<?> t = f.f.getType();
                f.f.set(f.on, t == byte.class ? (Object) ((Integer) v).byteValue() : t == short.class ? (Object) ((Integer) v).shortValue() : v);
            } catch (Throwable ignored) { }
        }
    }
}
