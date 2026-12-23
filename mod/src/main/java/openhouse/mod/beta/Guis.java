package openhouse.mod.beta;

import net.minecraft.core.entity.player.Player;
import net.minecraft.core.player.inventory.menu.MenuAbstract;
import openhouse.mod.beta.client.ClientGuis;
import openhouse.mod.beta.game.ContainerDispenser;
import openhouse.mod.beta.game.ContainerWorkbench;
import openhouse.mod.beta.game.GuiChest;
import openhouse.mod.beta.game.GuiCrafting;
import openhouse.mod.beta.game.GuiDispenser;
import openhouse.mod.beta.game.GuiEditSign;
import openhouse.mod.beta.game.GuiFurnace;
import openhouse.mod.beta.game.GuiScreen;
import openhouse.mod.beta.server.ServerGuis;

import java.lang.reflect.Constructor;
import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiFunction;

public final class Guis {
    private Guis() { }
    public static final String CH = "RUBE:gui";

    public static final class Made {
        public final String cls, desc; public final Object[] args;
        Made(String c, String d, Object[] a) { cls = c; desc = d; args = a; }
    }
    public static final Map<Object, Made> MADE = Collections.synchronizedMap(new WeakHashMap<>());
    static final Map<String, Constructor<?>> CTORS = new ConcurrentHashMap<>();
    static Made failed;

    public static Object make(String cls, String desc, Object[] a) {
        try {
            Constructor<?> k = CTORS.get(cls + desc);
            if (k == null) {
                Class<?> c = Class.forName(cls.replace('/', '.'), true, Guis.class.getClassLoader());
                for (Constructor<?> x : c.getDeclaredConstructors()) if (java.lang.invoke.MethodType.methodType(void.class, x.getParameterTypes()).toMethodDescriptorString().equals(desc)) k = x;
                if (k == null) throw new NoSuchMethodException(cls + desc);
                k.setAccessible(true);
                CTORS.put(cls + desc, k);
            }
            Object o = k.newInstance(a);
            MADE.put(o, new Made(cls, desc, a));
            return o;
        } catch (Throwable t) {
            Throwable r = t instanceof java.lang.reflect.InvocationTargetException && t.getCause() != null ? t.getCause() : t;
            if (!Beta.server()) throw sneaky(r);
            Beta.log("the server can't make " + cls + ": " + r);
            r.printStackTrace();
            failed = new Made(cls, desc, a);
            return null;
        }
    }
    @SuppressWarnings("unchecked") static <T extends Throwable> RuntimeException sneaky(Throwable t) throws T { throw (T) t; }

    public static void open_mod(Player p, GuiScreen g) { if (g != null || failed != null) open(p, g); }

    public static void open(Player p, GuiScreen g) {
        Made f = failed;
        failed = null;
        if (Beta.server()) { if (p != null) ServerGuis.open(p, g, g == null ? f : MADE.get(g)); }
        else ClientGuis.open(p, g);
    }

    public static final Map<String, BiFunction<Player, Object[], GuiScreen>> BY_ID = new ConcurrentHashMap<>();
    static { BY_ID.put("ModLoaderMP", (p, a) -> { Object g = openhouse.mod.beta.ml.ModLoaderMp.gui_for((Integer) a[0]); return g instanceof GuiScreen ? (GuiScreen) g : null; }); }
    public static void open_id(Player p, MenuAbstract menu, String who, int id, Object... data) {
        if (Beta.server()) { ServerGuis.open_id(p, menu, who, id, data); return; }
        GuiScreen g = by_id(p, who, id, data);
        if (g != null) ClientGuis.open(p, g);
    }
    public static GuiScreen by_id(Player p, String who, int id, Object[] data) {
        BiFunction<Player, Object[], GuiScreen> f = BY_ID.get(who);
        if (f == null) { Beta.log("nobody makes screens for " + who); return null; }
        Object[] a = new Object[data.length + 1];
        a[0] = id;
        System.arraycopy(data, 0, a, 1, data.length);
        return f.apply(p, a);
    }

    public static boolean vanilla(Player p, GuiScreen g) {
        Class<?> c = g.getClass();
        if (p == null) return false;
        if (c == GuiChest.class) p.displayContainerScreen(STileEntity.as_container(((GuiChest) g).lowerChestInventory));
        else if (c == GuiCrafting.class) { ContainerWorkbench w = (ContainerWorkbench) ((GuiCrafting) g).inventorySlots; p.displayWorkbenchScreen(new net.minecraft.core.world.pos.TilePos(w.field_711, w.field_712, w.field_713)); }
        else if (c == GuiFurnace.class) p.displayFurnaceScreen(((GuiFurnace) g).furnaceInventory);
        else if (c == GuiDispenser.class) p.displayDispenserScreen(((ContainerDispenser) ((GuiDispenser) g).inventorySlots).field_1551);
        else if (c == GuiEditSign.class) p.displaySignEditorScreen(((GuiEditSign) g).entitySign);
        else return false;
        return true;
    }

    public static boolean quiet;

    public static boolean echo(net.minecraft.core.world.World w, int n) {
        if (w == null || !w.isClientSide) return false;
        ThreadLocal<Integer> t = openhouse.mod.beta.game.Item.ECHO;
        t.set(t.get() + n);
        return true;
    }
    public static void say(Player p, String s) { if (!quiet && p != null && s != null) p.sendMessage(Beta.hues(s)); }
}
