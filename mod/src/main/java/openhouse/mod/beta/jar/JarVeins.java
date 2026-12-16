package openhouse.mod.beta.jar;

import net.minecraft.core.world.World;
import openhouse.mod.beta.ml.BaseMod;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.reflect.Method;
import java.util.Random;

public final class JarVeins extends BaseMod {
    private final MethodHandle run;
    private final boolean nether;
    private final String id;

    public JarVeins(Method m, String id) throws IllegalAccessException { run = MethodHandles.lookup().unreflect(m); nether = m.getName().equals("nether$"); this.id = id; }

    @Override public String Version() { return "1"; }
    @Override public String toString() { return id + "'s " + (nether ? "nether" : "land"); }
    @Override public void GenerateSurface(World w, Random r, int x, int z) { if (!nether) go(w, r, x, z); }
    @Override public void GenerateNether(World w, Random r, int x, int z) { if (nether) go(w, r, x, z); }
    private void go(World w, Random r, int x, int z) {
        try { run.invoke(w, r, x >> 4, z >> 4); }
        catch (RuntimeException | Error e) { throw e; }
        catch (Throwable t) { throw new IllegalStateException(t); }
    }
}
