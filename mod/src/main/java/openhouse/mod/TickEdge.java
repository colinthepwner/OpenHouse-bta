package openhouse.mod;

import net.minecraft.client.world.chunk.provider.ChunkProviderThreadedClient;
import net.minecraft.core.world.World;
import net.minecraft.core.world.chunk.provider.ChunkProvider;
import net.minecraft.core.world.pos.ChunkPos;

public final class TickEdge {
    private TickEdge() { }
    public static long waited;
    static int asked;

    public interface Valid { boolean openhouse$valid(ChunkPos p); boolean openhouse$idle(); }

    public static void tick() { asked = 0; }

    public static boolean ok(World w, int x, int z) {
        if (w.isClientSide) return true;
        ChunkProvider cp = w.getChunkProvider();
        if (!(cp instanceof ChunkProviderThreadedClient) || !(cp instanceof Valid)) return true;
        boolean ok = true;
        for (int dz = -1; dz <= 1; dz++) for (int dx = -1; dx <= 1; dx++) {
            if ((dx | dz) == 0 || w.isChunkLoaded(x + dx, z + dz)) continue;
            ChunkPos p = new ChunkPos(x + dx, z + dz);
            if (!((Valid) cp).openhouse$valid(p)) continue;
            if (asked < 4 && ((Valid) cp).openhouse$idle()) { asked++; cp.provideChunk(p, false); }
            ok = false;
        }
        if (!ok) waited++;
        return ok;
    }
}
