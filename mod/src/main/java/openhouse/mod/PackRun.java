package openhouse.mod;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Properties;

final class PackRun {
    private PackRun() { }

    static final String RUN = "run", PROOF = ".oh-run", PID = "pid";
    static final String[] LIBS = { openhouse.vt.Live.PACK_STUBS, openhouse.vt.Live.PACK_LIBS, openhouse.vt.Live.PACK_LIBS_BTA, openhouse.vt.Live.PACK_ART, openhouse.vt.Live.PACK_LIBS7, openhouse.vt.Live.PACK_DF7 };

    static File data() { return OpenHouseMod.dataDir(); }
    static File sealed(File pack, String jar) { return new File(pack, jar + PackSeal.EXT); }
    static boolean is_lib(String n) { for (String l : LIBS) if (l.equals(n)) return true; return false; }
    static boolean any_sealed(File pack) {
        String[] n = pack.list();
        if (n != null) for (String x : n) if (x.endsWith(PackSeal.EXT)) return true;
        return false;
    }

    static void stamp(File in, File out, File orig, String name, File data) throws IOException {
        byte[] src = Files.readAllBytes((orig != null && orig.isFile() ? orig : in).toPath());
        String sha1 = dig(src, "SHA-1"), sha256 = dig(src, "SHA-256"), sha512 = dig(src, "SHA-512");
        String inst = PackSeal.install(data), kind = orig != null ? "mod" : "lib";
        String boot = "rubeboot/h" + dig((sha1 + "|" + name + "|" + inst).getBytes(StandardCharsets.UTF_8), "SHA-1").substring(0, 16) + "/Boot";
        Properties p = new Properties();
        p.setProperty("v", "1");
        p.setProperty("install", inst);
        p.setProperty("file", name);
        p.setProperty("sha1", sha1);
        p.setProperty("sha256", sha256);
        p.setProperty("sha512", sha512);
        p.setProperty("kind", kind);
        p.setProperty("gate", PackGate.class.getName());
        p.setProperty("boot", boot.replace('/', '.'));
        p.setProperty("mac", PackSeal.stamp_mac(data, p));
        java.util.Set<String> seen = new java.util.HashSet<>();
        try (java.util.zip.ZipFile z = new java.util.zip.ZipFile(in);
             java.util.zip.ZipOutputStream o = new java.util.zip.ZipOutputStream(Files.newOutputStream(out.toPath()))) {
            for (java.util.Enumeration<? extends java.util.zip.ZipEntry> en = z.entries(); en.hasMoreElements(); ) {
                java.util.zip.ZipEntry e = en.nextElement();
                String n = e.getName();
                if (n.equals(openhouse.rubeboot.Boot.STAMP) || n.startsWith("rubeboot/") || !seen.add(n)) continue;
                byte[] b;
                try (InputStream s = z.getInputStream(e)) { b = s.readAllBytes(); }
                if (n.equals("fabric.mod.json")) b = boot_json(b, boot.replace('/', '.'), name);
                o.putNextEntry(new java.util.zip.ZipEntry(n));
                o.write(b);
                o.closeEntry();
            }
            o.putNextEntry(new java.util.zip.ZipEntry(openhouse.rubeboot.Boot.STAMP));
            p.store(o, null);
            o.closeEntry();
            o.putNextEntry(new java.util.zip.ZipEntry(boot + ".class"));
            o.write(boot_bytes(boot));
            o.closeEntry();
        }
    }

    @SuppressWarnings("unchecked")
    static byte[] boot_json(byte[] b, String boot, String name) {
        try {
            Map<String, Object> m = openhouse.Json.obj(openhouse.Json.parse(new String(b, StandardCharsets.UTF_8)));
            if (m == null) throw new IllegalArgumentException("not an object");
            Map<String, Object> ep = openhouse.Json.obj(m.get("entrypoints"));
            if (ep == null) { ep = new java.util.LinkedHashMap<>(); m.put("entrypoints", ep); }
            List<Object> pre = ep.get("preLaunch") instanceof List ? new ArrayList<>((List<Object>) ep.get("preLaunch")) : new ArrayList<>();

            pre.removeIf(x -> x instanceof String && ((String) x).startsWith("rubeboot."));
            pre.add(0, boot);
            ep.put("preLaunch", pre);
            Map<String, Object> dep = openhouse.Json.obj(m.get("depends"));
            if (dep != null && dep.containsKey(openhouse.vt.Live.CARRIER)) {
                Object v = dep.remove(openhouse.vt.Live.CARRIER);
                Map<String, Object> rec = openhouse.Json.obj(m.get("recommends"));
                if (rec == null) { rec = new java.util.LinkedHashMap<>(); m.put("recommends", rec); }
                rec.putIfAbsent(openhouse.vt.Live.CARRIER, v);
            }
            return openhouse.Json.write(m).getBytes(StandardCharsets.UTF_8);
        } catch (RuntimeException e) {

            warn("couldn't put the load gate into " + name + "'s fabric.mod.json (" + e + ")");
            return b;
        }
    }

