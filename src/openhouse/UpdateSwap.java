package openhouse;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

public final class UpdateSwap {
    private UpdateSwap() { }

    static PrintStream log;

    static void log(String s) {
        log.printf("%tT %s%n", System.currentTimeMillis(), s);
        log.flush();
    }

    public static void main(String[] args) throws Exception {
        int sep = Arrays.asList(args).indexOf("--");
        if (args.length < 5 || sep < 5) { System.err.println("usage: UpdateSwap <new jar> <log> <command log> <dir> <target>... -- [command...]"); System.exit(2); }
        File newJar = new File(args[0]);
        log = new PrintStream(new FileOutputStream(args[1], true), true, "UTF-8");
        File gameLog = new File(args[2]);
        File dir = new File(args[3]);
        List<File> folders = new ArrayList<>();
        for (int i = 4; i < sep; i++) folders.add(new File(args[i]));
        List<String> cmd = new ArrayList<>(Arrays.asList(args).subList(sep + 1, args.length));

        String sp = System.getProperty("openhouse.swap.splash", "");
        Class<?> ui = null;
        if (!sp.isEmpty()) try {
            ui = Class.forName("openhouse.mod.UpdateSplash");
            java.lang.reflect.Method m = ui.getDeclaredMethod("swap_show", String.class);
            m.setAccessible(true);
            m.invoke(null, System.getProperty("openhouse.swap.ver", ""));
            new File(sp + ".up").createNewFile();
        } catch (Throwable t) { log("no loading window over the restart: " + t); ui = null; }

        log("waiting for OpenHouse's process to quit, then putting " + newJar.getName() + " in place");
        InputStream in = System.in;
        try { while (in.read() >= 0) { } } catch (Exception ignored) { }
        Thread.sleep(500);

        for (File target : folders) {
            if (target.getName().toLowerCase().endsWith(".jar") && !target.isDirectory()) { replaceFile(target, newJar); continue; }
            File[] jars = target.listFiles((d, n) -> n.toLowerCase().endsWith(".jar"));
            if (jars == null) continue;
            List<File> old = new ArrayList<>();
            for (File j : jars) if (isOpenHouseMod(j)) old.add(j);
            if (old.isEmpty()) continue;
            String as = keep_name(old, newJar.getName());
            File dest = new File(target, as), part = new File(target, as + ".part");
            try {
                Files.copy(newJar.toPath(), part.toPath(), StandardCopyOption.REPLACE_EXISTING);
            } catch (Exception e) {
                log("couldn't copy the new jar into " + target + ": " + e + ", leaving this folder as it is");
                continue;
            }
            boolean cleared = true;
            for (File j : old) {
                if (!deleteSoon(j)) { cleared = false; log("couldn't remove " + j + ", leaving this folder as it is"); }
            }
            if (!cleared || (dest.exists() && !deleteSoon(dest)) || !part.renameTo(dest)) {
                part.delete();
                if (cleared) log("couldn't put the new jar in place in " + target);
                continue;
            }
            log("updated " + target);
        }

        if (!cmd.isEmpty()) {
            gameLog.getParentFile().mkdirs();

            int at = cmd.indexOf("-cp");
            if (ui != null && at > 0) {
                String pid = java.lang.management.ManagementFactory.getRuntimeMXBean().getName().split("@")[0];
                Files.write(new File(sp).toPath(), (pid + " -1 -1 -1 -1 0 0").getBytes(StandardCharsets.UTF_8));
                cmd.add(at, "-Dopenhouse.handoff=" + sp);
            } else ui = null;
            Process p = new ProcessBuilder(cmd).directory(dir).redirectErrorStream(true).redirectOutput(gameLog).start();
            log("started the game again");
            if (ui != null) try {
                java.lang.reflect.Method m = ui.getDeclaredMethod("swap_follow", File.class, Process.class);
                m.setAccessible(true);
                log("handed over: " + m.invoke(null, new File(sp), p));
            } catch (Throwable t) { log("loading window: " + t); }
        } else if (ui != null) try {
            java.lang.reflect.Method m = ui.getDeclaredMethod("hide");
            m.setAccessible(true);
            m.invoke(null);
        } catch (Throwable ignored) { }
        System.exit(0);
    }

    static String keep_name(List<File> old, String fresh) {
        java.util.regex.Matcher nv = java.util.regex.Pattern.compile("openhouse-(\\d+(?:\\.\\d+)+)").matcher(fresh);
        for (File j : old) {
            String n = j.getName();
            if (!n.toLowerCase().contains("rube")) continue;
            java.util.regex.Matcher ov = java.util.regex.Pattern.compile("\\d+(?:\\.\\d+)+").matcher(n);
            return nv.find() && ov.find() ? n.substring(0, ov.start()) + nv.group(1) + n.substring(ov.end()) : n;
        }
        return fresh;
    }

    static void replaceFile(File target, File newJar) throws InterruptedException {
        File part = new File(target.getPath() + ".part");
        try {
            Files.copy(newJar.toPath(), part.toPath(), StandardCopyOption.REPLACE_EXISTING);
        } catch (Exception e) {
            log("couldn't copy the new jar next to " + target + ": " + e);
            return;
        }
        if (!deleteSoon(target) || !part.renameTo(target)) {
            part.delete();
            log("couldn't replace " + target);
            return;
        }
        log("updated " + target);
    }

    static boolean deleteSoon(File f) throws InterruptedException {
        long until = System.currentTimeMillis() + 60000;
        while (true) {
            if (!f.exists() || f.delete()) { log("removed " + f.getName()); return true; }
            if (System.currentTimeMillis() > until) return false;
            Thread.sleep(500);
        }
    }

    public static boolean isOpenHouseMod(File jar) {
        try (ZipFile z = new ZipFile(jar)) {
            ZipEntry e = z.getEntry("fabric.mod.json");
            if (e == null) return false;
            byte[] b;
            try (InputStream s = z.getInputStream(e)) {
                java.io.ByteArrayOutputStream o = new java.io.ByteArrayOutputStream();
                byte[] buf = new byte[8192];
                int n;
                while ((n = s.read(buf)) > 0) o.write(buf, 0, n);
                b = o.toByteArray();
            }
            Map<String, Object> root = Json.obj(Json.parse(new String(b, StandardCharsets.UTF_8)));
            return root != null && "openhouse".equals(Json.str(root.get("id")));
        } catch (Exception ex) {
            return false;
        }
    }
}
