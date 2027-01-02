package openhouse.mod.beta.jar;

import net.minecraft.core.WeightedRandomLootObject;
import net.minecraft.core.entity.Mob;
import net.minecraft.core.entity.animal.MobSheep;
import net.minecraft.core.entity.monster.MobSkeleton;
import net.minecraft.core.entity.monster.MobZombiePig;
import net.minecraft.core.item.ItemStack;
import openhouse.mod.beta.Beta;

import java.io.InputStream;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class Drops {
    private Drops() { }
    private static final Map<Class<?>, Method> item = new ConcurrentHashMap<>(), all = new ConcurrentHashMap<>();

    public static void load(String id, ClassLoader cl) {
        try (InputStream in = cl.getResourceAsStream("rubeb/" + id + "/drops.txt")) {
            if (in == null) return;
            for (String l : new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\n")) {
                String[] t = l.trim().split(" ");
                if (t.length < 4) continue;
                try {
                    Class<?> mob = Class.forName(t[3], false, cl);
                    Method m = Class.forName(t[1], true, cl).getDeclaredMethod(t[2], mob);
                    m.setAccessible(true);
                    (t[0].equals("item") ? item : all).put(mob, m);
                } catch (Throwable e) { Beta.log(id + "'s drops for " + t[3] + ": " + e); }
            }
        } catch (java.io.IOException e) { Beta.log(id + " drops: " + e); }
    }

    private static Method find(Map<Class<?>, Method> from, Mob m, boolean item) {

        if (from.isEmpty() || !m.getClass().getName().startsWith("net.minecraft.")) return null;
        for (Class<?> k = m.getClass(); k != Mob.class && k != null; k = k.getSuperclass()) {
            Method x = from.get(k);
            if (x != null) return x;
            if (item && k == MobZombiePig.class) return null;
        }
        return null;
    }

    public static int item(Mob m) {
        Method x = find(item, m, true);
        if (x == null) return -1;
        try { return Math.max(0, (Integer) x.invoke(null, m)); }
        catch (Throwable t) { broke(x, t); return -1; }
    }

    public static boolean run(Mob m) {
        Method x = find(all, m, false);
        if (x == null) return false;
        try { x.invoke(null, m); return true; }
        catch (Throwable t) { broke(x, t); return false; }
    }

    public static List<WeightedRandomLootObject> list(Mob m, List<WeightedRandomLootObject> was) {
        if (item.isEmpty() || m instanceof MobSheep || m instanceof MobSkeleton) return was;
        int id = item(m);
        if (id < 0) return was;
        List<WeightedRandomLootObject> l = new ArrayList<>();
        if (id > 0) l.add(new WeightedRandomLootObject(new ItemStack(Beta.item_to_bta(id), 1, 0), 0, 2));
        return l;
    }
    private static void broke(Method x, Throwable t) { Beta.log_once(x.getDeclaringClass().getSimpleName() + "." + x.getName() + ": " + (t.getCause() != null ? t.getCause() : t)); }
}
