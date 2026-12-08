package openhouse.mod;

import java.net.URI;
import java.nio.file.FileSystem;
import java.nio.file.FileSystems;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.Map;

public final class ZipShare {
    private ZipShare() { }

    static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger("OpenHouse");
    static final boolean OFF = !openhouse.gate.Speed.on("zipshare");
    static final long IDLE_MS = 2000, STALE_MS = 30000;

    static final class Held {
        final FileSystem fs; final String key; int users; long last;
        Held(FileSystem fs, String key) { this.fs = fs; this.key = key; }
    }
    static final Map<String, Held> by_jar = new HashMap<>();
    static final Map<FileSystem, Held> by_fs = new IdentityHashMap<>();
    static Thread sweeper;
    public static volatile int opens, lends;

    public static synchronized FileSystem lend(URI uri) {
        if (OFF || uri == null || !"jar".equals(uri.getScheme())) return null;
        String s = uri.getRawSchemeSpecificPart();
        int bang = s.indexOf("!/");
        if (bang < 0) return null;
        Path jar;
        try { jar = Paths.get(new URI(s.substring(0, bang))); } catch (Exception e) { return null; }
        String k = jar.toAbsolutePath().normalize().toString();
        Held h = by_jar.get(k);
        if (h != null && !h.fs.isOpen()) { drop(h); h = null; }
        if (h == null) {
            try { h = new Held(FileSystems.newFileSystem(jar, Collections.emptyMap()), k); } catch (Throwable e) { return null; }
            by_jar.put(k, h);
            by_fs.put(h.fs, h);
            opens++;
        }
        h.users++;
        h.last = System.currentTimeMillis();
        lends++;
        sweep_soon();
        return h.fs;
    }

    public static synchronized boolean give_back(FileSystem fs) {
        Held h = by_fs.get(fs);
        if (h == null) return false;
        if (h.users > 0) h.users--;
        h.last = System.currentTimeMillis();
        return true;
    }

    static void drop(Held h) {
        by_jar.remove(h.key);
        by_fs.remove(h.fs);
        try { h.fs.close(); } catch (Throwable ignored) { }
    }

    static void sweep_soon() {
        if (sweeper != null) return;
        sweeper = new Thread(() -> {
            while (true) {
                try { Thread.sleep(500); } catch (InterruptedException e) { return; }
                synchronized (ZipShare.class) {
                    long now = System.currentTimeMillis();
                    for (Iterator<Held> it = new java.util.ArrayList<>(by_jar.values()).iterator(); it.hasNext(); ) {
                        Held h = it.next();

                        if ((h.users == 0 && now - h.last > IDLE_MS) || now - h.last > STALE_MS) drop(h);
                    }
                    if (by_jar.isEmpty()) {
                        if (opens > 0) LOG.info("listed game folders with {} jar opens instead of {}", opens, lends);
                        opens = lends = 0;
                        sweeper = null;
                        return;
                    }
                }
            }
        }, "OpenHouse jar lister");
        sweeper.setDaemon(true);
        sweeper.start();
    }
}
