package openhouse.mod;

import openhouse.Joiner;
import openhouse.ModShare;
import openhouse.Rtc;
import openhouse.Version;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.fabricmc.loader.api.metadata.ModOrigin;
import net.minecraft.client.gui.ButtonElement;
import net.minecraft.client.gui.Screen;
import net.minecraft.client.gui.ScreenConnecting;
import net.minecraft.client.gui.server.ScreenSelectServer;
import net.minecraft.core.lang.I18n;
import org.jetbrains.annotations.NotNull;
import org.lwjgl.input.Keyboard;

public final class ScreenRoomJoin extends Screen {
    private enum Phase { LOOKUP, CHECK, OWN, PACKS, PACKS_GOT, VERSION, WARN, ASK, DOWNLOAD, TRANSLATE, RESTART, FAILED, CONNECT }
    private boolean translate;
    private volatile Throwable translate_err;
    private volatile boolean translate_done;

    private final String code;
    private final Joiner joiner;
    private Phase phase = Phase.LOOKUP;
    private List<ModShare.Mod> hostMods = new ArrayList<>(), missing = new ArrayList<>(), packsWanted = new ArrayList<>();
    private final List<String> packsGot = new ArrayList<>(), origGot = new ArrayList<>();
    private long packsGotAt;
    private String problem = "";
    private ButtonElement back, retry, download, anyway, update, see;
    private int dl_w = 98;
    private boolean hostOlder;
    private long checkStarted;
    private final long opened_at = System.currentTimeMillis();

    private volatile List<ModShare.Mod> ownMissing;

    private boolean ids_off;
    static volatile Map<String, File> own_sha = new HashMap<>();
    private final Set<String> rebuilt = java.util.Collections.synchronizedSet(new HashSet<>());
    private long ownStarted;
    private boolean keep_mine = OpenHouseMod.keepMyMods();

    private final boolean pub;

    public ScreenRoomJoin(Screen parent, String code) {
        super(parent);
        this.code = code;
        this.joiner = OpenHouseMod.joinerFor(code);
        this.pub = PublicRooms.listed(code);
    }

    @Override public void init() {
        I18n t = I18n.getInstance();
        buttons.clear();
        retry = add(new ButtonElement(1, width / 2 - 100, height / 4 + 108, t.translateKey("gui.openhouse.button.retry")));

        String dl = t.translateKey("gui.openhouse.mods.button.download"), any = t.translateKey("gui.openhouse.mods.button.anyway");
        dl_w = Math.max(98, Math.max(Txt.width(dl), Txt.width(any)) + 12);
        download = add(new ButtonElement(2, width / 2 - 2 - dl_w, height / 4 + 84, dl_w, 20, dl));
        anyway = add(new ButtonElement(3, width / 2 + 2, height / 4 + 84, dl_w, 20, any));
        back = add(new ButtonElement(0, width / 2 - 100, height / 4 + 132, t.translateKey("gui.openhouse.button.back")));
        update = add(new ButtonElement(4, width / 2 - 100, height / 4 + 84, t.translateKey("gui.openhouse.version.button.update")));
        see = add(new ButtonElement(5, width / 2 - 100, height / 4 + 84, t.translateKey("gui.openhouse.mods.button.see")));
        layout();
    }

    private void layout() {
        Joiner.State s = joiner.state;
        boolean ended = phase == Phase.LOOKUP && (s == Joiner.State.NOT_FOUND || s == Joiner.State.NO_ANSWER || s == Joiner.State.FAILED);
        retry.visible = retry.enabled = ended;
        download.visible = download.enabled = phase == Phase.ASK;

        boolean spare = !missing.isEmpty();
        for (ModShare.Mod m : missing) spare &= "client".equals(m.environment);
        anyway.visible = anyway.enabled = phase == Phase.ASK && spare;
        download.xPosition = spare ? width / 2 - 2 - dl_w : width / 2 - dl_w / 2;
        update.visible = update.enabled = phase == Phase.VERSION && !hostOlder;
        see.visible = see.enabled = phase == Phase.WARN;
        back.visible = back.enabled = phase != Phase.RESTART;
    }

    private boolean fw_done;

