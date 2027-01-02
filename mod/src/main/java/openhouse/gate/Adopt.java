package openhouse.gate;

import net.fabricmc.loader.api.FabricLoader;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

public final class Adopt {
    private Adopt() { }
    static final String HIS = "ru" + "be", MINE = "openhouse";
    static boolean done, his_last;

    static final Set<String> SKIP = new HashSet<>(Arrays.asList("note", "hw", "trial-seen", "earned", "seal.key", "face.txt", "packs", "cache", "run", "relaunch", "handoff", "update", "backups"));

    public static synchronized void run() {
        if (done) return;
        done = true;
        if (Gate.rube()) return;
        try {
            File game = FabricLoader.getInstance().getGameDir().toFile(), cfg = FabricLoader.getInstance().getConfigDir().toFile();
            File from = new File(game, HIS), to = new File(game, MINE), mark = new File(to, "from-" + HIS + ".txt");
            if (!from.isDirectory() || mark.isFile()) return;
            his_last = last(from) > last(to);
            int n = copy(from, to, true);
            File[] fs = cfg.listFiles();
            if (fs != null) for (File f : fs) if (f.isFile() && !f.getName().equals(name(f.getName()))) n += one(f, new File(cfg, name(f.getName())));
            to.mkdirs();
            Files.write(mark.toPath(), (n + " files, " + new java.util.Date() + "\n").getBytes(java.nio.charset.StandardCharsets.UTF_8));
            System.out.println("[openhouse] took over " + n + " files a RUBE copy kept here");
        } catch (Throwable t) { System.out.println("[openhouse] a RUBE copy's files: " + t); }
    }

    static String name(String n) { return (n.startsWith(HIS + ".") || n.startsWith(HIS + "-")) && !n.contains(".jar") ? MINE + n.substring(HIS.length()) : n; }

    static long last(File dir) {
        long t = 0;
        File[] fs = dir.listFiles();
        if (fs != null) for (File f : fs) if (f.isFile()) t = Math.max(t, f.lastModified());
        return t;
    }

    static int copy(File from, File to, boolean top) {
        File[] fs = from.listFiles();
        if (fs == null) return 0;
        int n = 0;
        for (File f : fs) {
            String nm = f.getName();
            if (top && SKIP.contains(nm) || nm.endsWith(".lock") || nm.endsWith(".log")) continue;
            if (f.isDirectory()) n += copy(f, new File(to, nm), false);
            else n += one(f, new File(to, name(nm)));
        }
        return n;
    }

    static int one(File f, File t) {
        try {
            if (t.exists() && !(his_last && t.isFile())) return 0;
            t.getParentFile().mkdirs();
            if (t.isFile()) Files.copy(t.toPath(), new File(t.getPath() + ".own").toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.COPY_ATTRIBUTES);
            Files.copy(f.toPath(), t.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.COPY_ATTRIBUTES);

            if (f.getName().equals("mod-ids.txt")) {
                String s = new String(Files.readAllBytes(t.toPath()), java.nio.charset.StandardCharsets.UTF_8), u = s.replaceAll("(?m)^" + HIS + ":", MINE + ":");
                if (!u.equals(s)) Files.write(t.toPath(), u.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            }
            return 1;
        } catch (IOException | RuntimeException e) {
            System.out.println("[openhouse] couldn't take over " + f.getName() + ": " + e);
            return 0;
        }
    }
}
