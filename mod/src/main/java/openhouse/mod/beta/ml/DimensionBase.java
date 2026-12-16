package openhouse.mod.beta.ml;

import openhouse.mod.beta.Dims;
import openhouse.mod.beta.game.Teleporter;
import openhouse.mod.beta.game.WorldProvider;

import java.util.ArrayList;
import java.util.LinkedList;

@SuppressWarnings({"rawtypes", "unchecked"})
public class DimensionBase {
    public static ArrayList list = new ArrayList();
    public static LinkedList order = new LinkedList();
    static { new DimensionOverworld(); new DimensionNether(); }

    public final int number;
    public final Class worldProvider, teleporter;
    public String name = "Dimension", soundTrigger = "portal.trigger", soundTravel = "portal.travel";

    public DimensionBase(int n, Class provider, Class tele) {
        number = n; worldProvider = provider; teleporter = tele;
        list.add(this);
        if (n != 0 && n != -1) Dims.add(this);
    }
    public static DimensionBase getDimByNumber(int n) { for (Object o : list) if (((DimensionBase) o).number == n) return (DimensionBase) o; return null; }
    public static DimensionBase getDimByProvider(Class c) { for (Object o : list) if (((DimensionBase) o).worldProvider == c) return (DimensionBase) o; return null; }

    public WorldProvider getWorldProvider() { return (WorldProvider) make(worldProvider); }
    public Teleporter getTeleporter() { return (Teleporter) make(teleporter); }
    private Object make(Class c) {
        if (c == null) return null;
        try { java.lang.reflect.Constructor k = c.getDeclaredConstructor(); k.setAccessible(true); return k.newInstance(); }
        catch (Throwable t) { openhouse.mod.beta.Beta.log_once(name + "'s " + c.getSimpleName() + ": " + t); return null; }
    }
    public Loc getDistanceScale(Loc l, boolean leaving) { return l; }

    public static void usePortal(int n) { Dims.go(Dims.who(), n); }
    public static void respawn(boolean b, int n) { }
}
