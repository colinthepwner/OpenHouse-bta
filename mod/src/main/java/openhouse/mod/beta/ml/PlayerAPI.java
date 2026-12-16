package openhouse.mod.beta.ml;

import net.minecraft.core.entity.player.Player;
import openhouse.mod.beta.Beta;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Predicate;

@SuppressWarnings({"rawtypes", "unchecked"})
public class PlayerAPI {
    public static List<Class> playerBaseClasses = new ArrayList<>();

    private static final ClassValue<Field> AT = new ClassValue<Field>() {
        @Override protected Field computeValue(Class<?> c) { try { return c.getField("papi$bases"); } catch (NoSuchFieldException e) { return null; } }
    };
    private static final Map<String, Integer> bad = new HashMap<>();

    public static void RegisterPlayerBase(Class c) { if (!playerBaseClasses.contains(c)) playerBaseClasses.add(c); }
    public static boolean any() { return !playerBaseClasses.isEmpty(); }

    public static List<PlayerBase> playerInit(Player p) {
        List<PlayerBase> l = new ArrayList<>();
        Player was = openhouse.mod.beta.Where.whose;
        openhouse.mod.beta.Where.whose = p;
        for (Class c : playerBaseClasses) try {
            java.lang.reflect.Constructor k = c.getDeclaredConstructor(Player.class);
            k.setAccessible(true);
            l.add((PlayerBase) k.newInstance(p));
        } catch (Throwable t) { Beta.log_once(c.getSimpleName() + " for " + p.getClass().getSimpleName() + ": " + (t.getCause() != null ? t.getCause() : t)); }
        openhouse.mod.beta.Where.whose = was;
        return l;
    }

    static void made(Player p) {
        if (!any()) return;
        Field f = AT.get(p.getClass());
        if (f == null) return;
        try { f.set(p, playerInit(p)); } catch (IllegalAccessException e) { Beta.log_once("playerapi: " + e); return; }
        each(p, "playerInit", PlayerBase::playerInit);
    }
    static List<PlayerBase> of(Player p) {
        Field f = AT.get(p.getClass());
        if (f == null) return Collections.emptyList();
        try { List<PlayerBase> l = (List<PlayerBase>) f.get(p); return l == null ? Collections.emptyList() : l; } catch (IllegalAccessException e) { return Collections.emptyList(); }
    }
    public static PlayerBase getPlayerBase(Player p, Class c) { for (PlayerBase b : of(p)) if (c.isInstance(b)) return b; return null; }

    private static <T> T ask(PlayerBase b, String what, T no, java.util.function.Function<PlayerBase, T> f) {
        String k = b.getClass().getName() + "." + what;
        if (!bad.isEmpty() && bad.getOrDefault(k, 0) >= 10) return no;
        Player was = openhouse.mod.beta.Where.whose;
        openhouse.mod.beta.Where.whose = b.player;
        try { return f.apply(b); }
        catch (Throwable t) {
            Beta.log_once(k + ": " + t + (t.getStackTrace().length > 0 ? " at " + t.getStackTrace()[0] : ""));
            synchronized (bad) { bad.merge(k, 1, Integer::sum); }
            return no;
        } finally { openhouse.mod.beta.Where.whose = was; }
    }
    static void each(Player p, String what, Consumer<PlayerBase> f) { for (PlayerBase b : of(p)) ask(b, what, null, x -> { f.accept(x); return null; }); }

    public static boolean took(Player p, String what, Predicate<PlayerBase> f) { boolean r = false; for (PlayerBase b : of(p)) r |= ask(b, what, false, f::test); return r; }

    static <T> T pass(Player p, String what, T v, java.util.function.BiFunction<PlayerBase, T, T> f) { for (PlayerBase b : of(p)) { T was = v; v = ask(b, what, was, x -> f.apply(x, was)); } return v; }

    static <T> T last(Player p, String what, java.util.function.BiFunction<PlayerBase, T, T> f) { return pass(p, what, null, (b, v) -> { T r = f.apply(b, v); return r == null ? v : r; }); }
}