    static void warn(String s) {
        try { org.slf4j.LoggerFactory.getLogger("OpenHouse").warn(s); }
        catch (LinkageError none) { System.out.println("[OpenHouse] " + s); }
    }

    static final String BOOT = "openhouse/rubeboot/Boot";
    static byte[] boot_bytes(String boot) throws IOException {
        byte[] b;
        try (InputStream in = PackRun.class.getClassLoader().getResourceAsStream(BOOT + ".class")) {
            if (in == null) throw new IOException("this OpenHouse has no boot class");
            b = in.readAllBytes();
        }
        org.objectweb.asm.ClassWriter w = new org.objectweb.asm.ClassWriter(0);
        new org.objectweb.asm.ClassReader(b).accept(new org.objectweb.asm.commons.ClassRemapper(w,
                new org.objectweb.asm.commons.SimpleRemapper(BOOT, boot)), 0);
        return w.toByteArray();
    }

    static String dig(byte[] b, String alg) throws IOException {
        try { return PackSeal.hex(java.security.MessageDigest.getInstance(alg).digest(b)); }
        catch (java.security.NoSuchAlgorithmException e) { throw new IOException(e); }
    }

    static void seal_out(File pack, File plain, String name, File orig) throws IOException { seal_out(pack, plain, name, orig, data()); }
    static void seal_out(File pack, File plain, String name, File orig, File data) throws IOException {
        File st = new File(pack, name + ".stamp.part");
        try {
            JavaFit.fit(plain);
            stamp(plain, st, orig, name, data);
            PackSeal.seal(data, st, sealed(pack, name));
        } finally {
            if (!del(st)) st.deleteOnExit();
        }
    }

    static boolean del(File f) {
        for (int i = 0; ; i++) {
            try { Files.deleteIfExists(f.toPath()); return true; }
            catch (IOException e) {
                if (i >= 20) return false;
                try { Thread.sleep(100); } catch (InterruptedException x) { Thread.currentThread().interrupt(); return false; }
            }
        }
    }

    static void tidy(File pack, boolean seal, File data) {
        File[] fs = pack.listFiles();
        if (fs == null) return;
        for (File f : fs) {
            String n = f.getName();
            if (!f.isFile()) continue;
            if (n.endsWith(".part")) { f.delete(); continue; }
            if (!n.endsWith(".jar")) continue;
            boolean lib = is_lib(n), mod = new File(pack, n + ".oh7").isFile();
            if (!lib && !mod) continue;
            try {
                File o = ModTranslate.orig(pack, n);

                if (mod && o.isFile() && same(f, o)) { if (sealed(pack, n).isFile()) f.delete(); continue; }
                if (seal && !sealed(pack, n).isFile()) seal_out(pack, f, n, mod && o.isFile() ? o : null, data);
                Files.delete(f.toPath());
            } catch (IOException e) {
                OpenHouseMod.LOG.warn("couldn't seal {} in {}: {}", n, pack.getName(), e.toString());
            }
        }
    }

    static void tidy_all(File keep) {
        File[] ps = new File(data(), "packs").listFiles(File::isDirectory);
        if (ps != null) for (File p : ps) if (keep == null || !p.getAbsoluteFile().equals(keep.getAbsoluteFile())) tidy(p, false, data());
        ModCache.purge_plain();
    }

    static boolean same(File a, File b) throws IOException {
        return a.length() == b.length() && openhouse.Rtc.sha256(a).equals(openhouse.Rtc.sha256(b));
    }

    static final class Run {
        final File dir;
        final String token;
        Run(File dir, String token) { this.dir = dir; this.token = token; }
        void started(long pid) throws IOException { Files.write(new File(dir, PID).toPath(), Long.toString(pid).getBytes(StandardCharsets.UTF_8)); }
    }

