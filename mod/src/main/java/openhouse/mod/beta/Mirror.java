package openhouse.mod.beta;

import net.minecraft.core.entity.Entity;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.world.data.SynchedEntityData;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

public final class Mirror {
    static final char SEP = '\u0001', NONE = '\u0002';
    static final int MAX = 1000;
    static final float BURST = 20f, REFILL = 0.1f;

    static final class Shape { Field[] f; char[] k; int size_at; boolean own_box; }
    static final ClassValue<Shape> SHAPES = new ClassValue<Shape>() {
        @Override protected Shape computeValue(Class<?> c) {
            List<Field> l = new ArrayList<>();
            Class<?> k = c;
            for (; k != null && Wire.modded(k); k = k.getSuperclass()) {
                Field[] fs;
                try { fs = k.getDeclaredFields(); } catch (Throwable t) { Beta.log_once("fields of " + k.getName() + ": " + t); continue; }
                Arrays.sort(fs, Comparator.comparing(Field::getName));
                for (Field f : fs) if ((f.getModifiers() & (Modifier.STATIC | Modifier.FINAL)) == 0 && kind(f.getType()) != 0) l.add(f);
            }
            Shape s = new Shape();

            for (String n : new String[]{ "texture", "swingProgress" }) try { l.add(k.getField(n)); } catch (Exception ignored) { }
            s.size_at = l.size();
            try { s.own_box = modded(c.getMethod("setPosition", double.class, double.class, double.class).getDeclaringClass()); } catch (Exception ignored) { }
            try { l.add(Entity.class.getField("bbWidth")); l.add(Entity.class.getField("bbHeight")); } catch (Exception ignored) { }
            s.f = l.toArray(new Field[0]);
            s.k = new char[s.f.length];
            for (int i = 0; i < s.f.length; i++) { s.f[i].setAccessible(true); s.k[i] = kind(s.f[i].getType()); }
            return s;
        }
    };
    static char kind(Class<?> c) {
        if (c == int.class) return 'i';
        if (c == boolean.class) return 'z';
        if (c == float.class) return 'f';
        if (c == double.class) return 'd';
        if (c == long.class) return 'l';
        if (c == short.class) return 's';
        if (c == byte.class) return 'b';
        if (c == String.class) return 't';
        if (c == ItemStack.class) return 'a';
        return Entity.class.isAssignableFrom(c) ? 'e' : 0;
    }

    final Entity e;
    final SynchedEntityData d;
    final int id;
    final Shape s;

    Object[] last;
    Object[] seen;
    float[] left;
    int left_at;
    boolean on;
    String got = "";

    Mirror(Entity e, SynchedEntityData d, int id, Shape s) { this.e = e; this.d = d; this.id = id; this.s = s; }

    static boolean modded(Class<?> c) { String n = c.getName(); return !n.startsWith("net.minecraft.") && !n.startsWith("openhouse.") && !n.startsWith("java."); }
    public static Mirror on(Entity e, SynchedEntityData d) {
        if (!Wire.modded(e.getClass())) return null;
        try {
            Shape s = SHAPES.get(e.getClass());
            for (int n = 31; n > 0; n--) {
                try { d.define(n, "", String.class); } catch (IllegalArgumentException x) { continue; }
                return new Mirror(e, d, n, s);
            }
        } catch (Throwable t) { Beta.log_once("no mirror for " + e.getClass().getName() + ": " + t); }
        return null;
    }

    public void send() {
        if (e.world == null || e.world.isClientSide) return;
        on = true;
        try { look(true); } catch (Throwable t) { Beta.log_once("mirror of " + e.getClass().getName() + ": " + t); }
    }

    public String all() { send(); return d.getString(id); }
    public void all(String t) { d.set(id, t); }

    public boolean copy() { return !got.isEmpty() && e.world != null && e.world.isClientSide; }
    public void before() {
        if (e.world == null || !e.world.isClientSide) return;
        if (last != null && e.tickCount % 20 == 0) try { agree(); } catch (Throwable t) { Beta.log_once("mirror of " + e.getClass().getName() + ": " + t); }
        String now = d.getString(id);
        if (now == null || now.equals(got)) return;
        got = now;
        try { take(now); } catch (Throwable t) { Beta.log_once("mirror of " + e.getClass().getName() + ": " + t); }
    }
    public void after() {
        if (!on || e.world == null || e.world.isClientSide) return;
        Ties.seen(e);
        Seen.tick(e);
        try { look(false); } catch (Throwable t) { Beta.log_once("mirror of " + e.getClass().getName() + ": " + t); }
    }