    @Override public void tick() {
        if (!fw_done) { fw_done = true; if (Firewall.cut_in(mc, this)) return; }
        Joiner.State s = joiner.state;
        switch (phase) {
            case LOOKUP:
                if (s == Joiner.State.READY && joiner.port > 0) {

                    if (code.equals(OpenHouseMod.PACK)) { connect(); break; }
                    phase = Phase.CHECK;
                    checkStarted = System.currentTimeMillis();
                    joiner.requestModList();
                }
                break;
            case CHECK:
                if (joiner.modState == Joiner.ModState.LISTED) {
                    if (!Version.compatible(joiner.hostVersion, joiner.hostProto)) {
                        hostOlder = Version.compare(joiner.hostVersion, Version.VERSION) < 0;
                        phase = Phase.VERSION;
                        break;
                    }

                    if (joiner.hostBta != 0 && joiner.hostBta != OpenHouseMod.protocol()) {
                        if (ModTranslate.wanted(joiner.hostBta)) {
                            translate = true;
                            OpenHouseMod.LOG.info("room {} runs BTA {}: its mods get {} for this game", code, openhouse.Bta.nameOf(joiner.hostBta),
                                    ModTranslate.relax_only(joiner.hostBta) ? "loosened" : "translated");
                        } else {
                            OpenHouseMod.LOG.info("room {} runs another BTA version (protocol {}): joining without its mods", code, joiner.hostBta);
                            connect();
                            break;
                        }
                    }
                    hostMods = joiner.modList;
                    missing = missingMods(hostMods);
                    startOwnCheck();
                } else if (joiner.modState == Joiner.ModState.FAILED || System.currentTimeMillis() - checkStarted > 30000) {

                    OpenHouseMod.LOG.warn("couldn't get room {}'s mod list ({}), joining without it", code, joiner.modError);
                    connect();
                }
                break;
            case OWN: {

                List<ModShare.Mod> own = ownMissing;
                boolean late = System.currentTimeMillis() - ownStarted > 20000;
                if (own != null || late) {
                    if (own != null) missing = own;
                    else OpenHouseMod.LOG.info("reading this game's own mod jars is taking too long - going by mod versions alone");
                    packsWanted = packsToFetch(hostMods);
                    packsWanted.addAll(originalsToFetch(hostMods));

                    if (missing.isEmpty() && !translate && OpenHouseMod.PACK.isEmpty()) for (ModShare.Mod m : hostMods) if (IDS.equals(m.id) && m.file != null) packsWanted.add(m);
                    if (!packsWanted.isEmpty()) startPacks();
                    else afterPacks();
                }
                break;
            }
            case PACKS:
                if (joiner.modState == Joiner.ModState.DONE) {
                    placePacks();
                    if (packsGot.isEmpty() && origGot.isEmpty()) afterPacks();
                    else { phase = Phase.PACKS_GOT; packsGotAt = System.currentTimeMillis(); }
                } else if (joiner.modState == Joiner.ModState.FAILED) {
                    OpenHouseMod.LOG.warn("couldn't get room {}'s texture packs ({}), joining without them", code, joiner.modError);
                    afterPacks();
                }
                break;
            case PACKS_GOT:
                if (System.currentTimeMillis() - packsGotAt > 3500) afterPacks();
                break;
            case DOWNLOAD:
                if (joiner.modState == Joiner.ModState.DONE && translate) {
                    joiner.downloadClose();
                    phase = Phase.TRANSLATE;
                    final File pk = packDir();
                    final List<ModShare.Mod> hm = new ArrayList<>(hostMods);
                    Thread th = new Thread(() -> {
                        final int hb = joiner.hostBta;
                        ModCache.keep(pk, hm);
                        try { ModTranslate.pack(pk, hm, hb); } catch (Throwable e) { translate_err = e; OpenHouseMod.LOG.warn("couldn't translate room {}'s mods", code, e); }
                        translate_done = true;
                    }, "OpenHouse mod translation");
                    th.setDaemon(true);
                    th.start();
                } else if (joiner.modState == Joiner.ModState.DONE) {
                    ModCache.keep(packDir(), hostMods);

                    joiner.downloadClose();
                    phase = Phase.TRANSLATE;
                    final File pk = packDir();
                    final List<ModShare.Mod> hm = new ArrayList<>(hostMods);
                    Thread th = new Thread(() -> {
                        try { DropIn.sort_pack(pk, hm); } catch (Throwable e) { translate_err = e; OpenHouseMod.LOG.warn("couldn't sort room {}'s mods", code, e); }
                        translate_done = true;
                    }, "OpenHouse mod translation");
                    th.setDaemon(true);
                    th.start();
                } else if (joiner.modState == Joiner.ModState.FAILED) {
                    fail(joiner.modError);
                }
                break;
            case TRANSLATE:
                if (!translate_done || (host_oh_t != null && host_oh_t.isAlive() && System.currentTimeMillis() - host_oh_at < 30000)) break;
                if (translate_err == null) restart_into_pack();
                else fail(I18n.getInstance().translateKeyAndFormat("gui.openhouse.mods.translatefailed", translate_err.getMessage() == null ? translate_err.toString() : translate_err.getMessage()));
                break;
            case RESTART:

                Process p = restarted;
                if (p != null && !p.isAlive()) {
                    Process again = Relaunch.plain_again(p, retry_pack, code, null);
                    if (again != null) { restarted = again; restartAt = System.currentTimeMillis() + 4000; log_len = -1; break; }
                    restartAt = Long.MAX_VALUE;
                    if (skip_retry()) break;
                    fail(I18n.getInstance().translateKeyAndFormat("gui.openhouse.mods.restartfailed", p.exitValue()));
                } else if (Relaunch.handoff != null && restartAt != Long.MAX_VALUE && p != null && Handoff.crashed(new File(OpenHouseMod.dataDir(), "restart.log"))) {

                    restartAt = Long.MAX_VALUE;
                    p.destroyForcibly();
                    try { p.waitFor(5, java.util.concurrent.TimeUnit.SECONDS); } catch (InterruptedException ignored) { }
                    if (skip_retry()) break;
                    fail(I18n.getInstance().translateKeyAndFormat("gui.openhouse.mods.restartfailed", -1));
                } else if (Relaunch.handoff != null && restartAt != Long.MAX_VALUE && p != null && hung(p)) {

                    p.destroyForcibly();
                    hang_report();
                    if (retries++ == 0) {
                        OpenHouseMod.LOG.warn("the restarted game hung starting, trying it once more");
                        try { restarted = Relaunch.start(retry_pack, code); restartAt = System.currentTimeMillis() + 4000; log_len = -1; }
                        catch (Exception e) { restartAt = Long.MAX_VALUE; fail(e.getMessage() == null ? e.toString() : e.getMessage()); }
                    } else {
                        restartAt = Long.MAX_VALUE;
                        fail(I18n.getInstance().translateKeyAndFormat("gui.openhouse.mods.restartfailed", -2));
                    }
                } else if (Relaunch.handoff != null && restartAt != Long.MAX_VALUE) {

                    if (Handoff.ready(Relaunch.handoff) || System.currentTimeMillis() > restartAt + 600_000L) { restartAt = Long.MAX_VALUE; mc.shutdown(); }
                } else if (System.currentTimeMillis() > restartAt) { restartAt = Long.MAX_VALUE; mc.shutdown(); }
                break;
            default:
        }
        layout();
    }

    private void restart_into_pack() {
        try {
            File pack = packDir();
            prune_packs(pack);

            for (openhouse.ModScan.Hit h : openhouse.ModScan.scan(pack)) {
                if (h.file.equals("this computer")) continue;
                CrashReports.problem("A room's mods look like malware (" + code + ")", h.toString(), null);
                throw new java.io.IOException("Not joining: the host's " + h.file + " looks like malware (" + h.why + "). Nothing was started.");
            }

            PackSkip.up_front(pack);

            File self = Rtc.self();
            if (!self.isFile()) throw new java.io.IOException("this game isn't running the mod from a jar (development run)");
            File newer = host_oh;
            if (newer != null && newer.isFile()) {
                OpenHouseMod.LOG.info("room {} runs a newer OpenHouse: the restart runs {} (the host's fixes), your own mods folder updates by itself later", code, newer.getName());
                Files.copy(newer.toPath(), new File(pack, newer.getName()).toPath(), StandardCopyOption.REPLACE_EXISTING);
            } else Files.copy(self.toPath(), new File(pack, "openhouse-" + FabricLoader.getInstance().getModContainer("openhouse")
                    .map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse("") + ".jar").toPath(), StandardCopyOption.REPLACE_EXISTING);
            joiner.downloadClose();
            OpenHouseMod.rememberCode(code);
            retry_pack = pack; retries = 0; skips = 0;
            restarted = Relaunch.start(pack, code);
            phase = Phase.RESTART;
            restartAt = System.currentTimeMillis() + 4000;
        } catch (Exception e) {
            fail(e.getMessage() == null ? e.toString() : e.getMessage());
        }
    }

