package openhouse.mod;

import java.util.List;
import net.minecraft.client.render.particle.Particle;

public final class ParticleFast {
    public static final boolean OFF = !openhouse.gate.Speed.on("particlefast");

    static List<Particle> cur;
    static int w, r;
    static boolean slow;
    static Thread owner;

    public static void tick(List<Particle>[] lists) {
        owner = Thread.currentThread();
        for (List<Particle> l : lists) {
            cur = l; w = 0; r = 0; slow = false;
            try {
                while (r < l.size()) {
                    Particle p = l.get(r);
                    p.tick();
                    if (slow) {

                        int i = r;
                        if (p.removed) l.remove(i--);
                        cur = null;
                        for (i++; i < l.size(); i++) {
                            Particle q = l.get(i);
                            q.tick();
                            if (q.removed) l.remove(i--);
                        }
                        break;
                    }
                    if (!p.removed) { if (w != r) l.set(w, p); w++; }
                    r++;
                }
            } finally {
                if (cur == l) close();
                cur = null;
            }
        }
    }

    public static void adding() {
        if (cur == null || slow || Thread.currentThread() != owner) return;
        close();
        slow = true;
    }

    static void close() {
        List<Particle> l = cur;
        if (w == r) return;
        int n = l.size(), d = r - w;
        for (int i = r; i < n; i++) l.set(i - d, l.get(i));
        l.subList(n - d, n).clear();
        r = w;
    }
}