    void look(boolean all) throws IllegalAccessException {
        int n = s.f.length;
        boolean first = last == null;
        if (first) { last = new Object[n]; left = new float[n]; Arrays.fill(left, BURST); left_at = Ties.age; }
        float more = Math.max(0, Ties.age - left_at) * REFILL;
        left_at = Ties.age;
        boolean ch = first;
        for (int i = 0; i < n; i++) {
            if (more > 0 && left[i] < BURST) left[i] = Math.min(BURST, left[i] + more);
            Object v = s.f[i].get(e);
            if (same(v, last[i], s.k[i])) continue;
            if (!all) { if (left[i] < 1f) continue; left[i] -= 1f; }
            last[i] = s.k[i] == 'a' && v != null ? ((ItemStack) v).copy() : v;
            ch = true;
        }
        if (!ch) return;
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < n; i++) {
            String v = text(last[i], s.k[i]);
            if (b.length() + v.length() + 1 > MAX) { Beta.log_once(e.getClass().getName() + " has more fields than fit, clients miss the last " + (n - i)); break; }
            b.append(v).append(SEP);
        }
        d.set(id, b.toString());
    }
    static boolean same(Object a, Object b, char k) {
        if (a == b) return true;
        if (a == null || b == null) return false;
        if (k != 'a') return a.equals(b);
        ItemStack x = (ItemStack) a, y = (ItemStack) b;
        return x.itemID == y.itemID && x.stackSize == y.stackSize && x.getMetadata() == y.getMetadata();
    }
    static String text(Object v, char k) {
        switch (k) {
            case 'z': return Boolean.TRUE.equals(v) ? "1" : "";
            case 't': return v == null ? String.valueOf(NONE) : ((String) v).replace(SEP, ' ');
            case 'a': { if (v == null) return ""; ItemStack a = (ItemStack) v; return a.itemID + " " + a.stackSize + " " + a.getMetadata(); }
            case 'e': return v == null ? "" : Integer.toString(((Entity) v).id);
            case 'f': return (Float) v == 0f ? "" : v.toString();
            case 'd': return (Double) v == 0d ? "" : Float.toString(((Double) v).floatValue());
            default: return ((Number) v).longValue() == 0 ? "" : v.toString();
        }
    }
    Object value(String t, char k, Class<?> want) {
        boolean no = t.isEmpty();
        switch (k) {
            case 'z': return !no;
            case 't': return t.length() == 1 && t.charAt(0) == NONE ? null : t;
            case 'a': {
                if (no) return null;
                String[] p = t.split(" ");
                int it = Integer.parseInt(p[0]);
                return it <= 0 || it >= net.minecraft.core.item.Item.itemsList.length || net.minecraft.core.item.Item.itemsList[it] == null ? null : new ItemStack(it, Integer.parseInt(p[1]), Integer.parseInt(p[2]));
            }
            case 'e': {
                if (no) return null;
                int at = Integer.parseInt(t);
                for (Entity x : e.world.getLoadedEntityList()) if (x.id == at) return want.isInstance(x) ? x : null;
                return null;
            }
            case 'f': return no ? 0f : Float.parseFloat(t);
            case 'd': return no ? 0d : Double.parseDouble(t);
            case 'l': return no ? 0L : Long.parseLong(t);
            case 'i': return no ? 0 : Integer.parseInt(t);
            case 's': return no ? (short) 0 : Short.parseShort(t);
            default: return no ? (byte) 0 : Byte.parseByte(t);
        }
    }

    void agree() throws IllegalAccessException {
        for (int i = 0; i < s.f.length; i++) {
            if (s.k[i] != 'z' && s.k[i] != 't' && s.k[i] != 'a' || last[i] == null && s.k[i] == 'z') continue;
            if (!same(s.f[i].get(e), last[i], s.k[i])) s.f[i].set(e, last[i]);
        }
    }

    void take(String now) throws IllegalAccessException {
        int n = s.f.length;
        boolean first = last == null;
        if (first) { last = new Object[n]; seen = new Object[n]; }
        boolean grew = s.own_box;
        for (int i = 0, at = 0; i < n; i++) {
            int end = now.indexOf(SEP, at);
            if (end < 0) break;
            Object v = value(now.substring(at, end), s.k[i], s.f[i].getType());
            at = end + 1;
            if (!first && same(v, last[i], s.k[i])) continue;
            last[i] = v;
            Object cur = s.f[i].get(e);
            if (!first && (s.k[i] == 'f' || s.k[i] == 'd') && !cur.equals(seen[i])) continue;
            if (!same(cur, v, s.k[i])) { s.f[i].set(e, v); grew |= i >= s.size_at; }
            seen[i] = v;
        }
        if (grew) e.setPos(e.x, e.y, e.z);
    }
}