    static Run open(File pack) throws IOException { return open(pack, data()); }
    static Run open(File pack, File data) throws IOException {
        tidy(pack, true, data);
        if (!any_sealed(pack)) return null;
        sweep(data);
        byte[] r = new byte[16];
        PackSeal.RNG.nextBytes(r);
        String tok = PackSeal.hex(r);
        PackSeal.RNG.nextBytes(r);
        File dir = new File(new File(data, RUN), PackSeal.hex(r).substring(0, 16));
        if (!dir.mkdirs()) throw new IOException("can't create " + dir);
        try {
            fill(pack, dir, data);
            Files.write(new File(dir, PROOF).toPath(), (tok + "\n" + PackSeal.sign(data, "run", tok) + "\n").getBytes(StandardCharsets.UTF_8));
        } catch (IOException | RuntimeException e) {
            OpenHousePreLaunch.deleteTree(dir);
            throw e;
        }
        return new Run(dir, tok);
    }

    static void fill(File pack, File dir, File data) throws IOException {
        File[] fs = pack.listFiles();
        if (fs == null) throw new IOException("can't read " + pack);
        java.util.Arrays.sort(fs);
        for (File f : fs) {
            if (!f.isFile()) continue;
            String n = f.getName();
            if (n.endsWith(PackSeal.EXT)) {
                String base = n.substring(0, n.length() - PackSeal.EXT.length());

                if (!is_lib(base) && !ModTranslate.mark(pack, base).isFile()) { f.delete(); continue; }
                PackSeal.unseal(data, f, new File(dir, base));
            } else if (n.endsWith(".jar")) {
                if (sealed(pack, n).isFile()) continue;
                ModCache.put(f, new File(dir, n));
            } else if (n.endsWith(".oh7") || n.endsWith(".oh8")) {

                ModCache.put(f, new File(dir, n));
            } else if (n.startsWith("share-")) {

                java.nio.file.Files.copy(f.toPath(), new File(dir, n).toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            }
        }
    }

    static File this_run() {
        String mf = System.getProperty("fabric.modsFolder", "");
        if (mf.isEmpty() || System.getProperty("openhouse.run", "").isEmpty()) return null;
        try {
            File d = new File(mf).getCanonicalFile();
            return d.getParentFile() != null && d.getParentFile().equals(new File(data(), RUN).getCanonicalFile()) ? d : null;
        } catch (IOException e) { return null; }
    }

    static File look_dir(File data) throws IOException {
        byte[] r = new byte[8];
        PackSeal.RNG.nextBytes(r);
        File dir = new File(new File(data, RUN), "look-" + PackSeal.hex(r));
        if (!dir.mkdirs()) throw new IOException("can't create " + dir);
        return dir;
    }

    static File to_hand_on(File jar) {
        File o = new File(jar.getPath() + ".oh8");
        if (o.isFile()) return o;
        return openhouse.ModShare.translated(jar) ? null : jar;
    }

    static <T> T with_open(File pack, java.util.function.Function<File, T> look) throws IOException {
        if (!any_sealed(pack)) return look.apply(pack);
        byte[] r = new byte[8];
        PackSeal.RNG.nextBytes(r);
        File dir = new File(new File(data(), RUN), "look-" + PackSeal.hex(r));
        if (!dir.mkdirs()) throw new IOException("can't create " + dir);
        try {
            fill(pack, dir, data());
            return look.apply(dir);
        } finally {
            OpenHousePreLaunch.deleteTree(dir);
        }
    }

    static void sweep() { sweep(data()); }
    static void sweep(File data) {
        File[] ds = new File(data, RUN).listFiles(File::isDirectory);
        if (ds == null) return;
        String mine = System.getProperty("fabric.modsFolder", "");
        long now = System.currentTimeMillis();
        for (File d : ds) {
            if (!mine.isEmpty() && new File(mine).getAbsoluteFile().equals(d.getAbsoluteFile())) continue;
            long pid = pid_of(d);
            boolean live = pid < 0 ? now - d.lastModified() < 600_000L : ProcessHandle.of(pid).map(ProcessHandle::isAlive).orElse(false);
            if (!live) OpenHousePreLaunch.deleteTree(d);
        }
    }

    static void at_start() {
        Thread t = new Thread(() -> {
            try { sweep(); tidy_all(OpenHouseMod.PACK.isEmpty() ? null : new File(new File(data(), "packs"), OpenHouseMod.PACK)); }
            catch (Throwable e) { OpenHouseMod.LOG.info("couldn't tidy translated mod packs: {}", e.toString()); }
        }, "OpenHouse pack tidy");
        t.setDaemon(true);
        t.setPriority(Thread.MIN_PRIORITY);
        t.start();
    }

    static long pid_of(File d) {
        try { return Long.parseLong(new String(Files.readAllBytes(new File(d, PID).toPath()), StandardCharsets.UTF_8).trim()); }
        catch (IOException | NumberFormatException e) { return -1; }
    }
}
