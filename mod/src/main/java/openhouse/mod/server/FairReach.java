package openhouse.mod.server;

import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.core.entity.Entity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.entity.player.PlayerServer;
import net.minecraft.server.world.WorldServer;

public final class FairReach {
    private FairReach() { }

    static final int KEEP = 24;
    static final double SLACK = 0.6;
    static final int UNKNOWN_MS = 300;

    static final class Trail { final double[] p = new double[KEEP * 3]; int head = -1, n; }
    static final Map<Entity, Trail> trails = new IdentityHashMap<>();
    static int ticks;

    public static void tick(MinecraftServer s) {
        for (WorldServer w : s.dimensionWorlds.values()) {
            if (w == null) continue;
            java.util.List<Entity> es = w.entities;
            for (int i = 0; i < es.size(); i++) {
                Entity e = es.get(i);
                if (e == null) continue;
                Trail t = trails.get(e);
                if (t == null) trails.put(e, t = new Trail());
                t.head = (t.head + 1) % KEEP;
                t.p[t.head * 3] = e.x; t.p[t.head * 3 + 1] = e.y; t.p[t.head * 3 + 2] = e.z;
                if (t.n < KEEP) t.n++;
            }
        }
        if (++ticks % 100 == 0) {
            trails.keySet().removeIf(e -> e.removed);
            if (trails.size() > 50_000) trails.clear();
        }
    }

    static int rtt(PlayerServer p) {
        int[] n = NetTags.of(p);
        return n == null ? -1 : n[0];
    }

    public static Boolean fair(PlayerServer p, Entity target) {
        Trail t = trails.get(target);
        if (t == null || t.n == 0 || target == p.vehicle) return null;
        int ms = rtt(p);
        ms = ms < 0 ? UNKNOWN_MS : ms + 150;
        int back = Math.max(2, Math.min(t.n - 1, (ms + 49) / 50));
        double reach = openhouse.mod.beta.ml.SAPI.reach(p, false, p.getGamemode().getEntityReachDistance()) + SLACK;
        try { reach += target.getPickRadius(); } catch (Throwable ignored) { }
        double ex = p.x, ey = p.y + p.getHeadHeight(), ez = p.z;
        double bx0 = target.bb.minX, by0 = target.bb.minY, bz0 = target.bb.minZ, bx1 = target.bb.maxX, by1 = target.bb.maxY, bz1 = target.bb.maxZ;
        for (int k = 0; k <= back; k++) {

            double ox = 0, oy = 0, oz = 0;
            if (k > 0) {
                int i = ((t.head - k) % KEEP + KEEP) % KEEP;
                ox = t.p[i * 3] - target.x; oy = t.p[i * 3 + 1] - target.y; oz = t.p[i * 3 + 2] - target.z;
            }
            double dx = Math.max(Math.max(bx0 + ox - ex, 0), ex - (bx1 + ox));
            double dy = Math.max(Math.max(by0 + oy - ey, 0), ey - (by1 + oy));
            double dz = Math.max(Math.max(bz0 + oz - ez, 0), ez - (bz1 + oz));
            if (dx * dx + dy * dy + dz * dz <= reach * reach) return true;
        }
        return false;
    }

    public static boolean dodged(PlayerServer p, Entity mob, double reach) {
        int ms = rtt(p);
        if (ms < 0) return false;
        Trail t = trails.get(p);
        if (t == null || t.n < 5) return false;
        int i = ((t.head - 4) % KEEP + KEEP) % KEEP;

        double vx = (p.x - t.p[i * 3]) / 4, vz = (p.z - t.p[i * 3 + 2]) / 4;
        double lead = Math.min(ms / 2 + 50, 300) / 50.0;
        double fx = p.x + vx * lead, fz = p.z + vz * lead;
        double now = Math.hypot(p.x - mob.x, p.z - mob.z), then = Math.hypot(fx - mob.x, fz - mob.z);
        return then > now && then > Math.max(reach, now) + 0.5;
    }
}
