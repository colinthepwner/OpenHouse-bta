package openhouse.mod;

import net.minecraft.core.entity.player.Player;
import net.minecraft.core.world.World;

public final class GroundHold {
    private GroundHold() { }

    static final long MAX_MS = 10000;

    public static volatile java.util.function.Consumer<Object> while_held;
    private static World seen;
    private static Player who;
    private static double lx, ly, lz;
    private static long since;
    private static boolean done;

    public static boolean hold(Player p) {
        World w = p.world;
        if (w == null) return false;
        long now = System.currentTimeMillis();
        if (w != seen) { seen = w; since = now; done = false; }

        else if (p != who || Math.abs(p.x - lx) > 8 || Math.abs(p.y - ly) > 8 || Math.abs(p.z - lz) > 8) { since = now; done = false; }
        who = p; lx = p.x; ly = p.y; lz = p.z;
        if (done) return false;
        if (now - since > MAX_MS) { done = true; OpenHouseMod.LOG.info("no ground under the player after {} s, letting go", MAX_MS / 1000); return false; }
        int x = (int) Math.floor(p.x), z = (int) Math.floor(p.z);
        for (int y = (int) Math.floor(p.y); y >= 0; y--)
            if (!w.isAirBlock(x, y, z)) {
                done = true;
                if (now - since > 200) OpenHouseMod.LOG.info("held the player {} ms till the ground under them came in", now - since);
                return false;
            }
        java.util.function.Consumer<Object> f = while_held;
        if (f != null) try { f.accept(p); } catch (Throwable ignored) { }
        return true;
    }
}
