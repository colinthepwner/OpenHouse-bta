package openhouse.mod;

import java.util.concurrent.ConcurrentLinkedQueue;
import net.minecraft.client.Minecraft;
import net.minecraft.core.world.World;

public final class PlantFix {
    private PlantFix() { }

    private static final ConcurrentLinkedQueue<Object[]> q = new ConcurrentLinkedQueue<>();

    public static void decorated(World w, int cx, int cz) {
        if (w != null && q.size() < 4096) q.add(new Object[] { w, cx, cz });
    }

    public static void tick(Minecraft mc) {
        Object[] e;
        int n = 0;
        while (n++ < 256 && (e = q.poll()) != null) {
            World w = (World) e[0];
            if (w != mc.currentWorld) continue;
            int x = (Integer) e[1] * 16, z = (Integer) e[2] * 16;
            try { w.markBlocksDirty(x - 4, 0, z - 4, x + 35, w.getHeightBlocks() - 1, z + 35); } catch (Throwable ignored) { }
        }
    }
}
