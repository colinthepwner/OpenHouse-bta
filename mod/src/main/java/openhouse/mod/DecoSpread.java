package openhouse.mod;

import java.util.LinkedHashSet;
import java.util.Collection;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScreenDownloadTerrain;
import net.minecraft.core.world.chunk.Chunk;
import net.minecraft.core.world.pos.ChunkPos;

public final class DecoSpread {
    private DecoSpread() { }
    static final long BUDGET_NS = (long) (Double.parseDouble(System.getProperty("openhouse.decospread.ms", "5")) * 1_000_000L);
    static long spent, outer_t0;
    static int done, depth;
    public static int backlog;
    static Thread main;
    static final LinkedHashSet<Chunk> later = new LinkedHashSet<>();
    public static long held;

    public static void tick(int waiting) { spent = 0; done = 0; depth = 0; backlog = waiting; main = Thread.currentThread(); }

    public static boolean go(Chunk c) {
        if (Thread.currentThread() != main || done == 0) return true;

        long b = WorldThread.here() ? BUDGET_NS * 4 : BUDGET_NS;
        if (depth == 0 && spent < (backlog > 48 ? b * 2 : b)) return true;
        try {
            Minecraft mc = Minecraft.getMinecraft();
            if (mc.thePlayer == null || mc.currentScreen instanceof PreLoad.Hold || mc.currentScreen instanceof ScreenDownloadTerrain) return true;
        } catch (Throwable t) { return true; }
        if (later.add(c)) held++;
        return false;
    }

    public static void start() { if (Thread.currentThread() != main) return; done++; if (depth++ == 0) outer_t0 = System.nanoTime(); }
    public static void end() { if (Thread.currentThread() != main || depth == 0) return; if (--depth == 0) spent += System.nanoTime() - outer_t0; }

    public static void flush(Collection<Chunk> check, Map<ChunkPos, Chunk> loaded) {
        if (later.isEmpty()) return;
        synchronized (loaded) { later.removeIf(c -> loaded.get(c.pos) != c); }
        synchronized (check) { check.addAll(later); }
        later.clear();
    }
}
