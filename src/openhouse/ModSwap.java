package openhouse;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public final class ModSwap {
    private ModSwap() { }

    static PrintStream log;
    static void log(String s) { log.printf("%tT %s%n", System.currentTimeMillis(), s); log.flush(); }

    public static void main(String[] args) throws Exception {
        int sep = Arrays.asList(args).indexOf("--");
        if (sep < 6 || (sep - 4) % 2 != 0) { System.err.println("usage: ModSwap <log> <command log> <dir> <backups> (<old> <new>)... -- [command...]"); System.exit(2); }
        log = new PrintStream(new FileOutputStream(args[0], true), true, "UTF-8");
        File cmd_log = new File(args[1]).getAbsoluteFile(), dir = new File(args[2]), backups = new File(args[3]);
        List<String> cmd = new ArrayList<>(Arrays.asList(args).subList(sep + 1, args.length));
        log("waiting for the game to quit, then updating " + (sep - 4) / 2 + " mod(s)");
        InputStream in = System.in;
        try { while (in.read() >= 0) { } } catch (Exception ignored) { }
        Thread.sleep(500);
        until = System.currentTimeMillis() + 60000;
        for (int i = 4; i < sep; i += 2) {
            if (args[i + 1].equals("-")) aside(new File(args[i]));
            else if (args[i + 1].equals("out")) out(new File(args[i]), backups);
            else swap(new File(args[i]), new File(args[i + 1]), backups);
        }
        if (!cmd.isEmpty()) {
            cmd_log.getParentFile().mkdirs();
            new ProcessBuilder(cmd).directory(dir).redirectErrorStream(true).redirectOutput(cmd_log).start();
            log("started the game again");
        }
    }

    static void swap(File old, File neu, File backups) throws InterruptedException {
        File folder = old.getAbsoluteFile().getParentFile();
        File dest = new File(folder, neu.getName()), part = new File(folder, neu.getName() + ".part");
        try { Files.copy(neu.toPath(), part.toPath(), StandardCopyOption.REPLACE_EXISTING); }
        catch (Exception e) { log("couldn't copy " + neu.getName() + " into " + folder + ": " + e + ", " + old.getName() + " stays"); return; }
        backups.mkdirs();
        File bak = new File(backups, old.getName());
        if (!moveSoon(old, bak)) { part.delete(); log("couldn't move " + old.getName() + " out, it stays"); return; }
        if (dest.exists() && !moveSoon(dest, new File(backups, dest.getName() + ".replaced"))) {
            part.delete();
            log("couldn't clear " + dest.getName() + ", putting " + old.getName() + " back");
            try { Files.move(bak.toPath(), old.toPath()); } catch (Exception e) { log("couldn't put it back either: " + e + ", it's in " + backups); }
            return;
        }
        if (!part.renameTo(dest)) {
            log("couldn't put " + dest.getName() + " in place, putting " + old.getName() + " back");
            part.delete();
            try { Files.move(bak.toPath(), old.toPath()); } catch (Exception e) { log("couldn't put it back either: " + e + ", it's in " + backups); }
            return;
        }
        log("updated " + old.getName() + " -> " + dest.getName() + " (old one in " + backups + ")");
    }

    static void aside(File old) throws InterruptedException {
        File off = new File(old.getPath() + ".disabled");
        if (moveSoon(old, off)) log("set " + old.getName() + " aside as " + off.getName());
        else log("couldn't set " + old.getName() + " aside, it stays");
    }

    static void out(File old, File backups) throws InterruptedException {
        backups.mkdirs();
        if (moveSoon(old, new File(backups, old.getName()))) log("took " + old.getName() + " out (it's in " + backups + ")");
        else log("couldn't take " + old.getName() + " out, it stays");
    }

    static long until;
    static boolean moveSoon(File f, File to) throws InterruptedException {
        while (true) {
            try { Files.move(f.toPath(), to.toPath(), StandardCopyOption.REPLACE_EXISTING); return true; } catch (Exception ignored) { }
            if (!f.exists()) return true;
            if (System.currentTimeMillis() > until) return false;
            Thread.sleep(500);
        }
    }
}
