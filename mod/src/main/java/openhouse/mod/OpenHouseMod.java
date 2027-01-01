package openhouse.mod;

import openhouse.Joiner;
import openhouse.Update;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.Properties;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Screen;
import net.minecraft.client.gui.ScreenMainMenu;
import net.minecraft.client.gui.server.ScreenSelectServer;
import net.minecraft.client.render.texture.stitcher.TextureRegistry;
import net.minecraft.core.lang.I18n;
import net.minecraft.core.data.registry.Registries;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class OpenHouseMod implements ClientModInitializer {
    public static final String MOD_ID = "openhouse";
    public static final Logger LOG = LoggerFactory.getLogger("OpenHouse");

    private static Joiner joiner;

    static String typed;

    public static volatile String singlePlayerWorld;

    private static volatile String autoJoin = System.getProperty("openhouse.autojoin");
    public static final String PACK = System.getProperty("openhouse.pack", "");
    private static boolean spaceChecked;
    private static volatile ScreenMainMenu titlePending;
    private static boolean netShown;
    private static boolean dropShown;
    private static ScreenDropIn drop_scr;

    public static void titleScreen(ScreenMainMenu menu) {
        titlePending = menu;
    }

    static boolean started;
    public static void start_mods() {
        if (started || openhouse.gate.Gate.client_started) return;

        String c = openhouse.gate.Gate.copy();
        if (!c.equals("72") && !c.equals("71")) return;
        started = true;
        System.out.println("[openhouse] the loader didn't start the mods on this BTA: starting them before the game");
        net.fabricmc.loader.api.FabricLoader fl = net.fabricmc.loader.api.FabricLoader.getInstance();
        for (net.fabricmc.loader.api.entrypoint.EntrypointContainer<net.fabricmc.api.ModInitializer> e : fl.getEntrypointContainers("main", net.fabricmc.api.ModInitializer.class)) {
            try { e.getEntrypoint().onInitialize(); }
            catch (Throwable t) { System.out.println("[openhouse] " + e.getProvider().getMetadata().getId() + " didn't start: " + t); }
        }
        for (net.fabricmc.loader.api.entrypoint.EntrypointContainer<net.fabricmc.api.ClientModInitializer> e : fl.getEntrypointContainers("client", net.fabricmc.api.ClientModInitializer.class)) {
            try { e.getEntrypoint().onInitializeClient(); }
            catch (Throwable t) { System.out.println("[openhouse] " + e.getProvider().getMetadata().getId() + " didn't start (client): " + t); }
        }
    }

    static boolean layer_inited;
    public static void layer_init() {
        String c = openhouse.gate.Gate.copy();
        if (layer_inited || PACK.isEmpty() || !c.equals("72") && !c.equals("71")) return;
        layer_inited = true;
        try { Class.forName("openhouse.v" + c + ".bta.net.minecraft.core.block.Blocks").getMethod("init").invoke(null); }
        catch (Throwable t) {
            Throwable why = t.getCause() != null ? t.getCause() : t;
            System.out.println("[openhouse] block layer: Blocks.init failed: " + why);

            StackTraceElement[] st = why.getStackTrace();
            for (int i = 0; i < st.length && i < 8; i++) System.out.println("[openhouse]     at " + st[i]);
        }
        layer_fill8(c);
        items_inited();
    }

    static void layer_fill8(String c) {
        try {

            Class.forName("openhouse.v" + c + ".Fill8").getMethod("blocks").invoke(null);
        } catch (Throwable t) { System.out.println("[openhouse] block layer 8.0 blocks: " + (t.getCause() != null ? t.getCause() : t)); }
    }

    static void items_inited() {
        try {
            for (Object e : net.fabricmc.loader.api.FabricLoader.getInstance().getEntrypoints("afterItemInit", Object.class)) {
                try { e.getClass().getMethod("afterItemInit").invoke(e); }
                catch (Throwable t) { System.out.println("[openhouse] afterItemInit of " + e.getClass().getName() + " failed: " + (t.getCause() != null ? t.getCause() : t)); }
            }
        } catch (Throwable ignored) { }
        try {
            Object ev = Class.forName("turniplabs.halplibe.event.defs.CommonEvents").getField("AFTER_ITEM_INIT").get(null);
            java.util.function.Consumer<Object> go = r -> { if (r instanceof Runnable) ((Runnable) r).run(); };
            ev.getClass().getMethod("emit", java.util.function.Consumer.class).invoke(ev, go);
        } catch (ClassNotFoundException ignored) {
        } catch (Throwable t) { System.out.println("[openhouse] after item init failed: " + (t.getCause() != null ? t.getCause() : t)); }
    }

    static boolean layer_done;
    static void layer_install() {
        String c = openhouse.gate.Gate.copy();
        if (!c.equals("72") && !c.equals("71")) return;

        if (PACK.isEmpty()) return;
        try {
            Class<?> blocks = Class.forName("openhouse.v" + c + ".bta.net.minecraft.core.block.Blocks");
            int n = (Integer) Class.forName("openhouse.layer.Adapter72").getMethod("install_all", Class.class).invoke(null, blocks);
            if (n > 0) LOG.info("block layer: {} mod block(s) on this BTA", n);
        } catch (Throwable t) { LOG.warn("block layer couldn't put the room's blocks in: {}", t.toString()); }
    }

    static java.lang.reflect.Method tex71;
    static boolean no_tex71;

    static void tex71_tick() {
        if (no_tex71) return;
        try {
            if (tex71 == null) {
                if (PACK.isEmpty() || !openhouse.gate.Gate.copy().equals("71")) { no_tex71 = true; return; }
                tex71 = Class.forName("openhouse.layer.Tex71").getMethod("refresh");
            }
            tex71.invoke(null);
        } catch (Throwable t) { no_tex71 = true; }
    }

    public static void clientTick(Minecraft mc) {
        tex71_tick();
        try { CrashReports.tick(mc); } catch (Throwable ignored) { }
        try { ScreenReconnect.watch(mc); } catch (Throwable ignored) { }
        try { SoloGame.tick(mc); } catch (Throwable ignored) { }
        try { Streamer.tick(); } catch (Throwable ignored) { }
        try { Handoff.tick(mc); } catch (Throwable ignored) { }
        if (!layer_done) { layer_done = true; layer_install(); }
        try { Dig.tick(mc); } catch (Throwable ignored) { }
        try { Fx.tick(mc); } catch (Throwable ignored) { }
        try { PlantFix.tick(mc); } catch (Throwable ignored) { }

        if (openhouse.mod.beta.ml.ModLoader.any() || openhouse.mod.beta.ml.Boot.waiting()) try { openhouse.mod.beta.ml.ModLoader.tick_game(mc, mc.currentWorld, mc.thePlayer, mc.currentScreen != null); } catch (Throwable ignored) { }

        String repaired = WorldGuard.pendingChat;
        if (repaired != null && mc.currentWorld != null && !mc.isMultiplayerWorld() && mc.hudIngame != null && mc.thePlayer != null) {
            WorldGuard.pendingChat = null;
            mc.hudIngame.addChatMessage(repaired);
        }

        String room = LocalServer.pendingChat;
        if (room != null && mc.currentWorld != null && mc.hudIngame != null && mc.thePlayer != null) {
            LocalServer.pendingChat = null;
            mc.hudIngame.addChatMessage(room);
        }

        if (!PackSkip.told && mc.currentWorld != null && mc.isMultiplayerWorld() && mc.hudIngame != null && mc.thePlayer != null) {
            try { String s = PackSkip.said(); if (s != null) { mc.hudIngame.addChatMessage(s); LOG.info("told the player: {}", s); } } catch (Throwable ignored) { }
        }
        relayNote(mc);
        ScreenMainMenu menu = titlePending;
        if (menu != null && mc.currentScreen == menu) {
            titlePending = null;
            LocalServer ls = LocalServer.current();
            if (ls != null && ls.state == LocalServer.State.READY && mc.currentWorld == null) {

                ls.stop();
                mc.displayScreen(new ScreenOpenToFriends(ls, true));
            } else if (autoJoin != null) {
                String code = autoJoin;
                autoJoin = null;
                int at = code.lastIndexOf(':');
                if (code.startsWith("server:")) mc.displayScreen(new net.minecraft.client.gui.ScreenConnecting(mc, code.substring(7, at), Integer.parseInt(code.substring(at + 1))));
                else if (code.equals("worlds")) mc.displayScreen(new net.minecraft.client.gui.ScreenSelectWorld(menu));
                else mc.displayScreen(new ScreenRoomJoin(new ScreenSelectServer(menu), code));
            }
        } else if (menu != null && !(mc.currentScreen instanceof ScreenMainMenu)) {
            titlePending = null;
        }

        String discordCode = OpenHouseDiscord.pendingJoin;
        if (discordCode != null && mc.currentWorld == null && (mc.currentScreen instanceof ScreenMainMenu || mc.currentScreen instanceof ScreenSelectServer)) {
            OpenHouseDiscord.pendingJoin = null;
            Object parent = mc.currentScreen instanceof ScreenSelectServer ? mc.currentScreen : new ScreenSelectServer(mc.currentScreen);
            mc.displayScreen(new ScreenRoomJoin((ScreenSelectServer) parent, discordCode));
        }

        if (!dropShown && mc.currentScreen instanceof ScreenMainMenu) {
            dropShown = true;

            try {
                java.util.Map<String, String> in = new java.util.HashMap<>();
                for (net.fabricmc.loader.api.ModContainer m : net.fabricmc.loader.api.FabricLoader.getInstance().getAllMods())
                    if (m.getOrigin().getKind() == net.fabricmc.loader.api.metadata.ModOrigin.Kind.PATH)
                        for (java.nio.file.Path p : m.getOrigin().getPaths()) if (p.getFileName() != null) in.put(p.getFileName().toString(), m.getMetadata().getId());
                OtherAsk.learn(dataDir(), net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().toFile(), new File(net.fabricmc.loader.api.FabricLoader.getInstance().getGameDir().toFile(), "logs/latest.log"), in);
            } catch (Throwable ignored) { }
            boolean go = false;
            try { go = DropIn.wanted(); } catch (Throwable ignored) { }
            if (go) { drop_scr = new ScreenDropIn(mc.currentScreen); mc.displayScreen(drop_scr); return; }

            DropIn.Lacking el = null;
            try { el = DropIn.early_lack(); } catch (Throwable ignored) { }
            if (el != null) { drop_scr = new ScreenDropIn(mc.currentScreen, el); mc.displayScreen(drop_scr); return; }
        }

        if (drop_scr != null && mc.currentScreen instanceof ScreenMainMenu) {
            if (drop_scr.left) drop_scr = null;
            else { LOG.info("the title screen came up over the mods/{} one: putting it back", DropIn.FOLDER); drop_scr.back = mc.currentScreen; mc.displayScreen(drop_scr); return; }
        }
        if (!netShown && mc.currentScreen instanceof ScreenMainMenu && openhouse.NetCheck.result != null) {
            netShown = true;
            openhouse.NetCheck.Result nr = openhouse.NetCheck.result;
            if (openhouse.NetCheck.shouldShow(gameDir(), nr)) { mc.displayScreen(new ScreenNetCheck(mc.currentScreen, nr)); return; }
        }
        UpdateBeforeLoad.made_it();

        boolean rube = openhouse.gate.Gate.rube();
        if (mc.currentScreen instanceof ScreenMainMenu && PACK.isEmpty() && !rube) Updater.checkInBackground();
        if (PACK.isEmpty() && !rube) Updater.watch();

        if (mc.currentScreen instanceof ScreenMainMenu && !spaceChecked) {
            spaceChecked = true;
            Thread t = new Thread(() -> { try { BackupSpace.free_up(new File(dataDir(), "backups")); } catch (Throwable e) { LOG.info("couldn't look at backup space: {}", e.toString()); } }, "openhouse backup space");
            t.setDaemon(true);
            t.start();
        }

        if (mc.currentWorld != null && !mc.isMultiplayerWorld() && !rube) LocalServer.prefetch();

        LocalServer ls = LocalServer.current();

        if (mc.currentScreen instanceof net.minecraft.client.gui.ScreenConnectFailed && mc.currentScreen != passwordHandled) {
            String[] why = disconnectReason(mc.currentScreen);
            String target = connectTarget;
            if (why != null && target != null && (openhouse.RoomPassword.NEEDED.equals(why[1]) || openhouse.RoomPassword.WRONG.equals(why[1]))) {
                passwordHandled = mc.currentScreen;
                boolean wrong = openhouse.RoomPassword.WRONG.equals(why[1]);
                if (wrong) PasswordStore.forget(target);
                LOG.info("{} wants a password{}", target, wrong ? " (the one sent was wrong)" : "");
                mc.displayScreen(new ScreenPassword(target, connectRoom, connectHost, connectPort, wrong));
            }
        }
        if (ls != null && ls.crash != null && !ls.crashShown && mc.currentScreen instanceof net.minecraft.client.gui.ScreenConnectFailed) {
            ls.crashShown = true;
            mc.displayScreen(new ScreenOpenToFriends(ls, false));
        }

        if (ls != null && ls.state == LocalServer.State.READY && ls.crash == null && connectingToOwnWorld()) {
            Screen s = mc.currentScreen;
            if (mc.currentWorld != null && mc.isMultiplayerWorld()) {
                ls.hostIn = true;
                ls.host_gone = 0;
            } else if (s instanceof net.minecraft.client.gui.ScreenConnecting) {

                ls.hostTried = true;
                ls.host_gone = 0;
            } else if (mc.currentWorld == null
                    && (ls.hostIn || s instanceof net.minecraft.client.gui.ScreenConnectFailed || ls.hostTried && ++ls.host_gone > 40)) {
                String[] why = disconnectReason(s);

                boolean popup = s != null && s.getClass().getName().contains("Popup");
                if (ls.hostDisconnected() && !popup)

                    mc.displayScreen(why != null ? new ScreenOpenToFriends(ls, why) : new ScreenOpenToFriends(ls, true));
            }
        }
        if (ls != null && ls.code != null && !ls.announced && LocalServer.hosting() && mc.thePlayer != null && mc.isMultiplayerWorld() && mc.hudIngame != null) {
            ls.announced = true;
            LOG.info("told the host the room is online");
            Chime.play("room_online");

            mc.hudIngame.addChatMessage(Streamer.on() ? I18n.getInstance().translateKey("gui.openhouse.lan.announce.streamer")
                    : I18n.getInstance().translateKeyAndFormat("gui.openhouse.lan.announce", ls.code));

            if (!ls.leftOut.isEmpty())
                mc.hudIngame.addChatMessage(I18n.getInstance().translateKeyAndFormat("gui.openhouse.lan.leftout", String.join(", ", ls.leftOut)));
        }
    }

    @Override
    public void onInitializeClient() {
        Handoff.say("gui.openhouse.handoff.game");
        if (openhouse.gate.Face.rube()) LOG.info("showing as {} (gate/Face)", openhouse.gate.Face.NAME);
        ModWrap.register();
        try { openhouse.mod.cmds.Sovryn.register(); } catch (Throwable e) { LOG.warn("commands: {}", e.toString()); }

        try { TextureRegistry.excludedNamespaces.add(MOD_ID); } catch (Throwable ignored) { }
        try { Registries.NAMESPACES.register(MOD_ID, MOD_ID); } catch (Throwable ignored) { }
        typed = settings().getProperty("lastCode", "");

        try { SaveFileGuard.warm(new File(FabricLoader.getInstance().getGameDir().toFile(), "saves"), new File(dataDir(), "backups"), s -> LOG.warn(s)); } catch (Throwable ignored) { }
        if (!openhouse.gate.Gate.rube()) { openhouse.mod.voice.Voice.init(); Firewall.check(); }

        String aj = autoJoin;
        if (aj != null && !aj.isEmpty() && !aj.startsWith("server:") && !aj.equals("worlds") && openhouse.gate.Speed.on("earlyjoin")) {
            try { joinerFor(aj); } catch (Throwable t) { LOG.warn("couldn't start the room connection early: {}", t.toString()); }
        }
    }

    private static int protocol;
    public static int protocol() {
        int p = protocol;
        if (p == 0) {
            try { p = net.minecraft.core.Global.class.getField("MP_PROTOCOL_VERSION").getInt(null); } catch (Throwable t) { p = -1; }
            protocol = p;
        }
        return p;
    }

    static String setting(String k, String dflt) { return settings().getProperty(k, dflt).trim(); }

    static void put_setting(String k, String v) {
        Properties p = settings();
        p.setProperty(k, v);
        File d = dataDir();
        d.mkdirs();
        try (FileOutputStream out = new FileOutputStream(new File(d, "openhouse.properties"))) {
            p.store(out, "OpenHouse");
        } catch (Exception e) {
            LOG.warn("can't save {}: {}", k, e.toString());
        }
    }

    public static String folder_of(net.minecraft.core.world.World w) {
        try {
            File world = w.getLevelStorage().getDataFile("openhouse").getParentFile().getParentFile();
            File saves = world.getParentFile();
            if (saves != null && saves.getName().equals("saves")) return world.getName();
        } catch (Throwable ignored) { }
        return null;
    }

    public static String worldFolder(Minecraft mc) {
        try {
            File data = mc.currentWorld.getLevelStorage().getDataFile("openhouse");
            File world = data.getParentFile().getParentFile();
            if (new File(world, "level.dat").isFile()) return world.getName();
        } catch (Throwable ignored) { }
        String last = singlePlayerWorld;
        if (last != null && new File(FabricLoader.getInstance().getGameDir().toFile(), "saves" + File.separator + last + File.separator + "level.dat").isFile()) return last;
        return null;
    }

    public static volatile java.util.function.Function<Minecraft, int[]> size_fn;
    public static int[] gui_size(Minecraft mc) {
        java.util.function.Function<Minecraft, int[]> f = size_fn;
        if (f != null) return f.apply(mc);
        if (!openhouse.gate.Gate.copy().isEmpty()) { int[] o = old_size(mc.resolution); if (o != null) return o; }
        return new int[] { mc.resolution.getScaledWidthScreenCoords(), mc.resolution.getScaledHeightScreenCoords() };
    }

    private static java.lang.reflect.Field[] old_wh;
    private static int[] old_size(Object res) {
        try {
            if (old_wh == null) {
                boolean getter = true;
                try { res.getClass().getMethod("getScaledWidthScreenCoords"); } catch (NoSuchMethodException e) { getter = false; }
                old_wh = getter ? new java.lang.reflect.Field[0]
                    : new java.lang.reflect.Field[] { res.getClass().getField("scaledWidth"), res.getClass().getField("scaledHeight") };
            }
            return old_wh.length < 2 ? null : new int[] { old_wh[0].getInt(res), old_wh[1].getInt(res) };
        } catch (Throwable t) {
            old_wh = new java.lang.reflect.Field[0];
            return null;
        }
    }

    public static File gameDir() { return FabricLoader.getInstance().getGameDir().toFile(); }

    public static File dataDir() {
        return new File(FabricLoader.getInstance().getGameDir().toFile(), MOD_ID);
    }

    public static Joiner joinerNow() { return joiner; }

    private static Joiner relay_told;
    static void relayNote(Minecraft mc) {
        Joiner j = joiner;
        if (j == null || j == relay_told || !mc.isMultiplayerWorld() || mc.hudIngame == null || mc.thePlayer == null) return;
        if (!j.path.startsWith("relayed")) return;
        relay_told = j;
        mc.hudIngame.addChatMessage(net.minecraft.core.net.command.TextFormatting.LIGHT_GRAY + I18n.getInstance().translateKey("gui.openhouse.join.relayed"));
    }

    public static synchronized Joiner joinerFor(String code) {
        if (joiner != null && joiner.code.equals(code) && joiner.alive()) {
            joiner.probe();
            return joiner;
        }
        if (joiner != null) joiner.stop();
        joiner = new Joiner(dataDir(), code, s -> { LOG.info("[room {}] {}", code, s); openhouse.OhCrash.note("[room " + code + "] " + s); });
        joiner.pack = PACK.equals(code);
        joiner.start();
        return joiner;
    }

    static volatile String connectHost;
    static volatile int connectPort;

    public static void on_server(net.minecraft.client.Minecraft mc, String host, int port) {
        try {
            if (mc == null) mc = net.minecraft.client.Minecraft.getMinecraft();
            if (mc == null) return;

            String t = host == null ? "" : targetFor(host, port);
            if (t.startsWith("room:")) mc.setServer("room-" + t.substring(5).replaceAll("[^A-Za-z0-9_-]", "_"), 0);
            else mc.setServer(host, port);
        } catch (Throwable t) { }
    }

    public static void connectingTo(String host, int port) {
        ModWrap.bridged_now = false;

        openhouse.OpenHostList.Server oh = OpenHostWorlds.playing;
        if (oh != null && (port != oh.port || !"127.0.0.1".equals(host))) OpenHostWorlds.playing = null;
        connectHost = host;
        connectPort = port;
        connectTarget = targetFor(host, port);
        Joiner j = joiner;
        connectRoom = connectTarget.startsWith("room:") && j != null ? j.code : null;
    }

    static volatile String connectTarget, connectRoom;

    public static String joinedRoom() { return connectRoom; }

    public static String targetFor(String host, int port) {
        Joiner j = joiner;
        String h = host == null ? "" : host.trim().toLowerCase(java.util.Locale.ROOT);
        boolean loopback = h.equals("127.0.0.1") || h.equals("localhost") || h.equals("::1") || h.equals("[::1]");
        if (loopback && j != null && j.port > 0 && port == j.port) return "room:" + j.code;
        return "server:" + h + ":" + port;
    }

    public static String handshakeName(String target, String name) {
        byte[] key = PasswordStore.get(target);
        return key == null || name == null ? name : openhouse.RoomPassword.proof(key, name);
    }

    private static Screen passwordHandled;

    static boolean connectingToOwnWorld() {
        return LocalServer.hostToken(connectHost, connectPort) != null;
    }

    static String[] disconnectReason(Screen s) {
        if (!(s instanceof net.minecraft.client.gui.ScreenConnectFailed)) return null;
        try {
            java.lang.reflect.Field m = net.minecraft.client.gui.ScreenConnectFailed.class.getDeclaredField("errorMessage");
            java.lang.reflect.Field d = net.minecraft.client.gui.ScreenConnectFailed.class.getDeclaredField("errorDetail");
            m.setAccessible(true);
            d.setAccessible(true);
            Object what = m.get(s), why = d.get(s);
            return new String[] { what == null ? "" : what.toString(), why == null ? "" : why.toString() };
        } catch (Throwable t) {

            try {
                java.util.List<String> v = new java.util.ArrayList<>();
                for (java.lang.reflect.Field f : s.getClass().getDeclaredFields()) {
                    if (f.getType() != String.class || java.lang.reflect.Modifier.isStatic(f.getModifiers())) continue;
                    f.setAccessible(true);
                    Object o = f.get(s);
                    v.add(o == null ? "" : o.toString());
                }
                return v.size() == 2 ? new String[] { v.get(0), v.get(1) } : null;
            } catch (Throwable t2) { return null; }
        }
    }

    public static boolean connectingToRoom() {
        String h = connectHost;
        Joiner j = joiner;
        if (h == null || j == null || j.port <= 0 || connectPort != j.port) return false;
        h = h.trim().toLowerCase(java.util.Locale.ROOT);
        return h.equals("127.0.0.1") || h.equals("localhost") || h.equals("::1") || h.equals("[::1]");
    }

    public static final String LAN_MARK = " (OpenHouse)";
    public static boolean isRoomEntry(String name, String motd, String address) {
        if ((name != null && name.endsWith(LAN_MARK)) || (motd != null && motd.endsWith(LAN_MARK))) return true;
        if (address == null) return false;
        String a = address.trim().toLowerCase(java.util.Locale.ROOT);
        int c = a.lastIndexOf(':');
        if (c <= 0) return false;
        String host = a.substring(0, c);
        int port;
        try { port = Integer.parseInt(a.substring(c + 1)); } catch (NumberFormatException e) { return false; }
        boolean loopback = host.equals("127.0.0.1") || host.equals("localhost") || host.equals("[::1]") || host.equals("::1");
        Joiner j = joiner;
        return loopback && j != null && j.port > 0 && port == j.port;
    }

    private static Properties settings() {
        Properties p = new Properties();
        File f = new File(dataDir(), "openhouse.properties");
        if (f.isFile()) try (FileInputStream in = new FileInputStream(f)) { p.load(in); } catch (Exception ignored) { }
        return p;
    }

    public static String shareFoldersSetting() {
        return settings().getProperty(openhouse.ShareFolders.SETTING, openhouse.ShareFolders.DEFAULT).trim();
    }

    static boolean keepMyMods() {
        return "true".equals(settings().getProperty("keep-my-mods", "false").trim());
    }

    static void set_keep_my_mods(boolean on) {
        Properties p = settings();
        p.setProperty("keep-my-mods", on ? "true" : "false");
        File d = dataDir();
        d.mkdirs();
        try (FileOutputStream out = new FileOutputStream(new File(d, "openhouse.properties"))) {
            p.store(out, "OpenHouse");
        } catch (Exception e) {
            LOG.warn("can't save keep-my-mods: {}", e.toString());
        }
    }

    private static Boolean locator_on;

    public static boolean locator_on() {
        Boolean b = locator_on;
        if (b == null) locator_on = b = !"false".equals(settings().getProperty("player-locator", "true").trim());
        return b;
    }

    public static void set_locator(boolean on) {
        locator_on = on;
        Properties p = settings();
        p.setProperty("player-locator", on ? "true" : "false");
        File d = dataDir();
        d.mkdirs();
        try (FileOutputStream out = new FileOutputStream(new File(d, "openhouse.properties"))) {
            p.store(out, "OpenHouse");
        } catch (Exception e) {
            LOG.warn("can't save player-locator: {}", e.toString());
        }
    }

    static final boolean FAR_PARKED = true;

    private static volatile Boolean opt_on;
    public static boolean opt_on() {
        Boolean b = opt_on;
        if (b == null) opt_on = b = "true".equals(setting("optimizations", "true"));
        return b;
    }
    public static void set_opt(boolean on) { opt_on = on; put_setting("optimizations", on ? "true" : "false"); }

    public static boolean mod_updates() { return "true".equals(setting("mod-updates", "false")); }
    public static void set_mod_updates(boolean on) { put_setting("mod-updates", on ? "true" : "false"); }

    private static volatile Boolean far_on;

    public static boolean far_on() {
        if (FAR_PARKED) return false;
        Boolean b = far_on;
        if (b == null) far_on = b = "true".equals(settings().getProperty("far-terrain2", "false").trim());
        return b;
    }

    public static void set_far(boolean on) {
        far_on = on;
        Properties p = settings();
        p.remove("far-terrain");
        p.setProperty("far-terrain2", on ? "true" : "false");
        File d = dataDir();
        d.mkdirs();
        try (FileOutputStream out = new FileOutputStream(new File(d, "openhouse.properties"))) {
            p.store(out, "OpenHouse");
        } catch (Exception e) {
            LOG.warn("can't save far-terrain: {}", e.toString());
        }
    }

    static void rememberCode(String code) {
        Properties p = settings();
        if (code.equals(p.getProperty("lastCode"))) return;
        p.setProperty("lastCode", code);
        File d = dataDir();
        d.mkdirs();
        try (FileOutputStream out = new FileOutputStream(new File(d, "openhouse.properties"))) {
            p.store(out, "OpenHouse");
        } catch (Exception e) {
            LOG.warn("can't save the last room code: {}", e.toString());
        }
    }
}
