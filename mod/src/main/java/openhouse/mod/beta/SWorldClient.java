package openhouse.mod.beta;

import net.minecraft.core.entity.Entity;
import net.minecraft.core.world.World;

public final class SWorldClient {
    private SWorldClient() { }

    public static boolean is(Object w) { return w instanceof World && ((World) w).isClientSide; }

    public static void method_1495(World w, int id, Entity e) {
        e.id = id;
        if (is(w) && !Beta.server()) openhouse.mod.beta.client.MpClient.put(w, id, e);
    }
    public static Entity method_1496(World w, int id) { return w == null ? null : w.getEntityByID(id); }
    public static Entity removeEntityFromWorld(World w, int id) {
        Entity e = w == null ? null : w.getEntityByID(id);
        if (e != null && is(w) && !Beta.server()) openhouse.mod.beta.client.MpClient.drop(w, id);
        return e;
    }
}
