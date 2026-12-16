package openhouse.mod.beta;

import net.minecraft.core.entity.Entity;
import net.minecraft.core.entity.player.Player;

public final class Ride {
    private Ride() { }

    public static void after(Entity e, Entity rid) {
        if (e.world == null) return;
        boolean off = e.passenger != rid;
        if (e.world.isClientSide) {

            if (off && e.passenger == null && !e.removed && !rid.removed && !rid.isSneaking()) { e.passenger = rid; rid.vehicle = e; e.positionRider(); }
            if (rid instanceof Player && rid.vehicle == e) openhouse.mod.beta.client.MpClient.riding((Player) rid);
            return;
        }
        if (!off) return;
        if (rid.vehicle == e) rid.vehicle = null;
        if (rid.vehicle == null) off(rid);
    }
    public static void off(Entity rid) {
        if (rid instanceof Player && !rid.world.isClientSide && Beta.server()) openhouse.mod.beta.server.MpServer.off((Player) rid);
    }

    private static final java.util.Map<Player, float[]> PUSH = new java.util.WeakHashMap<>();
    public static void steer(Player p, boolean jump, float ahead, float side) {
        if (p.vehicle == null) return;
        set_jump(p, jump);
        PUSH.put(p, new float[] { ahead, side });
    }
    public static void tick() {
        for (java.util.Iterator<java.util.Map.Entry<Player, float[]>> it = PUSH.entrySet().iterator(); it.hasNext(); ) {
            java.util.Map.Entry<Player, float[]> e = it.next();
            Player p = e.getKey();
            boolean on = p.vehicle != null && !p.removed;
            put(0, p, on ? e.getValue()[0] : 0F);
            put(1, p, on ? e.getValue()[1] : 0F);
            if (!on) { put(2, p, false); it.remove(); }
        }
    }
    private static final String[] WHAT = { "moveForward", "moveStrafing", "isJumping" };
    private static final java.lang.invoke.MethodHandle[] SET = new java.lang.invoke.MethodHandle[3];
    private static void put(int n, Player p, Object v) {
        try {
            if (SET[n] == null) SET[n] = Priv.field(net.minecraft.core.entity.Mob.class, WHAT[n], true);
            SET[n].invoke((net.minecraft.core.entity.Mob) p, v);
        } catch (Throwable t) { Beta.log_once(WHAT[n] + ": " + t); }
    }
    public static void set_jump(Player p, boolean b) { put(2, p, b); }
}
