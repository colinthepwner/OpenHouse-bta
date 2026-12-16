package openhouse.mod.beta.jar;

import openhouse.mod.beta.Beta;
import openhouse.mod.beta.SEntity;
import openhouse.mod.beta.STileEntity;
import openhouse.mod.beta.game.Block;
import openhouse.mod.beta.game.Chunk;
import openhouse.mod.beta.game.ChunkCoordinates;
import openhouse.mod.beta.game.EnumSkyBlock;
import openhouse.mod.beta.game.EnumStatus;
import openhouse.mod.beta.game.IInventory;
import openhouse.mod.beta.game.Material;
import openhouse.mod.beta.game.MovingObjectPosition;
import openhouse.mod.beta.game.StepSound;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class JarRun {

    static final openhouse.mod.beta.Own<Object, Map<String, Object>> BAG = new openhouse.mod.beta.Own<>();
    public static Object get(Object o, String k) { Map<String, Object> m = BAG.get(o); return m == null ? null : m.get(k); }
    public static void set(Object o, String k, Object v) { if (o != null) BAG.get(o, x -> Collections.synchronizedMap(new HashMap<>())).put(k, v); }

    public static int uni(Object o) { return o instanceof Boolean ? (Boolean) o ? 1 : 0 : o instanceof Character ? (Character) o : o == null ? 0 : ((Number) o).intValue(); }
    public static long unj(Object o) { return o == null ? 0 : ((Number) o).longValue(); }
    public static float unf(Object o) { return o == null ? 0 : ((Number) o).floatValue(); }
    public static double und(Object o) { return o == null ? 0 : ((Number) o).doubleValue(); }

    public static Object mc(Object bta) { if (bta != null) openhouse.mod.beta.client.ClientGuis.fields(); return openhouse.mod.beta.ml.ModLoader.getMinecraftInstance(); }

    public static Object beta(Object o) {
        if (o instanceof net.minecraft.core.block.material.Material) return Material.of((net.minecraft.core.block.material.Material) o);
        if (o instanceof net.minecraft.core.sound.BlockSound) return StepSound.of((net.minecraft.core.sound.BlockSound) o);
        if (o instanceof net.minecraft.core.world.chunk.Chunk) return Chunk.of((net.minecraft.core.world.chunk.Chunk) o);
        if (o instanceof net.minecraft.core.util.phys.HitResult) return MovingObjectPosition.of((net.minecraft.core.util.phys.HitResult) o);
        if (o instanceof net.minecraft.core.enums.LightLayer) return o == net.minecraft.core.enums.LightLayer.Sky ? EnumSkyBlock.Sky : EnumSkyBlock.Block;
        if (o instanceof net.minecraft.core.enums.EnumSleepStatus) return SEntity.status((net.minecraft.core.enums.EnumSleepStatus) o);
        if (o instanceof net.minecraft.core.world.pos.TilePosc) { net.minecraft.core.world.pos.TilePosc p = (net.minecraft.core.world.pos.TilePosc) o; return new ChunkCoordinates(p.x(), p.y(), p.z()); }
        if (o instanceof net.minecraft.core.player.inventory.container.Container) return STileEntity.as_inv(o);
        return block(o);
    }
    public static Object bta(Object o) {
        if (o instanceof Block) return ((Block) o).block;
        if (o instanceof Material) return ((Material) o).bta();
        if (o instanceof Chunk) return ((Chunk) o).c;
        if (o instanceof EnumSkyBlock) return ((EnumSkyBlock) o).bta();
        if (o instanceof EnumStatus) { for (net.minecraft.core.enums.EnumSleepStatus s : net.minecraft.core.enums.EnumSleepStatus.values()) if (s.name().equals(((EnumStatus) o).name())) return s; return net.minecraft.core.enums.EnumSleepStatus.OTHER_PROBLEM; }
        if (o instanceof ChunkCoordinates) return new net.minecraft.core.world.pos.TilePos(((ChunkCoordinates) o).x, ((ChunkCoordinates) o).y, ((ChunkCoordinates) o).z);
        if (o instanceof IInventory) return STileEntity.as_container((IInventory) o);
        return o;
    }
    public static Object block(Object b) {
        if (!up) throw new IllegalStateException(EARLY);
        int id = b instanceof net.minecraft.core.block.Block ? ((net.minecraft.core.block.Block<?>) b).id() : b instanceof net.minecraft.core.block.BlockLogic ? ((net.minecraft.core.block.BlockLogic) b).block.id() : 0;
        return id == 0 ? null : Block.blocksList[Beta.to_beta(id)];
    }

    static final ThreadLocal<Map<String, Object[]>> ARGS = ThreadLocal.withInitial(HashMap::new);
    public static Object[] in(Object[] a, String k) { return ARGS.get().put(k, a); }
    public static void out(Object[] was, String k) { if (was == null) ARGS.get().remove(k); else ARGS.get().put(k, was); }
    public static Object arg(String k, int i, String type) {
        Object[] a = ARGS.get().get(k);
        return a != null ? a[i] : type.equals("net/minecraft/core/util/helper/DamageType") ? net.minecraft.core.util.helper.DamageType.COMBAT : null;
    }

    public static volatile boolean up;
    private static final List<Object[]> LATE = new java.util.ArrayList<>();
    public static synchronized void later(Class<?> c, String name, Object[] args) { LATE.add(new Object[] { c, name, args }); }
    public static synchronized void late(String mod) {
        List<Object[]> mine = new java.util.ArrayList<>();
        LATE.removeIf(l -> ((Class<?>) l[0]).getName().startsWith("rubeb." + mod + ".") && mine.add(l));
        for (Object[] l : mine) try {

            Object b = block(((Object[]) l[2])[0]);
            if (b instanceof Block && !((Block) b).view) continue;
            for (java.lang.reflect.Method m : ((Class<?>) l[0]).getDeclaredMethods()) if (m.getName().equals(l[1])) {
                Object[] v = (Object[]) l[2];
                Class<?>[] p = m.getParameterTypes();

                for (int i = 0; i < p.length; i++) if (v[i] instanceof Integer && p[i] != int.class && p[i].isPrimitive()) {
                    int n = (Integer) v[i];
                    v[i] = p[i] == boolean.class ? (Object) (n != 0) : p[i] == byte.class ? (Object) (byte) n : p[i] == short.class ? (Object) (short) n : (Object) (char) n;
                }
                m.invoke(null, v);
            }
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) { oops(e, l[0] + "." + l[1]); }
    }

    static final Map<String, Integer> BAD = new HashMap<>();

    private static boolean other(Throwable t) {
        if (!up) return t instanceof IllegalStateException && t.getMessage() == EARLY;
        if (!(t instanceof ClassCastException)) return false;
        StackTraceElement[] s = t.getStackTrace();
        return s.length == 0 || s[0].getClassName().contains(".Jar_") && !s[0].getMethodName().endsWith("$b");
    }
    private static final String EARLY = "the game's blocks aren't all made yet";

    private static final java.util.List<Class<?>> HELD = new java.util.ArrayList<>();
    public static synchronized void statics(Class<?> c) {
        if (!up) { HELD.add(c); return; }
        try { c.getMethod("statics$").invoke(null); }
        catch (java.lang.reflect.InvocationTargetException e) { oops(e.getCause(), c.getName() + " statics"); }
        catch (Throwable t) { oops(t, c.getName() + " statics"); }
    }

    public static synchronized void held(String mod) {
        for (Class<?> c : new java.util.ArrayList<>(HELD)) if (c.getName().startsWith("rubeb." + mod + ".")) { HELD.remove(c); statics(c); }
    }

    public static synchronized boolean oops(Throwable t, String what) {
        if (other(t)) return false;
        int n = BAD.merge(what, 1, Integer::sum);
        if (n <= 2) { System.out.println("[RUBE beta] jar edit broke: " + what + ": " + t); for (int i = 0; i < Math.min(6, t.getStackTrace().length); i++) System.out.println("    at " + t.getStackTrace()[i]); }
        if (n == 10) System.out.println("[RUBE beta] jar edit " + what + " is off now, it keeps breaking");
        return n >= 10;
    }
}