    private volatile File host_oh;
    private Thread host_oh_t;
    private long host_oh_at;
    private void host_oh_fetch() {
        final String hv = joiner.hostVersion;
        if (hv == null || Version.compare(hv, Version.VERSION) <= 0 || host_oh_t != null) return;
        try { if (!openhouse.OhCrash.auto_update(OpenHouseMod.gameDir()) || !Rtc.self().isFile()) return; } catch (Throwable t) { return; }
        host_oh_at = System.currentTimeMillis();
        host_oh_t = new Thread(() -> {
            try {
                openhouse.Update.Release r = openhouse.Update.mod_upto(hv, Updater.gameVersion());
                if (r == null) return;
                File jar = Updater.download(r, null);
                String why = UpdateBeforeLoad.fits(jar);
                if (why != null) { OpenHouseMod.LOG.info("room {}'s OpenHouse {} won't run on this BTA ({}): restarting on this one", code, r.version, why); return; }
                host_oh = jar;
            } catch (Throwable t) { OpenHouseMod.LOG.info("couldn't fetch room {}'s newer OpenHouse ({}): restarting on this one", code, t.toString()); }
        }, "OpenHouse room version");
        host_oh_t.setDaemon(true);
        host_oh_t.start();
    }

    private long restartAt = Long.MAX_VALUE;
    private Process restarted;
    private File retry_pack;
    private int retries, skips;

