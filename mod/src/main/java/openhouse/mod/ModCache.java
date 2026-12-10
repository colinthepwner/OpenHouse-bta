package openhouse.mod;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

public final class ModCache {
    private ModCache() { }

    static final long MODS_CAP = 3L << 30;
    static final int PACKS_CAP = 6;

    static File root() { return new File(OpenHouseMod.dataDir(), "cache"); }
    static File mods() { return new File(root(), "mods"); }
    static File packs() { return new File(root(), "packs"); }

    static boolean fill(File dest, String sha, long size) {
        if (sha == null || !sha.matches("[0-9a-f]{64}")) return false;
        File c = new File(mods(), sha + ".jar");
        if (!c.isFile() || c.length() != size) return false;
        try {
            if (!sha.equals(openhouse.Rtc.sha256(c))) { c.delete(); return false; }
            put(c, dest);
            c.setLastModified(System.currentTimeMillis());
            return true;
        } catch (Exception e) {
            OpenHouseMod.LOG.info("mod cache: couldn't use {} ({})", c.getName(), e.toString());
            return false;
        }
    }

    static void keep(File pack, List<openhouse.ModShare.Mod> host) {
        try {
            File d = mods();
            d.mkdirs();
            for (openhouse.ModShare.Mod m : host) {
                if (m.file == null || m.sha256 == null || !m.sha256.matches("[0-9a-f]{64}")) continue;
                File c = new File(d, m.sha256 + ".jar");
                if (c.isFile() && c.length() == m.size) { c.setLastModified(System.currentTimeMillis()); continue; }
                File f = new File(pack, m.file);
                if (!f.isFile() || f.length() != m.size || !m.sha256.equals(openhouse.Rtc.sha256(f))) {
                    File o = ModTranslate.orig(pack, m.file);
                    if (!o.isFile() || o.length() != m.size || !m.sha256.equals(openhouse.Rtc.sha256(o))) continue;
                    f = o;
                }
                File tmp = new File(d, m.sha256 + ".part");
                Files.copy(f.toPath(), tmp.toPath(), StandardCopyOption.REPLACE_EXISTING);
                Files.move(tmp.toPath(), c.toPath(), StandardCopyOption.REPLACE_EXISTING);
            }
            trim_mods();
        } catch (Exception e) {
            OpenHouseMod.LOG.info("mod cache: couldn't keep room mods ({})", e.toString());
        }
    }

    static void trim_mods() {
        File[] fs = mods().listFiles((x, n) -> n.endsWith(".jar"));
        if (fs == null) return;
        java.util.Arrays.sort(fs, (a, b) -> Long.compare(b.lastModified(), a.lastModified()));
        long total = 0;
        for (File f : fs) { total += f.length(); if (total > MODS_CAP) f.delete(); }
    }

    static String key(List<openhouse.ModShare.Mod> host, String stamp) {
        List<String> l = new ArrayList<>();
        for (openhouse.ModShare.Mod m : host) if (m.file != null && m.sha256 != null) l.add(m.sha256 + ":" + m.file);
        java.util.Collections.sort(l);
        String s = String.join("\n", l) + "\n" + stamp + "\n" + OpenHouseMod.protocol() + "\n" + openhouse.gate.Gate.copy();
        try {
            byte[] h = java.security.MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.UTF_8));
            StringBuilder b = new StringBuilder();
            for (int i = 0; i < 16; i++) b.append(String.format("%02x", h[i] & 0xff));
            return b.toString();
        } catch (Exception e) { return Integer.toHexString(s.hashCode()); }
    }

    static boolean fill_pack(File pack, String key, List<String> files) {
        File d = new File(packs(), key);
        if (!new File(d, "done").isFile()) return false;
        try {
            for (String f : files) {
                File c = new File(d, f);
                if (c.isFile()) put(c, new File(pack, f));
                else new File(pack, f).delete();
            }
            new File(d, "done").setLastModified(System.currentTimeMillis());
            return true;
        } catch (Exception e) {
            OpenHouseMod.LOG.info("mod cache: couldn't use translated pack {} ({})", key, e.toString());
            return false;
        }
    }

    static void keep_pack(File pack, String key, List<String> files) {
        File d = new File(packs(), key), tmp = new File(packs(), key + ".part");
        try {
            if (new File(d, "done").isFile()) return;
            OpenHousePreLaunch.deleteTree(tmp);
            tmp.mkdirs();
            for (String f : files) {
                File src = new File(pack, f);
                if (src.isFile()) Files.copy(src.toPath(), new File(tmp, f).toPath(), StandardCopyOption.REPLACE_EXISTING);
            }
            Files.write(new File(tmp, "done").toPath(), new byte[0]);
            OpenHousePreLaunch.deleteTree(d);
            if (!tmp.renameTo(d)) throw new java.io.IOException("can't move " + tmp + " into place");
            trim_packs();
        } catch (Exception e) {
            OpenHousePreLaunch.deleteTree(tmp);
            OpenHouseMod.LOG.info("mod cache: couldn't keep the translated pack ({})", e.toString());
        }
    }

    static void purge_plain() {
        File[] ds = packs().listFiles(File::isDirectory);
        if (ds != null) for (File d : ds) {
            File[] j = d.listFiles((x, n) -> n.toLowerCase().endsWith(".jar"));
            if (j != null && j.length > 0) OpenHousePreLaunch.deleteTree(d);
        }
    }

    static void trim_packs() {
        File[] ds = packs().listFiles(f -> f.isDirectory() && new File(f, "done").isFile());
        if (ds == null || ds.length <= PACKS_CAP) return;
        java.util.Arrays.sort(ds, (a, b) -> Long.compare(new File(b, "done").lastModified(), new File(a, "done").lastModified()));
        for (int i = PACKS_CAP; i < ds.length; i++) OpenHousePreLaunch.deleteTree(ds[i]);
    }

    static void put(File from, File to) throws java.io.IOException {
        Files.deleteIfExists(to.toPath());
        try { Files.createLink(to.toPath(), from.toPath()); }
        catch (Exception e) { Files.copy(from.toPath(), to.toPath(), StandardCopyOption.REPLACE_EXISTING); }
    }
}
