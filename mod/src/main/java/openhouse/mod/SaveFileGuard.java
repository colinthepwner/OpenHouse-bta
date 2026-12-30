package openhouse.mod;

import com.mojang.nbt.NbtIo;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.function.Consumer;

public final class SaveFileGuard {
    private SaveFileGuard() { }

    private static volatile Thread peek;
    public static void peek(boolean on) { peek = on ? Thread.currentThread() : null; }
    public static boolean peeking() { return peek == Thread.currentThread(); }

    static final long MAX = 16L << 20;
    static long settle = 5000;
    static final String LATER = new String("later");

    static final java.util.Map<String, Long> fine = new java.util.concurrent.ConcurrentHashMap<>();
    static long stamp(File f) { return f.lastModified() * 1_000_003L + f.length(); }

    public static void warm(File savesDir, File backupsRoot, Consumer<String> log) {
        Thread t = new Thread(() -> {
            try { Thread.sleep(15_000); check(savesDir, backupsRoot, log); } catch (Throwable ignored) { }
        }, "OpenHouse save check");
        t.setDaemon(true);
        t.setPriority(Thread.MIN_PRIORITY);
        t.start();
    }

    public static synchronized List<String> check(File savesDir, File backupsRoot, Consumer<String> log) {
        List<String> out = new ArrayList<>();
        File[] worlds = savesDir.listFiles(File::isDirectory);
        if (worlds == null) return out;
        for (File w : worlds) {
            if (!new File(w, "level.dat").isFile() && !new File(w, "level.dat_old").isFile()) continue;
            Map<File, Long> seen = new LinkedHashMap<>();
            try { walk(w, seen); } catch (Throwable t) { for (File f : candidates(w)) seen.put(f, stamp(f)); }
            for (Map.Entry<File, Long> ce : seen.entrySet()) {
                File f = ce.getKey();
                try {
                    long st = ce.getValue();
                    Long was = fine.get(f.getPath());
                    if (was != null && was == st) continue;
                    String r = checkFile(w, f, backupsRoot == null ? null : new File(backupsRoot, w.getName()));
                    if (r == LATER) continue;
                    if (r == null) fine.put(f.getPath(), stamp(f));
                    if (r != null) { out.add(w.getName() + ": " + r); log.accept(w.getName() + ": " + r); }
                } catch (Throwable t) {

                    log.accept("couldn't check " + w.getName() + "/" + rel(w, f) + ": " + t);
                }
            }
        }
        return out;
    }

    static void walk(File world, Map<File, Long> out) throws IOException {
        Path root = world.toPath();
        Files.walkFileTree(root, EnumSet.noneOf(FileVisitOption.class), 11, new SimpleFileVisitor<Path>() {
            @Override public FileVisitResult preVisitDirectory(Path d, java.nio.file.attribute.BasicFileAttributes a) {
                Path r = root.relativize(d);
                int n = r.toString().isEmpty() ? 0 : r.getNameCount();
                if (n == 0) return FileVisitResult.CONTINUE;
                String top = r.getName(0).toString();
                if (top.equals("data")) return n <= 9 ? FileVisitResult.CONTINUE : FileVisitResult.SKIP_SUBTREE;
                if (top.equals("players")) return n == 1 ? FileVisitResult.CONTINUE : FileVisitResult.SKIP_SUBTREE;
                if (top.equals("dimensions")) return n <= 2 ? FileVisitResult.CONTINUE : FileVisitResult.SKIP_SUBTREE;
                return FileVisitResult.SKIP_SUBTREE;
            }
            @Override public FileVisitResult visitFile(Path f, java.nio.file.attribute.BasicFileAttributes a) {
                Path r = root.relativize(f);
                int n = r.getNameCount();

                boolean here = n == 1 || r.getName(0).toString().equals("data") || r.getName(0).toString().equals("players") || n == 3;
                if (here && a.isRegularFile() && f.getFileName().toString().endsWith(".dat") && a.size() <= MAX)
                    out.put(f.toFile(), a.lastModifiedTime().toMillis() * 1_000_003L + a.size());
                return FileVisitResult.CONTINUE;
            }
            @Override public FileVisitResult visitFileFailed(Path f, IOException e) { return FileVisitResult.CONTINUE; }
        });
    }

