package openhouse.mod;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class HostRun {
    final File dir;
    private HostRun(File dir) { this.dir = dir; }

    public static void main(String[] a) {
        openhouse.vt.HostPrep.main(a, new openhouse.vt.HostPrep.Sealer() {
            public String ext() { return PackSeal.EXT; }
            public String install(File data) throws IOException { return PackSeal.install(data); }
            public void seal(File out, File plain, String name, File orig, File data) throws IOException { HostRun.seal(out, plain, name, orig, data); }
        });
    }

    public static void seal(File out, File plain, String name, File orig, File data) throws IOException {
        PackRun.seal_out(out, plain, name, orig, data);
    }

    static HostRun open(File data, List<File> sealed, Map<File, File> into) throws IOException {
        sweep(data);
        byte[] r = new byte[16];
        PackSeal.RNG.nextBytes(r);
        String tok = PackSeal.hex(r);
        PackSeal.RNG.nextBytes(r);
        File dir = new File(new File(data, PackRun.RUN), PackSeal.hex(r).substring(0, 16));
        if (!dir.mkdirs()) throw new IOException("can't create " + dir);
        try {
            Map<File, File> got = new LinkedHashMap<>();
            for (File s : sealed) {
                String n = s.getName();
                if (!n.endsWith(PackSeal.EXT)) throw new IOException(n + " isn't sealed");
                File to = new File(dir, n.substring(0, n.length() - PackSeal.EXT.length()));
                if (to.exists()) throw new IOException("two translated mods called " + to.getName());
                PackSeal.unseal(data, s, to);
                got.put(s, to);
            }
            Files.write(new File(dir, PackRun.PROOF).toPath(), (tok + "\n" + PackSeal.sign(data, "run", tok) + "\n").getBytes(StandardCharsets.UTF_8));
            Files.write(new File(dir, PackRun.PID).toPath(), Long.toString(ProcessHandle.current().pid()).getBytes(StandardCharsets.UTF_8));
            into.putAll(got);
            return new HostRun(dir);
        } catch (IOException | RuntimeException e) {
            rm(dir);
            throw e;
        }
    }

    void close() { rm(dir); }

    static void sweep(File data) {
        File[] ds = new File(data, PackRun.RUN).listFiles(File::isDirectory);
        if (ds == null) return;
        long now = System.currentTimeMillis();
        for (File d : ds) {

            long pid;
            try { pid = Long.parseLong(new String(Files.readAllBytes(new File(d, PackRun.PID).toPath()), StandardCharsets.UTF_8).trim()); }
            catch (IOException | NumberFormatException e) { pid = -1; }
            boolean live = pid < 0 ? now - d.lastModified() < 600_000L : ProcessHandle.of(pid).map(ProcessHandle::isAlive).orElse(false);
            if (!live) rm(d);
        }
    }

    static void rm(File f) {
        File[] kids = f.listFiles();
        if (kids != null) for (File k : kids) rm(k);
        f.delete();
    }
}
