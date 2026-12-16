package openhouse.mod;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import openhouse.mod.beta.mp.Numbers;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

public final class BetaIds {
    private BetaIds() { }

    static final String DIR = System.getProperty("openhouse.numbers", "");
    static final int KEEP = 4;
    static Map<String, int[]> want;

    static File root() { return new File(OpenHouseMod.dataDir(), "numbers"); }

    public static boolean differ(Map<String, int[]> theirs) {
        want = null;
        Map<String, int[]> mine = Numbers.table();
        List<String> off = Numbers.off(theirs, mine);
        if (off.isEmpty()) return false;
        String some = off.size() + " beta block" + (off.size() == 1 ? "" : "s") + "/items have other numbers on the server: " + String.join(", ", off.subList(0, Math.min(5, off.size())));

        if (LocalServer.hostToken(OpenHouseMod.connectHost, OpenHouseMod.connectPort) != null) { OpenHouseMod.LOG.warn("{}. our own world, staying", some); return false; }
        String h = hash(theirs);
        File no = new File(root(), "useless.txt");
        try {

            root().mkdirs();
            if (!DIR.isEmpty() && (new File(DIR).getName().equals(h) || target().equals(System.getProperty("openhouse.autojoin")))) { Files.write(no.toPath(), (h + "\n").getBytes(StandardCharsets.UTF_8), java.nio.file.StandardOpenOption.CREATE, java.nio.file.StandardOpenOption.APPEND); }
            if (no.isFile() && Files.readAllLines(no.toPath()).contains(h)) {
                OpenHouseMod.LOG.warn("{}. starting on its numbers didn't help, leaving", some);
                out("Beta mods differ from the server's. Join by room code.");
                return false;
            }
        } catch (IOException e) { OpenHouseMod.LOG.warn("{}. {}", some, e.toString()); return false; }
        OpenHouseMod.LOG.info(some);
        want = theirs;
        return true;
    }

    static String target() { return OpenHouseMod.connectRoom != null ? OpenHouseMod.connectRoom : "server:" + OpenHouseMod.connectHost + ":" + OpenHouseMod.connectPort; }

    private static void out(String why) {
        net.minecraft.client.net.handler.PacketHandlerClient h = Minecraft.getMinecraft().getSendQueue();
        if (h != null) h.handleDisconnect(new net.minecraft.core.net.packet.PacketDisconnect(why));
    }

    public static void files(byte[] ids, byte[] zip) {
        if (want == null) return;
        Minecraft mc = Minecraft.getMinecraft();
        String h = hash(want), to = target();
        want = null;
        try {
            File d = new File(root(), h), cfg = new File(d, "config"), z = new File(d, "beta.zip");
            prune(d);
            OpenHousePreLaunch.deleteTree(d);
            copy(FabricLoader.getInstance().getConfigDir(), cfg.toPath());
            OpenHousePreLaunch.deleteTree(new File(cfg, "beta"));
            Files.write(new File(d, "share-ids.txt").toPath(), ids);
            Files.write(z.toPath(), only_beta(zip));
            OpenHousePreLaunch.unzip(z, cfg);
            z.delete();
            openhouse.OhCrash.note("the server numbers its beta mods differently: restarting on its numbers");
            mc.displayScreen(new ScreenIdRestart(to, d));
        } catch (Exception e) {
            OpenHouseMod.LOG.warn("couldn't take over the server's beta numbers, playing on with ours", e);
            mc.hudIngame.addChatMessage("\u00a7cThis server numbers its Beta mods differently and its list came broken: some blocks may look like others. Joining by room code gets you the right ones.");
        }
    }

    public static net.minecraft.client.gui.Screen screen(net.minecraft.client.gui.Screen s) {
        return s instanceof net.minecraft.client.gui.ScreenSelectWorld && theirs() ? new ScreenIdRestart("worlds", null) : s;
    }
    static boolean theirs() { return !DIR.isEmpty() || !OpenHouseMod.PACK.isEmpty() && !OpenHouseMod.PACK.equals(DropIn.NAME) && !Numbers.table().isEmpty(); }

    static byte[] only_beta(byte[] zip) throws IOException {
        ByteArrayOutputStream b = new ByteArrayOutputStream();
        int all = 0, files = 0;
        boolean ids = false;
        try (java.util.zip.ZipInputStream in = new java.util.zip.ZipInputStream(new ByteArrayInputStream(zip)); java.util.zip.ZipOutputStream out = new java.util.zip.ZipOutputStream(b)) {
            for (java.util.zip.ZipEntry e; (e = in.getNextEntry()) != null; ) {
                if (e.isDirectory() || !Numbers.part(e.getName()) || e.getName().contains("..")) continue;
                ids |= e.getName().equals(Numbers.IDS);
                out.putNextEntry(new java.util.zip.ZipEntry(e.getName()));
                byte[] buf = in.readNBytes((32 << 20) - all + 1);
                if ((all += buf.length) > 32 << 20 || ++files > 2000) throw new IOException("the server's beta settings unpack to too much");
                out.write(buf);
            }
        }
        if (!ids) throw new IOException("no numbers in what the server sent");
        return b.toByteArray();
    }

    static void copy(Path from, Path to) throws IOException {
        Files.createDirectories(to);
        if (!Files.isDirectory(from)) return;
        try (java.util.stream.Stream<Path> s = Files.walk(from)) {
            for (Path p : (Iterable<Path>) s::iterator) {
                Path t = to.resolve(from.relativize(p).toString());
                if (Files.isDirectory(p)) Files.createDirectories(t);
                else try { Files.copy(p, t, java.nio.file.StandardCopyOption.REPLACE_EXISTING); } catch (IOException e) { OpenHouseMod.LOG.info("config {} stays behind: {}", p.getFileName(), e.toString()); }
            }
        }
    }

    static void prune(File keep) {
        File[] all = root().listFiles(File::isDirectory);
        if (all == null) return;
        java.util.Arrays.sort(all, (a, b) -> Long.compare(b.lastModified(), a.lastModified()));
        int n = 0;
        for (File f : all) if (!f.equals(keep) && !f.getName().equals(new File(DIR).getName()) && ++n > KEEP) OpenHousePreLaunch.deleteTree(f);
    }

    static String hash(Map<String, int[]> t) {
        try {
            java.security.MessageDigest d = java.security.MessageDigest.getInstance("SHA-1");
            DataOutputStream o = new DataOutputStream(new java.security.DigestOutputStream(java.io.OutputStream.nullOutputStream(), d));
            for (Map.Entry<String, int[]> e : t.entrySet()) { o.writeUTF(e.getKey()); o.writeInt(e.getValue()[0]); o.writeInt(e.getValue()[1]); }
            return java.util.HexFormat.of().formatHex(d.digest()).substring(0, 12);
        } catch (Exception e) { throw new IllegalStateException(e); }
    }
}
