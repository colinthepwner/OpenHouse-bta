package openhouse.mod;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.entity.Entity;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.util.helper.MathHelper;
import net.minecraft.core.world.World;

public final class Held {
    private Held() { }

    static final long LOG_NS = 2_000_000_000L, TELL_NS = 5_000_000_000L;
    static Player who;
    static int tc = -1, frames, lines;
    static long at;
    static boolean said, sent;

    public static void frame(Minecraft mc) {
        try { look(mc); } catch (Throwable ignored) { }
    }

    static void look(Minecraft mc) {
        Player p = mc.thePlayer;
        World w = mc.currentWorld;
        long now = System.nanoTime();
        if (p == null || w == null || mc.isGamePaused || mc.currentScreen != null || p != who || p.tickCount != tc) {
            if (said && p != null && p == who && p.tickCount != tc) OpenHouseMod.LOG.info("the player's ticks are back after {} ms", (now - at) / 1_000_000L);
            who = p; tc = p == null ? -1 : p.tickCount; at = now; frames = 0; said = false;
            return;
        }
        frames++;
        if (frames < 60 || now - at < LOG_NS) return;
        if (!said && lines < 20) {
            said = true; lines++;
            OpenHouseMod.LOG.warn("the player hasn't had a tick in {} ms: {}", (now - at) / 1_000_000L, why(mc, w, p, null));
        }
        if (sent || now - at < TELL_NS) return;
        sent = true;
        List<String> st = new ArrayList<>();
        String y = why(mc, w, p, st);
        new Thread(() -> CrashReports.problem("The player stopped getting ticks", y, st), "openhouse held report").start();
    }

    static String why(Minecraft mc, World w, Player p, List<String> st) {
        Entity r = p;
        while (r.vehicle instanceof Entity v && v != r && v.passenger == r) r = v;
        int bx = MathHelper.floor(r.x), bz = MathHelper.floor(r.z);
        StringBuilder o = new StringBuilder(mc.isMultiplayerWorld() ? "in a room" : "single player");
        o.append(r == p ? ", on foot" : ", riding " + r.getClass().getSimpleName());
        o.append(w.areBlocksLoaded(bx - 32, 0, bz - 32, bx + 32, w.getHeightBlocks() - 1, bz + 32) ? ", chunks round them loaded" : ", chunks round them NOT loaded");
        if (!w.isChunkLoaded(bx >> 4, bz >> 4)) o.append(" (their own neither)");
        if (!w.entities.contains(p)) o.append(", the player is NOT in the world's list");
        if (r != p && !w.entities.contains(r)) o.append(", what they ride is NOT in the world's list");
        if (r.removed) o.append(", ").append(r == p ? "the player" : "what they ride").append(" is marked removed");
        if (!r.addedToChunk) o.append(", ").append(r == p ? "the player" : "what they ride").append(" is on no chunk's list");
        else if (r.chunkCoordX != bx >> 4 || r.chunkCoordZ != bz >> 4) o.append(", listed in chunk ").append(r.chunkCoordX).append(' ').append(r.chunkCoordZ).append(" but stands in ").append(bx >> 4).append(' ').append(bz >> 4);
        if (p.vehicle != null && !(p.vehicle instanceof Entity)) o.append(", sits on a ").append(p.vehicle.getClass().getSimpleName());
        o.append(", ").append(WorldThread.state(w, st));

        try {
            int n = 0;
            for (java.util.Map.Entry<Thread, StackTraceElement[]> e : Thread.getAllStackTraces().entrySet()) {
                Thread t = e.getKey();
                if (!"Chunk Gen Thread".equals(t.getName()) || n++ > 2) continue;
                o.append(", chunk thread ").append(t.getState());
                if (t instanceof openhouse.mod.mixin.WorldThreadGenAccess a) { java.util.ArrayList<?> q = a.openhouse$wt_queue(); int k; synchronized (q) { k = q.size(); } o.append(' ').append(k).append(" waiting"); }
                StackTraceElement[] f = e.getValue();
                if (f.length > 0 && t.getState() != Thread.State.TIMED_WAITING) o.append(" in ").append(f[0].getClassName().replaceAll(".*\\.", "")).append('.').append(f[0].getMethodName());
            }
            if (n == 0) o.append(", no chunk thread");
        } catch (Throwable ignored) { }
        return o.toString();
    }
}