    private boolean skip_retry() {
        if (retry_pack == null || skips >= 6) return false;
        List<String> gone = PackSkip.after_crash(retry_pack, new File(OpenHouseMod.dataDir(), "restart.log"));
        if (gone.isEmpty()) {

            if (!PackSkip.kept.isEmpty()) {
                Map.Entry<String, String> k = PackSkip.kept.entrySet().iterator().next();
                restartAt = Long.MAX_VALUE;
                fail(I18n.getInstance().translateKeyAndFormat("gui.openhouse.mods.crashneeded", k.getKey(), k.getValue()));
                return true;
            }
            return false;
        }
        skips++;
        CrashReports.problem("A room's mod stopped the restarted game (" + code + "), left it out", String.join("; ", gone), null);
        try {
            restarted = Relaunch.start(retry_pack, code);
            restartAt = System.currentTimeMillis() + 4000; log_len = -1;
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private long log_len = -1, log_moved;
    private boolean hung(Process p) {
        if (!p.isAlive() || Handoff.ready(Relaunch.handoff)) return false;
        if (Handoff.stuck(Relaunch.handoff)) return true;
        long n = new File(OpenHouseMod.dataDir(), "restart.log").length(), now = System.currentTimeMillis();
        if (n != log_len) { log_len = n; log_moved = now; return false; }
        return now - log_moved > 180_000L;
    }

    static void hang_report() {
        try {
            List<String> all = Files.readAllLines(new File(OpenHouseMod.dataDir(), "restart.log").toPath(), java.nio.charset.StandardCharsets.ISO_8859_1);
            int at = -1;
            for (int i = 0; i < all.size(); i++) if (all.get(i).contains(Handoff.STUCK_MARK)) at = i;
            List<String> lines = at >= 0 ? all.subList(at, Math.min(all.size(), at + 400)) : all.subList(Math.max(0, all.size() - 150), all.size());
            CrashReports.problem("The restarted game hung while starting", at >= 0 ? "stuck (watchdog)" : "no output for 3 minutes", new ArrayList<>(lines));
        } catch (Throwable ignored) { }
    }

    private void afterPacks() {
        save_packs_on();
        if (missing.isEmpty() && ids_off) {

            if (!packsWanted.isEmpty()) joiner.downloadClose();
            OpenHouseMod.LOG.info("room {}: same mods, different item / block numbers here - restarting into the room's mods with the host's", code);
            startDownload();
            return;
        }
        if (missing.isEmpty()) {
            if (!packsWanted.isEmpty()) joiner.downloadClose();

            if (!origGot.isEmpty()) {
                try {
                    OpenHouseMod.rememberCode(code);
                    retry_pack = null; retries = 0;
                    restarted = Relaunch.start(null, code);
                    phase = Phase.RESTART;
                    restartAt = System.currentTimeMillis() + 4000;
                    return;
                } catch (Exception e) {
                    OpenHouseMod.LOG.warn("couldn't restart to load the host's original mod files ({}), joining without them for now", e.toString());
                }
            }
            connect();
        } else if (pub) {
            OpenHouseMod.LOG.info("room {} is off the public rooms list and has {} mod(s) this game lacks: asking first", code, missing.size());
            phase = Phase.WARN;
        } else phase = Phase.ASK;
    }

    static File originalsDir() { return new File(OpenHouseMod.dataDir(), "originals"); }

    private static String originalName(ModShare.Mod m) {
        String n = m.name == null || m.name.isEmpty() ? m.file.replaceAll("\\.orig$", "") : m.name;
        return n.replaceAll("[\\\\/:*?\"<>|]", "_");
    }

    private static String originalBeside(ModShare.Mod m) {
        String n = originalName(m);
        int dot = n.lastIndexOf('.');
        String tag = " (" + m.sha256.substring(0, 8) + ")";
        return dot > 0 ? n.substring(0, dot) + tag + n.substring(dot) : n + tag;
    }

    private static List<ModShare.Mod> originalsToFetch(List<ModShare.Mod> host) {
        List<ModShare.Mod> out = new ArrayList<>();
        List<ModShare.Mod> mine = null;
        File dir = originalsDir();
        for (ModShare.Mod m : host) {
            if (!ModShare.ORIGINAL.equals(m.id)) continue;
            if (sameFile(new File(dir, originalName(m)), m) || sameFile(new File(dir, originalBeside(m)), m)) continue;
            if (mine == null) mine = ModShare.originals(FabricLoader.getInstance().getGameDir().toFile());
            boolean have = false;
            for (ModShare.Mod o : mine) if (o.sha256.equals(m.sha256)) have = true;
            if (!have) out.add(m);
        }
        return out;
    }

    private static File texturePacksDir() {
        return new File(FabricLoader.getInstance().getGameDir().toFile(), "texturepacks");
    }

    private static String packName(ModShare.Mod m) {
        String n = (m.name == null || m.name.isEmpty() ? m.file : m.name).replaceAll("[\\\\/:*?\"<>|]", "_");
        return n.toLowerCase(java.util.Locale.ROOT).endsWith(".zip") ? n : n + ".zip";
    }

    private String packNameBeside(ModShare.Mod m) {
        String n = packName(m);
        return n.substring(0, n.length() - 4) + " (" + code + ").zip";
    }

    private static boolean sameFile(File f, ModShare.Mod m) {
        try { return f.isFile() && f.length() == m.size && m.sha256.equals(Rtc.sha256(f)); } catch (java.io.IOException e) { return false; }
    }

    private List<ModShare.Mod> packsToFetch(List<ModShare.Mod> host) {
        List<ModShare.Mod> out = new ArrayList<>();
        File dir = texturePacksDir();
        for (ModShare.Mod m : host) {
            if (!ModShare.TEXTURE_PACK.equals(m.id)) continue;
            if (sameFile(new File(dir, packName(m)), m) || sameFile(new File(dir, packNameBeside(m)), m)) continue;
            out.add(m);
        }
        return out;
    }

    private File incomingPacks() {
        return new File(OpenHouseMod.dataDir(), "incoming-packs");
    }

    private void startPacks() {
        File in = incomingPacks();
        File[] old = in.listFiles();
        if (old != null) for (File f : old) f.delete();
        if (!in.isDirectory() && !in.mkdirs()) { afterPacks(); return; }
        phase = Phase.PACKS;
        joiner.downloadMods(in, packsWanted);
    }

    private void placePacks() {
        File dir = texturePacksDir();
        dir.mkdirs();
        for (ModShare.Mod m : packsWanted) {
            File got = new File(incomingPacks(), m.file);
            if (!got.isFile()) continue;
            if (IDS.equals(m.id)) { ids_off = ids_off(got); got.delete(); continue; }
            if (ModShare.ORIGINAL.equals(m.id)) {
                File od = originalsDir();
                od.mkdirs();
                File to = new File(od, originalName(m));
                if (to.exists()) to = new File(od, originalBeside(m));
                try {
                    Files.move(got.toPath(), to.toPath(), StandardCopyOption.REPLACE_EXISTING);
                    origGot.add(to.getName());
                    OpenHouseMod.LOG.info("got {} from room {} (openhouse/originals - a mod here reads its art from it)", to.getName(), code);
                } catch (java.io.IOException e) {
                    OpenHouseMod.LOG.warn("couldn't put {} in openhouse/originals: {}", to.getName(), e.toString());
                }
                continue;
            }
            File to = new File(dir, packName(m));
            if (to.exists()) to = new File(dir, packNameBeside(m));
            try {
                Files.move(got.toPath(), to.toPath(), StandardCopyOption.REPLACE_EXISTING);
                packsGot.add(to.getName().substring(0, to.getName().length() - 4));
                OpenHouseMod.LOG.info("got texture pack {} from room {} (in texturepacks, not turned on)", to.getName(), code);
            } catch (java.io.IOException e) {
                OpenHouseMod.LOG.warn("couldn't put texture pack {} in texturepacks: {}", to.getName(), e.toString());
            }
        }
        if (!origGot.isEmpty()) stale_stamps();
    }

    private void stale_stamps() {
        File[] packs = texturePacksDir().listFiles(File::isDirectory);
        if (packs == null) return;
        for (File p : packs) {
            File[] st = p.listFiles((d, n) -> n.endsWith("-source.txt"));
            if (st == null) continue;
            for (File s : st) {
                String txt;
                try { txt = new String(Files.readAllBytes(s.toPath()), java.nio.charset.StandardCharsets.UTF_8); } catch (java.io.IOException e) { continue; }
                boolean all = true;
                for (String g : origGot) if (!txt.contains(g)) all = false;
                if (all) continue;
                if (s.delete()) OpenHouseMod.LOG.info("{} gets built again (the room's originals are new to it)", p.getName());
            }
        }
    }

    private void fail(String why) {
        problem = why == null ? "" : why;
        OpenHouseMod.LOG.warn("couldn't join room {}: {}", code, problem);
        phase = Phase.FAILED;
    }

    private void connect() {
        phase = Phase.CONNECT;
        OpenHouseMod.rememberCode(code);

        if (getParentScreen() instanceof ScreenSelectServer) ((ScreenSelectServer) getParentScreen()).freeResources();
        OpenHouseMod.LOG.info("room {} found, connecting through 127.0.0.1:{}", code, joiner.port);
        turn_on_packs();
        offerOwnFolders();
        mc.displayScreen(new ScreenConnecting(mc, "127.0.0.1", joiner.port));
    }

    private File packsOnFile() { return new File(new File(OpenHouseMod.dataDir(), "packs-on"), code.replaceAll("[^A-Za-z0-9]", "_") + ".txt"); }

    private void save_packs_on() {
        try {
            List<String> names = new ArrayList<>();
            File dir = texturePacksDir();
            Map<String, String> local = new HashMap<>();
            for (ModShare.Mod m : hostMods) {
                if (!ModShare.TEXTURE_PACK.equals(m.id) || m.name == null) continue;
                String n = sameFile(new File(dir, packName(m)), m) ? packName(m) : sameFile(new File(dir, packNameBeside(m)), m) ? packNameBeside(m) : null;
                if (n == null) continue;
                local.put(m.name, n);
                if (m.name.toLowerCase(java.util.Locale.ROOT).endsWith(".zip")) local.putIfAbsent(m.name.substring(0, m.name.length() - 4), n);
            }
            for (ModShare.Mod m : hostMods)
                if (ModShare.PACKS_ON.equals(m.id) && m.name != null)
                    for (String n : m.name.split("\n")) { String l = local.getOrDefault(n, n); if (!n.isEmpty() && !names.contains(l)) names.add(l); }
            for (String n : local.values()) if (!names.contains(n)) names.add(n);
            File f = packsOnFile();
            if (names.isEmpty()) { f.delete(); return; }
            f.getParentFile().mkdirs();
            Files.write(f.toPath(), String.join("\n", names).getBytes(java.nio.charset.StandardCharsets.UTF_8));
        } catch (Exception e) {
            OpenHouseMod.LOG.info("couldn't note room {}'s texture packs: {}", code, e.toString());
        }
    }

    private void turn_on_packs() {
        try {
            File f = packsOnFile();
            if (!f.isFile() || mc.texturePackList == null) return;
            List<String> names = Files.readAllLines(f.toPath(), java.nio.charset.StandardCharsets.UTF_8);
            Set<String> ids = new HashSet<>();
            for (ModContainer c : FabricLoader.getInstance().getAllMods()) ids.add(c.getMetadata().getId().toLowerCase(java.util.Locale.ROOT));
            ids.removeAll(java.util.Arrays.asList("minecraft", "java", "fabricloader"));
            net.minecraft.client.render.texturepack.TexturePackList tl = mc.texturePackList;
            tl.updateAvailableTexturePacks();
            List<String> on = new ArrayList<>();
            for (String n : names) {
                for (net.minecraft.client.render.texturepack.TexturePack p : new ArrayList<>(tl.availableTexturePacks())) {
                    if (!(p instanceof net.minecraft.client.render.texturepack.TexturePackCustom)) continue;
                    File pf = ((net.minecraft.client.render.texturepack.TexturePackCustom) p).file;
                    if (pf == null || !pf.getName().equals(n) || tl.selectedTexturePacks().contains(p)) continue;
                    boolean art = pf.isDirectory() && ModShare.built_pack(pf);
                    if (!art) { Set<String> sp = ModShare.pack_spaces(pf); sp.retainAll(ids); art = !sp.isEmpty(); }
                    if (art) { tl.setTexturePack(p); on.add(n); }
                }
            }
            if (on.isEmpty()) return;
            OpenHouseMod.LOG.info("turned on {} for room {} (mods' art the host has)", String.join(", ", on), code);
            tl.refresh();
        } catch (Throwable t) {
            OpenHouseMod.LOG.info("couldn't turn on room {}'s mod texture packs: {}", code, t.toString());
        }
    }

    private void offerOwnFolders() {
        try {
            if (openhouse.ShareFolders.folders(OpenHouseMod.shareFoldersSetting()).isEmpty()) return;
            joiner.shareFolders(FabricLoader.getInstance().getGameDir().toFile(), OpenHouseMod.shareFoldersSetting());
        } catch (Throwable t) {
            OpenHouseMod.LOG.info("couldn't offer this game's shared folders to the room ({})", t.toString());
        }
    }

    static final String IDS = "openhouse:ids";

    static boolean ids_off(File host_list) {
        try {
            String mine = ShareIds.list();
            if (mine == null) return false;
            Map<String, Integer> here = new HashMap<>();
            for (String l : mine.split("\n")) { int sp = l.lastIndexOf(' '); if (sp > 0) here.put(l.substring(0, sp), Integer.parseInt(l.substring(sp + 1).trim())); }
            int off = 0; List<String> eg = new ArrayList<>();
            for (String l : Files.readAllLines(host_list.toPath(), java.nio.charset.StandardCharsets.UTF_8)) {
                int sp = l.lastIndexOf(' ');
                if (sp <= 0) continue;
                Integer h, m = here.get(l.substring(0, sp));
                try { h = Integer.parseInt(l.substring(sp + 1).trim()); } catch (NumberFormatException e) { continue; }
                if (m == null || m.equals(h)) continue;
                if (off++ < 5) eg.add(l.substring(0, sp) + " " + m + " here, " + h + " there");
            }
            if (off > 0) OpenHouseMod.LOG.info("{} item / block number{} differ from the host's: {}{}", off, off == 1 ? "" : "s", String.join(", ", eg), off > 5 ? ", ..." : "");
            return off > 0;
        } catch (Exception e) {
            OpenHouseMod.LOG.info("couldn't compare item numbers with the host's ({}), joining as is", e.toString());
            return false;
        }
    }

    private void startOwnCheck() {
        phase = Phase.OWN;
        ownStarted = System.currentTimeMillis();
        List<ModShare.Mod> host = hostMods;
        Thread t = new Thread(() -> {
            List<ModShare.Mod> out;
            try {
                out = reallyMissing(host, rebuilt);
            } catch (Throwable e) {
                OpenHouseMod.LOG.info("couldn't read this game's own mod jars ({}) - going by mod versions alone", e.toString());
                out = missingMods(host);
            }
            ownMissing = out;
        }, "openhouse own mods check");
        t.setDaemon(true);
        t.start();
    }

    static List<ModShare.Mod> reallyMissing(List<ModShare.Mod> host, Set<String> rebuilt) throws java.io.IOException {
        Map<String, String> have = new HashMap<>();
        Map<String, File> jarOf = new HashMap<>();
        File folder = LocalServer.modsFolder().getAbsoluteFile();
        for (ModContainer c : FabricLoader.getInstance().getAllMods()) {
            String id = c.getMetadata().getId();
            have.put(id, c.getMetadata().getVersion().getFriendlyString());
            ModOrigin o;
            try { o = c.getOrigin(); } catch (Throwable t) { continue; }
            if (o.getKind() != ModOrigin.Kind.PATH) continue;
            for (java.nio.file.Path p : o.getPaths()) {
                File f = p.toFile().getAbsoluteFile();

                if (f.isFile() && f.getName().toLowerCase().endsWith(".jar") && folder.equals(f.getParentFile())) jarOf.put(id, f);
            }
        }
        Map<File, String> sha = new HashMap<>();
        Map<String, File> by_sha = new HashMap<>();
        Set<String> mine = new HashSet<>();
        File[] files = folder.listFiles((d, n) -> n.toLowerCase().endsWith(".jar"));
        if (files != null) for (File f : files) {
            String s = Rtc.sha256(f);
            sha.put(f.getAbsoluteFile(), s);
            by_sha.put(s, f.getAbsoluteFile());
            mine.add(s);

            File note = new File(f.getPath() + ".oh7");
            if (note.isFile()) {
                try {
                    String t = new String(java.nio.file.Files.readAllBytes(note.toPath()), java.nio.charset.StandardCharsets.UTF_8).trim();
                    String from = t.split(" ")[0];
                    if (t.equals(ModTranslate.stamp(from))) mine.add(from);
                } catch (java.io.IOException ignored) { }
            }
        }
        own_sha = by_sha;
        List<ModShare.Mod> out = new ArrayList<>();
        for (ModShare.Mod m : host) {
            if (OpenHouseMod.MOD_ID.equals(m.id)) continue;
            if (m.id != null && m.id.startsWith("openhouse:")) continue;
            if (m.sha256 != null && mine.contains(m.sha256)) continue;
            if (m.version == null || !m.version.equals(have.get(m.id))) { out.add(m); continue; }
            File own = jarOf.get(m.id);
            String ours = own == null ? null : sha.get(own.getAbsoluteFile());
            if (ours == null || ours.equals(m.sha256)) continue;
            out.add(m);
            if (m.sha256 != null) rebuilt.add(m.sha256);
            OpenHouseMod.LOG.info("{} {} is here as {}, but the host's is a different build - getting theirs", m.id, m.version, own.getName());
        }
        return out;
    }

    static List<ModShare.Mod> missingMods(List<ModShare.Mod> host) {
        Map<String, String> have = new HashMap<>();
        for (ModContainer c : FabricLoader.getInstance().getAllMods())
            have.put(c.getMetadata().getId(), c.getMetadata().getVersion().getFriendlyString());
        List<ModShare.Mod> out = new ArrayList<>();
        for (ModShare.Mod m : host) {
            if (OpenHouseMod.MOD_ID.equals(m.id)) continue;
            if (m.id != null && m.id.startsWith("openhouse:")) continue;
            if (m.version == null || !m.version.equals(have.get(m.id))) out.add(m);
        }
        return out;
    }

    static final int KEEP_PACKS = 4;
    static void prune_packs(File keep) {
        try {
            File[] all = new File(OpenHouseMod.dataDir(), "packs").listFiles(File::isDirectory);
            if (all == null || all.length <= KEEP_PACKS + 1) return;
            java.util.Arrays.sort(all, (a, b) -> Long.compare(b.lastModified(), a.lastModified()));
            int kept = 0, gone = 0;
            for (File f : all) {
                if (f.equals(keep) || f.getName().equals(OpenHouseMod.PACK)) continue;
                if (kept++ < KEEP_PACKS) continue;
                WorldGuard.deleteTree(f);
                gone++;
            }
            if (gone > 0) OpenHouseMod.LOG.info("cleared {} old rooms' mod packs (kept the newest {})", gone, KEEP_PACKS);
        } catch (Throwable t) { OpenHouseMod.LOG.info("couldn't clear old mod packs: {}", t.toString()); }
    }

    private File packDir() {
        return new File(new File(OpenHouseMod.dataDir(), "packs"), code);
    }

    private static final String MINE = "mine-";

    static List<File> keptOwnMods(List<ModShare.Mod> host) {
        String home = System.getProperty("openhouse.home", "");
        File folder = !OpenHouseMod.PACK.isEmpty() && !home.isEmpty() ? new File(home) : LocalServer.modsFolder();
        Set<String> ids = new HashSet<>(), shas = new HashSet<>();
        for (ModShare.Mod m : host) { if (m.id != null) ids.add(m.id); if (m.sha256 != null) shas.add(m.sha256); }
        List<File> out = new ArrayList<>();
        for (ModShare.Mod m : ModShare.scan(folder.getAbsoluteFile())) {
            if (OpenHouseMod.MOD_ID.equals(m.id) || ids.contains(m.id) || shas.contains(m.sha256) || m.path == null) continue;
            out.add(m.path);
        }
        return out;
    }

    private void startDownload() {
        try {
            File pack = packDir();
            if (!pack.isDirectory() && !pack.mkdirs()) throw new java.io.IOException("can't create " + pack);
            Set<String> keep = new HashSet<>();
            List<File> mine = keep_mine ? keptOwnMods(hostMods) : new ArrayList<>();
            for (File f : mine) keep.add(MINE + f.getName());
            List<ModShare.Mod> fetch = new ArrayList<>();
            for (ModShare.Mod m : hostMods) {
                if (OpenHouseMod.MOD_ID.equals(m.id) || ModShare.TEXTURE_PACK.equals(m.id) || ModShare.ORIGINAL.equals(m.id)) continue;
                keep.add(m.file);
                keep.add(m.file + ".oh7");
                keep.add(ModTranslate.orig(pack, m.file).getName());
                keep.add(PackRun.sealed(pack, m.file).getName());
                File have = new File(pack, m.file);

                if (ModTranslate.done(pack, m)) continue;

                File o = ModTranslate.orig(pack, m.file);
                if (translate && o.isFile() && o.length() == m.size && m.sha256.equals(Rtc.sha256(o))) {
                    Files.copy(o.toPath(), have.toPath(), StandardCopyOption.REPLACE_EXISTING);
                    continue;
                }
                if (have.isFile() && have.length() == m.size && m.sha256.equals(Rtc.sha256(have))) continue;

                if (ModCache.fill(have, m.sha256, m.size)) continue;

                File own = m.sha256 == null ? null : own_sha.get(m.sha256);
                if (own != null && own.isFile() && own.length() == m.size) { Files.copy(own.toPath(), have.toPath(), StandardCopyOption.REPLACE_EXISTING); continue; }
                fetch.add(m);
            }
            if (translate) for (File l : new File[] { ModTranslate.stubs(pack), ModTranslate.libs(pack), ModTranslate.libs_bta(pack) }) {
                keep.add(l.getName()); keep.add(PackRun.sealed(pack, l.getName()).getName());
            }
            File[] old = pack.listFiles();
            if (old != null) for (File f : old) if (f.isFile() && !keep.contains(f.getName())) f.delete();
            for (File f : mine) {
                File to = new File(pack, MINE + f.getName());
                if (to.isFile() && to.length() == f.length() && to.lastModified() == f.lastModified()) continue;
                Files.copy(f.toPath(), to.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.COPY_ATTRIBUTES);
            }
            if (!mine.isEmpty()) OpenHouseMod.LOG.info("keeping {} of your own mods next to room {}'s", mine.size(), code);
            phase = Phase.DOWNLOAD;
            joiner.downloadMods(pack, fetch);
            host_oh_fetch();
        } catch (Exception e) {
            fail(e.getMessage() == null ? e.toString() : e.getMessage());
        }
    }

    @Override protected void buttonClicked(@NotNull ButtonElement button) {
        if (button == back) {
            if (phase == Phase.DOWNLOAD) joiner.downloadClose();
            mc.displayScreen(getParentScreen());
        } else if (button == retry) {
            if (joiner.alive()) joiner.probe();
            else mc.displayScreen(new ScreenRoomJoin(getParentScreen(), code));
        } else if (button == download) {
            startDownload();
        } else if (button == anyway) {
            connect();
        } else if (button == see) {
            phase = Phase.ASK;
            layout();
        } else if (button == update) {
            mc.displayScreen(new ScreenUpdate(getParentScreen(), null, code));
        }
    }

    private static final int LIST_ROWS = 4;
    private int list_scroll;
    private boolean list_drag;

    private int LIST_TOP() { return height / 4 + 24; }
    private int listL() { return width / 2 - 130; }
    private int listR() { return width / 2 + 130; }
    private int maxScroll() { return Math.max(0, missing.size() - LIST_ROWS); }

    private boolean overBar(int mx, int my) {
        return maxScroll() > 0 && mx >= listR() - 6 && mx < listR() && my >= LIST_TOP() && my < LIST_TOP() + LIST_ROWS * 11;
    }

    private void modList(int mx, int my) {
        I18n t = I18n.getInstance();
        int top = LIST_TOP(), h = LIST_ROWS * 11, n = missing.size(), max = maxScroll();
        int dw = org.lwjgl.input.Mouse.getDWheel();
        if (dw != 0 && max > 0) list_scroll -= Integer.signum(dw);
        if (list_drag) {
            if (!org.lwjgl.input.Mouse.isButtonDown(0)) list_drag = false;
            else list_scroll = Math.round((my - top) * (float) max / Math.max(1, h - 1));
        }
        list_scroll = Math.max(0, Math.min(max, list_scroll));
        drawRect(listL(), top - 2, listR(), top + h + 1, 0x60000000);
        int textW = listR() - listL() - (max > 0 ? 14 : 6);
        for (int i = 0; i < LIST_ROWS && list_scroll + i < n; i++) {
            ModShare.Mod m = missing.get(list_scroll + i);
            String row = m.name + " " + m.version;
            String tail = rebuilt.contains(m.sha256) ? " §8(" + t.translateKey("gui.openhouse.mods.differentbuild") + ")" : "";
            while (row.length() > 3 && openhouse.mod.Txt.width(row + tail) > textW) row = row.substring(0, row.length() - 1);
            if (!row.equals(m.name + " " + m.version)) row = row.trim() + "..";
            drawStringCenteredShadow(fontRenderer, "§7" + row + tail, (listL() + listR() - (max > 0 ? 8 : 0)) / 2, top + i * 11 + 1, 0xFFFFFF);
        }
        if (max > 0) {
            int bx = listR() - 6;
            int th = Math.max(8, h * LIST_ROWS / n);
            int ty = top + (h - th) * list_scroll / max;
            drawRect(bx, top, listR(), top + h, 0x80000000);
            drawRect(bx + 1, ty, listR() - 1, ty + th, list_drag || overBar(mx, my) ? 0xFFFFFFFF : 0xFFA0A0A0);
        }
    }

    private int boxX() { return width / 2 - (12 + openhouse.mod.Txt.width(I18n.getInstance().translateKey("gui.openhouse.mods.keepmine"))) / 2; }
    private int boxY() { return height / 4 + 110; }

    private boolean overBox(int mx, int my) {
        int w = 12 + openhouse.mod.Txt.width(I18n.getInstance().translateKey("gui.openhouse.mods.keepmine"));
        return phase == Phase.ASK && mx >= boxX() && mx < boxX() + w && my >= boxY() - 1 && my < boxY() + 11;
    }

    @Override public void mouseClicked(int mx, int my, int btn) {
        if (btn == 0 && phase == Phase.ASK && overBar(mx, my)) { list_drag = true; return; }
        if (btn == 0 && overBox(mx, my)) {
            keep_mine = !keep_mine;
            OpenHouseMod.set_keep_my_mods(keep_mine);
            mc.sndManager.playSound("random.click", net.minecraft.core.sound.SoundCategory.GUI_SOUNDS, 1.0F, 1.0F);
            return;
        }
        super.mouseClicked(mx, my, btn);
    }

    @Override public void keyPressed(char c, int key, int mx, int my) {
        if (key == Keyboard.KEY_ESCAPE && back.enabled) buttonClicked(back);
    }

    @Override public void render(int mx, int my, float partialTick) {
        renderBackground();
        I18n t = I18n.getInstance();
        int cx = width / 2, y = height / 4 - 10;
        String title = t.translateKeyAndFormat("gui.openhouse.join.title", code);

        String beta = joiner.hostBta == openhouse.bridge.BetaLayer.BETA && OpenHouseMod.protocol() != openhouse.bridge.BetaLayer.BETA ? t.translateKey("gui.openhouse.join.beta") : null;
        List<String> lines = new ArrayList<>();
        double bar = -1;
        int color = 0xA0A0A0;
        switch (phase) {
            case LOOKUP:
                switch (joiner.state) {
                    case STARTING: lines.add(joiner.detail.isEmpty() ? t.translateKey("gui.openhouse.join.starting") : joiner.detail); break;
                    case SEARCHING: lines.add(joiner.offline ? t.translateKey("gui.openhouse.join.offline") : t.translateKey("gui.openhouse.join.searching")); break;
                    case READY: lines.add(t.translateKey("gui.openhouse.join.connecting")); break;
                    case NOT_FOUND: lines.add(t.translateKey("gui.openhouse.join.notfound")); lines.add(t.translateKey("gui.openhouse.join.notfound2")); color = 0xFF6060; break;
                    case NO_ANSWER: lines.add(t.translateKey("gui.openhouse.join.noanswer")); color = 0xFF6060; break;
                    case FAILED: lines.add(t.translateKey("gui.openhouse.join.failed")); lines.add(joiner.detail); color = 0xFF6060; break;
                    default:
                }
                break;
            case CHECK:
                lines.add(t.translateKey("gui.openhouse.mods.checking"));
                break;
            case OWN:
                lines.add(t.translateKey("gui.openhouse.mods.checkingown"));
                break;
            case VERSION: {
                String hv = Version.base(joiner.hostVersion);
                lines.add(hv == null ? t.translateKeyAndFormat("gui.openhouse.version.older", Version.VERSION)
                        : t.translateKeyAndFormat("gui.openhouse.version.different", hv, Version.VERSION));
                lines.add(t.translateKey(hostOlder ? "gui.openhouse.version.hostupdate" : "gui.openhouse.version.youupdate"));
                color = 0xFFFFFF;
                break;
            }
            case WARN:
                lines.add("§c" + t.translateKey("gui.openhouse.mods.public.1"));
                lines.add(missing.size() == 1 ? t.translateKey("gui.openhouse.mods.public.2.one") : t.translateKeyAndFormat("gui.openhouse.mods.public.2", missing.size()));
                lines.add(t.translateKey("gui.openhouse.mods.public.3"));
                lines.add(t.translateKey("gui.openhouse.mods.public.4"));
                color = 0xFFFFFF;
                break;
            case ASK: {
                long bytes = 0;
                for (ModShare.Mod m : missing) bytes += Math.max(0, m.size);
                lines.add(missing.size() == 1 ? t.translateKeyAndFormat("gui.openhouse.mods.missing.one", mb(bytes)) : t.translateKeyAndFormat("gui.openhouse.mods.missing", missing.size(), mb(bytes)));
                color = 0xFFFFFF;
                break;
            }
            case PACKS: {
                long total = Math.max(1, joiner.modBytesTotal);
                bar = joiner.modBytesDone / (double) total;
                lines.add(t.translateKeyAndFormat("gui.openhouse.packs.downloading", (int) (joiner.modBytesDone * 100 / total), mb(joiner.modBytesTotal)));
                break;
            }
            case PACKS_GOT:
                if (!packsGot.isEmpty()) {
                    lines.add(t.translateKeyAndFormat("gui.openhouse.packs.got", String.join(", ", packsGot)));
                    lines.add(t.translateKey(packsGot.size() == 1 ? "gui.openhouse.packs.where" : "gui.openhouse.packs.where2"));
                }
                if (!origGot.isEmpty()) lines.add(t.translateKeyAndFormat("gui.openhouse.originals.got", String.join(", ", origGot)));
                color = 0xFFFFFF;
                break;
            case DOWNLOAD: {
                if (ids_off) lines.add(t.translateKey("gui.openhouse.ids.off"));
                long total = Math.max(1, joiner.modBytesTotal);
                bar = joiner.modBytesDone / (double) total;
                lines.add(t.translateKeyAndFormat("gui.openhouse.mods.downloading", (int) (joiner.modBytesDone * 100 / total), mb(joiner.modBytesTotal)));
                break;
            }
            case TRANSLATE:
                lines.add(t.translateKey("gui.openhouse.mods.translating"));
                if (!ModTranslate.now.isEmpty()) lines.add(ModTranslate.now);
                if (ModTranslate.steps > 0) bar = ModTranslate.step / (double) ModTranslate.steps;
                break;
            case RESTART:
                if (ids_off) lines.add(t.translateKey("gui.openhouse.ids.off"));
                lines.add(t.translateKey("gui.openhouse.mods.restarting"));
                if (Relaunch.handoff != null) {
                    String st = Handoff.stage(Relaunch.handoff);
                    lines.add("§7" + (st.isEmpty() ? t.translateKey("gui.openhouse.handoff.starting") : st.startsWith("gui.") ? t.translateKey(st) : st));
                    bar = -2;
                }
                break;
            case FAILED:
                lines.add(t.translateKey("gui.openhouse.mods.failed"));

                for (String l : ScreenRoomCode.wrap(problem, Math.min(width - 40, 380))) lines.add(l);
                if (CrashReports.caught_at >= opened_at) for (String l : ScreenRoomCode.wrap(t.translateKey("gui.openhouse.tryagain"), Math.min(width - 40, 380))) lines.add("\u00a77" + l);
                color = 0xFF6060;
                break;
            default:
        }

        if (phase != Phase.ASK) {

            int ph = 36 + lines.size() * 11 + (bar != -1 ? 12 : 0), floor = height;
            for (ButtonElement b : new ButtonElement[] { retry, update, see, back }) if (b.visible) floor = Math.min(floor, b.yPosition - 6);
            y = Math.max(height / 4 - 10, Math.min((height - ph) / 2, floor - ph) + 10);
            int pw = Txt.width(title) + 26;
            if (beta != null) pw = Math.max(pw, Txt.width(beta));
            for (String l : lines) pw = Math.max(pw, Txt.width(l));
            if (bar != -1) pw = Math.max(pw, 182);
            pw = Math.min(width - 16, pw + 24);
            drawRect(cx - pw / 2, y - 10, cx + pw / 2, y + 26 + lines.size() * 11 + (bar != -1 ? 12 : 0), 0xC0101010);
        }

        if (phase == Phase.TRANSLATE) { int lh = Math.max(24, Math.min(47, y - 30)); Rube.logo(cx, y - 22 - lh, lh); }
        int gx = cx - (20 + 6 + Txt.width(title)) / 2;
        ScreenRoomCode.house(gx, y + 4 - 10, 20);
        drawStringShadow(fontRenderer, title, gx + 26, y, 0xFFFFFF);
        if (beta != null) drawStringCenteredShadow(fontRenderer, beta, cx, y + 12, 0xC77DFF);
        int ly = y + 22;
        for (String l : lines) {
            if (l != null && l.contains(Rube.NAME)) Txt.draw(l, cx - Txt.width(l) / 2, ly, 0xFF000000 | color, true);
            else drawStringCenteredShadow(fontRenderer, l, cx, ly, color);
            ly += 11;
        }

        if (bar == -2) {

            int bw = 182, bx = cx - bw / 2, by = ly + 4, seg = 40;
            int off = (int) (System.currentTimeMillis() / 8 % (bw + seg)) - seg;
            drawRect(bx, by, bx + bw, by + 5, 0xFF404040);
            drawRect(bx + Math.max(0, off), by, bx + Math.min(bw, off + seg), by + 5, 0xFF60C040);
        }
        if (bar >= 0) {
            int bw = 182, bx = cx - bw / 2, by = ly + 4;
            drawRect(bx, by, bx + bw, by + 5, 0xFF404040);
            drawRect(bx, by, bx + (int) Math.round(bw * Math.min(1, bar)), by + 5, 0xFF60C040);
        }

        if (phase == Phase.TRANSLATE || phase == Phase.RESTART) {
            int fy = ly + (bar != -1 ? 22 : 12), fh = HookFeed.height(height - fy - 34 - HookFeed.tip_h(this));
            if (fh > 0) HookFeed.draw(this, cx, fy, fh);
            int low = fy + fh;
            for (ButtonElement b : new ButtonElement[] { retry, update, see, back, download, anyway }) if (b != null && b.visible) low = Math.max(low, b.yPosition + 20);
            HookFeed.tip(this, cx, low);
        }
        if (phase == Phase.ASK) {
            modList(mx, my);
            drawStringCenteredShadow(fontRenderer, pub ? "§c" + t.translateKey("gui.openhouse.mods.trust.public") : "§6" + t.translateKey("gui.openhouse.mods.trust"), cx, LIST_TOP() + LIST_ROWS * 11 + 4, 0xFFFFFF);
        }
        super.render(mx, my, partialTick);
        if (phase == Phase.ASK) {
            int bx = boxX(), by = boxY();
            boolean hot = overBox(mx, my);
            drawRect(bx, by, bx + 9, by + 9, hot ? 0xFFFFFFFF : 0xFFA0A0A0);
            drawRect(bx + 1, by + 1, bx + 8, by + 8, 0xFF000000);
            if (keep_mine) drawRect(bx + 2, by + 2, bx + 7, by + 7, 0xFFFFFFFF);
            drawStringShadow(fontRenderer, t.translateKey("gui.openhouse.mods.keepmine"), bx + 12, by + 1, hot ? 0xFFFFA0 : 0xE0E0E0);
        }
    }

    private static String mb(long bytes) {
        return String.format("%.1f MB", bytes / (1024.0 * 1024.0));
    }
}
