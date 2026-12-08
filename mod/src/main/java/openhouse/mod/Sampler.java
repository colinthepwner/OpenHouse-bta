package openhouse.mod;

import java.util.HashMap;
import java.util.Map;

final class Sampler {
    private Sampler() { }

    static volatile int ticks;

    static void start() {
        String v = System.getenv("OPENHOUSE_SAMPLE");
        if (v == null || v.isEmpty()) return;
        long wait = Long.parseLong(v.trim()) * 1000L;
        Thread t = new Thread(() -> {
            try { Thread.sleep(wait); } catch (InterruptedException e) { return; }
            Thread game = null;
            for (Thread th : Thread.getAllStackTraces().keySet()) {
                String n = th.getName();
                if (n.equals("Client-Main") || n.equals("Render thread") || game == null && n.equals("main")) game = th;
            }
            if (game == null) return;
            Map<String, Integer> top = new HashMap<>(), ours = new HashMap<>();
            int n = 0, t0 = ticks;
            long end = System.currentTimeMillis() + 30_000L;
            while (System.currentTimeMillis() < end) {
                StackTraceElement[] st = game.getStackTrace();
                n++;

                String leaf = null, who = null;
                for (StackTraceElement e : st) {
                    String c = e.getClassName();
                    if (leaf == null && !c.startsWith("java.") && !c.startsWith("jdk.") && !c.startsWith("sun.")) leaf = c + "." + e.getMethodName();
                    if (who == null && !c.startsWith("java.") && !c.startsWith("jdk.") && !c.startsWith("sun.") && !c.startsWith("net.minecraft.") && !c.startsWith("org.lwjgl")) who = c + "." + e.getMethodName();
                }
                if (leaf != null) top.merge(leaf, 1, Integer::sum);
                if (who != null) ours.merge(who, 1, Integer::sum);
                try { Thread.sleep(20); } catch (InterruptedException e) { return; }
            }
            StringBuilder b = new StringBuilder("[openhouse] sampler: " + n + " samples of " + game.getName() + ", "
                    + String.format(java.util.Locale.ROOT, "%.1f", (ticks - t0) / 30.0) + " ticks/s\n  where:");
            top.entrySet().stream().sorted((a, c) -> c.getValue() - a.getValue()).limit(25).forEach(e -> b.append(String.format("\n    %4d %s", e.getValue(), e.getKey())));
            b.append("\n  whose code on the way:");
            ours.entrySet().stream().sorted((a, c) -> c.getValue() - a.getValue()).limit(15).forEach(e -> b.append(String.format("\n    %4d %s", e.getValue(), e.getKey())));
            System.out.println(b);
        }, "openhouse sampler");
        t.setDaemon(true);
        t.start();
    }
}
