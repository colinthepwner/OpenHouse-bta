package openhouse.mod;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;

public final class Bucket7Hook {
    private Bucket7Hook() { }

    public static boolean is(int id) { return id == 16453 || id == 16454 || id == 16455 || id == 16463 || id == 16516; }

    private static MethodHandle fix;
    private static boolean looked;

    public static void fix(Object stack) {
        try {
            if (!looked) {
                looked = true;
                Class<?> k = Class.forName("openhouse.v8.Buckets7");
                fix = MethodHandles.publicLookup().findStatic(k, "fix", MethodType.methodType(void.class, net.minecraft.core.item.ItemStack.class));
            }
            if (fix != null) fix.invoke((net.minecraft.core.item.ItemStack) stack);
        } catch (Throwable ignored) { }
    }

    private static MethodHandle onto;
    private static boolean looked_onto;

    public static net.minecraft.core.item.ItemStack onto(net.minecraft.core.item.ItemStack held, net.minecraft.core.item.ItemStack give) {
        try {
            if (!looked_onto) {
                looked_onto = true;
                Class<?> k = Class.forName("openhouse.v8.Buckets7");
                onto = MethodHandles.publicLookup().findStatic(k, "onto", MethodType.methodType(net.minecraft.core.item.ItemStack.class, net.minecraft.core.item.ItemStack.class, net.minecraft.core.item.ItemStack.class));
            }
            return onto == null ? null : (net.minecraft.core.item.ItemStack) onto.invoke(held, give);
        } catch (Throwable e) {
            return null;
        }
    }

    private static Class<?> theirs;
    private static boolean looked_theirs;
    public static boolean theirs(Object item) {
        if (!looked_theirs) {
            looked_theirs = true;
            try { theirs = Class.forName("openhouse.v8.ItemBucket7"); } catch (ClassNotFoundException | LinkageError ignored) { }
        }
        return theirs != null && theirs.isInstance(item);
    }

    public static Object early(int id) {
        try { return Class.forName("openhouse.v8.Old71").getMethod("early_id", int.class).invoke(null, id); } catch (ReflectiveOperationException | LinkageError e) { return null; }
    }
}
