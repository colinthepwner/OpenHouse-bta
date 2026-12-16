package openhouse.mod;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.world.World;
import net.minecraft.core.world.chunk.Chunk;
import net.minecraft.core.world.generate.chunk.ChunkDecorator;
import net.minecraft.core.world.generate.chunk.ChunkGenerator;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

public final class Terrain71 {
    private Terrain71() { }
    static final Map<Object, Integer> base = Collections.synchronizedMap(new IdentityHashMap<>());
    static final ThreadLocal<Object[]> next = new ThreadLocal<>();
    static final ThreadLocal<Boolean> more = new ThreadLocal<>();
    static volatile boolean moaned;

    public static void give(CallbackInfoReturnable<Object> cir, Object gen) {
        try {
            Object deco = get(ChunkGenerator.class, "decorator", gen), world = get(ChunkGenerator.class, "world", gen);

            if (deco instanceof ChunkDecorator && world != null && !base.isEmpty() && !tuned(deco)) { next.set(new Object[]{world, deco}); return; }
        } catch (Throwable t) { System.out.println("[OpenHouse] old worldgen library kept its own generator: " + t); }
        cir.setReturnValue(gen);
    }
    static Object get(Class<?> c, String name, Object o) throws Exception { Field f = c.getDeclaredField(name); f.setAccessible(true); return f.get(o); }
    static boolean tuned(Object deco) {
        for (Field f : deco.getClass().getFields()) {
            if (!Modifier.isStatic(f.getModifiers())) continue;
            try {
                Object conf = f.get(null);
                if (conf != null && Boolean.TRUE.equals(conf.getClass().getMethod("getConfigOverride").invoke(conf))) return true;
            } catch (ReflectiveOperationException e) { }
        }
        return false;
    }

    public static ChunkDecorator take(World w) {
        Object[] n = next.get();
        if (n == null) return null;
        next.remove();
        return n[0] == w ? (ChunkDecorator) n[1] : null;
    }

    public static void after(ChunkDecorator d, Chunk c) {
        Boolean was = more.get();
        more.set(true);
        try { d.decorate(c); }
        catch (Throwable t) { if (!moaned) { moaned = true; System.out.println("[OpenHouse] a mod's world features failed in a chunk: " + t); t.printStackTrace(System.out); } }
        finally { if (was == null) more.remove(); else more.set(was); }
    }
    public static boolean more() { return more.get() != null; }

    static final String[] DECOS = {"overworld.api.ChunkDecoratorOverworldAPI", "nether.api.ChunkDecoratorNetherAPI", "retro.api.ChunkDecoratorRetroAPI", "hell.api.ChunkDecoratorOverworldHellAPI"};
    public static void based(Object init) {
        for (String n : DECOS) {
            try {
                for (Field f : Class.forName("useless.terrainapi.generation." + n, true, init.getClass().getClassLoader()).getFields()) {
                    if (!Modifier.isStatic(f.getModifiers())) continue;
                    Object l = f.get(null);
                    int s = size(l);
                    if (s >= 0) base.putIfAbsent(l, s);
                }
            } catch (Throwable t) { System.out.println("[OpenHouse] old worldgen library: no " + n + ": " + t); }
        }
    }
    static int size(Object l) {
        if (l == null) return -1;
        for (String n : new String[]{"featureFunctionList", "featureFunctionsList"}) {
            try { return ((List<?>) l.getClass().getField(n).get(l)).size(); } catch (ReflectiveOperationException e) { }
        }
        return -1;
    }

    public static int from(Object l) {
        if (more.get() == null) return 0;
        Integer n = base.get(l);
        return n == null ? 0 : n;
    }
}
