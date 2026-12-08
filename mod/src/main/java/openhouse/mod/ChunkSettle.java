package openhouse.mod;

import java.util.concurrent.ConcurrentLinkedQueue;

public final class ChunkSettle {
    private ChunkSettle() { }
    static final boolean OFF = !openhouse.gate.Speed.on("chunksettle");
    public static boolean was_bare;
    static final ConcurrentLinkedQueue<int[]> todo = new ConcurrentLinkedQueue<>();
    static volatile Object world;

    public static void added(Object w, int cx, int cz) {
        if (OFF) return;
        world = w;
        todo.add(new int[] { cx * 16 - 1, cz * 16 - 1, cx * 16 + 16, cz * 16 + 16 });
    }
    public static void decorated(Object w, int cx, int cz) {
        if (OFF) return;
        world = w;
        todo.add(new int[] { cx * 16 - 16, cz * 16 - 16, cx * 16 + 31, cz * 16 + 31 });
    }

    public static void apply(net.minecraft.core.world.World current) {
        if (todo.isEmpty()) return;
        if (current == null || current != world) { todo.clear(); return; }
        int h = current.getHeightBlocks();
        for (int[] a; (a = todo.poll()) != null; ) current.markBlocksDirty(a[0], 0, a[1], a[2], h - 1, a[3]);
    }
}
