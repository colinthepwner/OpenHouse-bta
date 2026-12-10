package openhouse.mod;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardOpenOption;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.concurrent.ConcurrentHashMap;

public final class BackupSpace {

    static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger("OpenHouse");
    private BackupSpace() { }

    public enum Kind { KEEPER, ACTIVE, FADED, FLING, BARELY }

    static final long GB = 1L << 30;

    public static volatile String notice;

    private static final Map<String, Long> open = new ConcurrentHashMap<>();
    public static void opened(String worldDir) { if (worldDir != null) open.put(worldDir, System.currentTimeMillis()); }
    public static void closed(String worldDir) {
        Long t = worldDir == null ? null : open.remove(worldDir);
        if (t == null) return;
        long min = Math.max(1, (System.currentTimeMillis() - t) / 60_000L);
        File log = new File(WorldGuard.backupsRoot(WorldGuard.saveDir(worldDir)), "play.txt");
        try {
            Files.createDirectories(log.getParentFile().toPath());
            Files.write(log.toPath(), (t + " " + min + "\n").getBytes(StandardCharsets.UTF_8), StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException ignored) { }
    }

    static List<long[]> sessions(File root) {
        List<long[]> out = new ArrayList<>();
        File log = new File(root, "play.txt");
        if (log.isFile()) try {
            for (String l : Files.readAllLines(log.toPath(), StandardCharsets.UTF_8)) {
                String[] p = l.trim().split(" ");
                if (p.length == 2) try { out.add(new long[] { Long.parseLong(p[0]), Long.parseLong(p[1]) }); } catch (NumberFormatException ignored) { }
            }
        } catch (IOException ignored) { }
        if (!out.isEmpty()) return out;
        File[] all = root.listFiles(File::isDirectory);
        if (all != null) for (File b : all) {
            String w = WorldGuard.why(b);
            if (new File(b, "complete").isFile() && (w.equals("played") || w.equals("daily") || w.equals("after-friends"))) out.add(new long[] { WorldGuard.made(b), 30 });
        }
        return out;
    }

    public static Kind kind(File root) { return kind(sessions(root), LocalDate.now()); }

    static Kind kind(List<long[]> s, LocalDate today) {
        if (s.isEmpty()) return Kind.ACTIVE;
        TreeSet<LocalDate> days = new TreeSet<>();
        long minutes = 0;
        for (long[] x : s) { days.add(Instant.ofEpochMilli(x[0]).atZone(ZoneId.systemDefault()).toLocalDate()); minutes += x[1]; }
        long span = ChronoUnit.DAYS.between(days.first(), days.last());
        long since = ChronoUnit.DAYS.between(days.last(), today);
        List<Long> gaps = new ArrayList<>();
        LocalDate prev = null;
        for (LocalDate d : days) { if (prev != null) gaps.add(ChronoUnit.DAYS.between(prev, d)); prev = d; }
        Collections.sort(gaps);
        long usual = gaps.isEmpty() ? 0 : gaps.get(gaps.size() / 2);

        boolean forever = days.size() >= 6 && span >= 21;
        if (forever) return since <= Math.max(3 * usual, 45) ? Kind.KEEPER : Kind.FADED;
        if (minutes < 45 && since >= 7) return Kind.BARELY;
        if ((span <= 14 || days.size() <= 5) && since >= 30) return Kind.FLING;
        return Kind.ACTIVE;
    }

    static long want(File dir) {

        Long t = Long.getLong("openhouse.lowSpaceTest");
        if (t != null) return t;
        long total = dir.getTotalSpace();
        return Math.max(2 * GB, total / 20);
    }
    public static boolean low(File dir) {
        long free = dir.getUsableSpace();
        return free > 0 && free < want(dir);
    }

    static boolean pause_routine(File world, String why) {
        if (!why.equals("played") && !why.equals("daily")) return false;
        File root = WorldGuard.backupsRoot(world);
        if (!low(root.getParentFile() != null ? root.getParentFile() : root)) return false;
        Kind k = kind(root);
        return k == Kind.FLING || k == Kind.BARELY || k == Kind.FADED;
    }

    public static long free_up(File top) { return free_up(top, WorldGuard.saveDir("x").getParentFile()); }

    static synchronized long free_up(File top, File saves) {
        if (top == null || !top.isDirectory() || !low(top)) return 0;
        File[] worlds = top.listFiles(File::isDirectory);
        if (worlds == null) return 0;
        long goal = want(top) + GB, before = top.getUsableSpace();

        List<Object[]> cands = new ArrayList<>();
        for (File w : worlds) {
            List<long[]> s = sessions(w);
            Kind k = kind(s, LocalDate.now());
            boolean gone = !new File(new File(saves, w.getName()), "level.dat").isFile();
            if (gone && k != Kind.KEEPER) k = Kind.FLING;
            if (k == Kind.KEEPER || k == Kind.ACTIVE) continue;
            long last = 0;
            for (long[] x : s) last = Math.max(last, x[0]);
            cands.add(new Object[] { w, k == Kind.FADED ? 1 : 0, last });
        }

        cands.sort((a, b) -> (Integer) a[1] != (Integer) b[1] ? Integer.compare((Integer) a[1], (Integer) b[1]) : Long.compare((Long) a[2], (Long) b[2]));
        List<String> names = new ArrayList<>();
        for (Object[] c : cands) {
            if (top.getUsableSpace() >= goal) break;
            File w = (File) c[0];
            boolean faded = (Integer) c[1] == 1;
            int n = faded ? thin_monthly(w) : keep_newest(w);
            if (n > 0) names.add(w.getName());
        }
        long freed = Math.max(0, top.getUsableSpace() - before);
        if (freed > 0) LOG.info("low on disk space: cleared {} MB of old backups ({})", freed >> 20, String.join(", ", names));

        if (!names.isEmpty() && freed >= 100L << 20)
            notice = freed >= GB ? String.format("Low on disk space: cleared %.1f GB of old backups", freed / (double) GB)
                    : "Low on disk space: cleared " + (freed >> 20) + " MB of old backups";
        return freed;
    }

    static int keep_newest(File root) {
        List<File> b = complete(root);
        int n = 0;
        for (int i = 1; i < b.size(); i++) { WorldGuard.deleteTree(b.get(i)); n++; }
        return n;
    }

    static int thin_monthly(File root) {
        List<File> b = complete(root);
        java.util.Set<Long> months = new java.util.HashSet<>();
        long now = System.currentTimeMillis();
        int n = 0;
        for (int i = 0; i < b.size(); i++) {
            long m = Math.max(0, now - WorldGuard.made(b.get(i))) / (30 * WorldGuard.DAY);
            if (!months.add(m) && i >= 2) { WorldGuard.deleteTree(b.get(i)); n++; }
        }
        return n;
    }

    static List<File> complete(File root) {
        List<File> out = new ArrayList<>();
        File[] all = root.listFiles(File::isDirectory);
        if (all == null) return out;
        java.util.Arrays.sort(all, java.util.Comparator.comparing(File::getName).reversed());
        for (File b : all) if (new File(b, "complete").isFile()) out.add(b);
        return out;
    }
}
