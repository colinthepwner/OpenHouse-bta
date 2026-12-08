package openhouse.mod;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;

public final class BiomeLater {
    private BiomeLater() { }
    public static final boolean OFF = !openhouse.gate.Speed.on("biomelater");
    static final List<Future<?>> pending = new ArrayList<>();
    static volatile int cnt;

    public static synchronized void add(Future<?> f) {
        pending.add(f);
        cnt = pending.size();
    }

    public static void ready() {
        if (cnt == 0) return;
        synchronized (BiomeLater.class) {
            try {
                for (Future<?> f : pending) f.get();
            } catch (ExecutionException | InterruptedException e) {
                throw new RuntimeException(e);
            } finally {
                pending.clear();
                cnt = 0;
            }
        }
    }
}