    static List<File> candidates(File world) {
        List<File> out = new ArrayList<>();
        addDats(out, world, 0);
        addDats(out, new File(world, "data"), 8);
        addDats(out, new File(world, "players"), 0);
        File[] dims = new File(world, "dimensions").listFiles(File::isDirectory);
        if (dims != null) for (File d : dims) addDats(out, d, 0);
        return out;
    }

    private static void addDats(List<File> out, File dir, int depth) {
        File[] fs = dir.listFiles();
        if (fs == null) return;
        for (File f : fs) {
            if (f.isDirectory()) { if (depth > 0) addDats(out, f, depth - 1); continue; }
            if (f.getName().endsWith(".dat") && f.length() <= MAX) out.add(f);
        }
    }

    static String checkFile(File world, File f, File backups) throws IOException {
        if (!gzip(f) || whole(f)) return null;

        if (System.currentTimeMillis() - f.lastModified() < settle) return LATER;
        String rel = rel(world, f);
        List<File> tries = new ArrayList<>();
        tries.add(new File(f.getParentFile(), f.getName() + "_new"));
        tries.add(new File(f.getParentFile(), f.getName() + "_old"));
        File[] bs = backups == null ? null : backups.listFiles(File::isDirectory);
        if (bs != null) {

            Arrays.sort(bs, Comparator.comparing(File::getName).reversed());
            for (File b : bs) if (new File(b, "complete").isFile()) tries.add(new File(b, rel));
        }
        File good = null;
        for (File t : tries) if (t.isFile() && whole(t)) { good = t; break; }
        File aside = new File(f.getParentFile(), f.getName() + ".broken");
        for (int i = 2; aside.exists(); i++) aside = new File(f.getParentFile(), f.getName() + ".broken-" + i);
        Files.move(f.toPath(), aside.toPath());
        if (good == null) {
            if (rel.equals("level.dat"))
                return "level.dat is damaged and there's no good copy to put back, so it was moved to " + aside.getName()
                        + " so the game can start; the world is hidden from the list until a good level.dat is put in its folder";
            return rel + " is damaged and there's no good copy to put back, so it was moved to " + aside.getName()
                    + " so the game can start (whatever keeps it starts that part fresh)";
        }

        Files.copy(good.toPath(), f.toPath(), StandardCopyOption.REPLACE_EXISTING);
        String from = good.getParentFile().equals(f.getParentFile()) ? good.getName() : "OpenHouse backup " + backupName(backups, good);
        return rel + " was damaged, so OpenHouse put back the one from " + from + " (the damaged one is kept as " + aside.getName() + ")";
    }

    private static String backupName(File backups, File good) {
        Path p = backups.toPath().relativize(good.toPath());
        return p.getNameCount() > 0 ? p.getName(0).toString() : good.getParent();
    }

    static String rel(File world, File f) {
        return world.toPath().relativize(f.toPath()).toString().replace('\\', '/');
    }

    static boolean gzip(File f) {
        try (InputStream in = Files.newInputStream(f.toPath())) {
            return in.read() == 0x1f && in.read() == 0x8b && in.read() == 8;
        } catch (IOException e) {
            return false;
        }
    }

    static boolean whole(File f) {
        byte[] b = new byte[8192];
        try (InputStream in = new java.util.zip.GZIPInputStream(Files.newInputStream(f.toPath()), 8192)) {
            while (in.read(b) >= 0) { }
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    static boolean readable(File f) {
        try (InputStream in = new BufferedInputStream(Files.newInputStream(f.toPath()))) {
            return NbtIo.readCompressed(in) != null;
        } catch (Throwable t) {
            return false;
        }
    }
}
