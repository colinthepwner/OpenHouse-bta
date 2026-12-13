package openhouse.mod.server;

import openhouse.Host;
import openhouse.Rtc;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.util.Properties;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.MinecraftServer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class ServerRoom {
    public static final Logger LOG = LoggerFactory.getLogger("OpenHouse");
    static final ServerRoom INSTANCE = new ServerRoom();

    private final File file = new File(FabricLoader.getInstance().getConfigDir().toFile(), "openhouse.properties");

    private final File dataDir = System.getProperty("openhouse.dataDir") != null ? new File(System.getProperty("openhouse.dataDir"))
            : new File(FabricLoader.getInstance().getGameDir().toFile(), "openhouse");

    volatile boolean enabled = true;
    volatile String code = "";
    volatile String address = "";
    volatile String token = "";
    volatile boolean shareMods = true;
    volatile boolean autoUpdate = true;
    volatile boolean pauseSeasons = true;
    volatile boolean pauseDaylight = true;

    volatile String password = "";
    volatile boolean whitelist = false;

    final java.util.Set<String> whitelistNames = java.util.Collections.synchronizedSet(new java.util.LinkedHashSet<>());

    public static final boolean LAN = System.getProperty("openhouse.lan") != null;

    public static final boolean OPENHOST = System.getProperty("openhouse.openhost") != null;

    public static final String ROOM_MARKER = "OPENHOUSE ROOM ";

    public static final String UP_MARKER = "OPENHOUSE SERVER UP";

    public static final String PUB_OFF_MARKER = "This room is off the public rooms list: only whitelisted players";

    public static final String HOST_TOKEN_ENV = "OPENHOUSE_HOST_TOKEN";
    public static final int HOST_TOKEN_LENGTH = 16;
    private static final byte[] HOST_TOKEN = hostTokenFromEnv();

    private static byte[] hostTokenFromEnv() {
        String t = LAN ? System.getenv(HOST_TOKEN_ENV) : null;

        return t != null && t.length() == HOST_TOKEN_LENGTH ? t.getBytes(StandardCharsets.UTF_8) : null;
    }

    public static boolean isHostToken(String name) {
        byte[] t = HOST_TOKEN;
        return t != null && name != null && java.security.MessageDigest.isEqual(t, name.getBytes(StandardCharsets.UTF_8));
    }

    public static volatile String lanHostName;

    public static boolean isLanHost(net.minecraft.core.net.command.CommandSource s) {
        String h = lanHostName;
        if (!LAN || h == null || s == null) return false;
        net.minecraft.core.entity.player.Player p = s.getSender();
        return p != null && h.equalsIgnoreCase(p.username);
    }

    public static final int ROOM_CAP = openhouse.mod.RoomCap.CAP;
    public static final String FULL = openhouse.mod.RoomCap.FULL;
    private static final java.util.Map<String, Long> full_told = new java.util.HashMap<>();
    private static long full_any;

    static String roomFull(String name) {
        if (OPENHOST) return null;
        MinecraftServer server = MinecraftServer.getInstance();
        if (server == null || server.playerList == null) return null;
        int on;
        try { on = server.playerList.playerEntities.size(); } catch (RuntimeException e) { return null; }
        if (on < ROOM_CAP) return null;
        LOG.info("{} couldn't join: OpenHouse rooms hold {} players (OpenHost has no such limit)", name, ROOM_CAP);
        tellHostFull(server, name);
        return FULL;
    }

    private static synchronized void tellHostFull(MinecraftServer server, String name) {
        String Y = String.valueOf(net.minecraft.core.net.command.TextFormatting.YELLOW);
        long now = System.currentTimeMillis();
        String k = name.toLowerCase(java.util.Locale.ROOT);
        Long last = full_told.get(k);
        if (last != null && now - last < 600_000) return;
        if (now - full_any < 300_000) return;
        full_told.put(k, now);
        full_any = now;
        if (full_told.size() > 500) full_told.clear();
        String[] lines = LAN
                ? new String[] { Y + name + " couldn't join: Open to Friends worlds hold " + ROOM_CAP + " players.",
                                 Y + "For more, close the world and use Move to OpenHost (the server rack button in your world list)." }
                : new String[] { Y + name + " couldn't join: OpenHouse rooms hold " + ROOM_CAP + " players.",
                                 Y + "For more, run this server with OpenHost.jar (github.com/colinthepwner/OpenHouse-bta)." };
        try {
            for (net.minecraft.server.entity.player.PlayerServer p : new java.util.ArrayList<>(server.playerList.playerEntities)) {
                boolean boss = LAN ? isLanHostName(p.username) : (p.uuid != null && server.playerList.isOp(p.uuid));
                if (boss) for (String l : lines) Say.to(p, l);
            }
        } catch (Throwable t) { LOG.info("couldn't tell the host the room is full: {}", t.toString()); }
    }

    static void tell_boss(String line) {
        LOG.info(line);
        MinecraftServer server = MinecraftServer.getInstance();
        if (server == null || server.playerList == null) return;
        try {
            for (net.minecraft.server.entity.player.PlayerServer p : new java.util.ArrayList<>(server.playerList.playerEntities)) {
                boolean boss = LAN ? isLanHostName(p.username) : (p.uuid != null && server.playerList.isOp(p.uuid));
                if (boss) Say.to(p, net.minecraft.core.net.command.TextFormatting.YELLOW + line);
            }
        } catch (Throwable t) { LOG.info("couldn't tell the host: {}", t.toString()); }
    }

    public static boolean isLanHostName(String n) { String h = lanHostName; return h != null && n != null && h.equalsIgnoreCase(n); }

    public static String loginRefusal(String name, java.util.UUID id, String proof, boolean host) {
        if (host || name == null) return null;
        ServerRoom r = INSTANCE;
        String full = roomFull(name);
        if (full != null) return full;
        String pw = r.password;
        if (!pw.isEmpty()) {
            if (proof == null) { LOG.info("{} didn't give the server's password - turned away", name); return openhouse.RoomPassword.NEEDED; }
            if (openhouse.RoomPassword.isOld(proof)) { LOG.info("{} has an OpenHouse too old for the server's password - turned away", name); return openhouse.RoomPassword.OLD; }
            if (openhouse.RoomPassword.locked(name)) { LOG.info("{} is locked out after wrong passwords - turned away", name); return openhouse.RoomPassword.LOCKED; }
            if (!openhouse.RoomPassword.matches(pw, proof, name)) {
                openhouse.RoomPassword.wrongGuess(name);
                LOG.info("{} gave a wrong (or reused) password - turned away", name);
                return openhouse.RoomPassword.WRONG;
            }
            openhouse.RoomPassword.rightGuess(name);
        }
        if (r.whitelist && !r.whitelistNames.contains(name.toLowerCase(java.util.Locale.ROOT))) {
            MinecraftServer server = MinecraftServer.getInstance();
            boolean realId = id != null && (id.getMostSignificantBits() != 0 || id.getLeastSignificantBits() != 0);
            if (!(realId && server != null && server.playerList != null && server.playerList.isOp(id))) {
                LOG.info("{} isn't on the whitelist - turned away", name);
                return "You're not on this server's whitelist.";
            }
        }
        return null;
    }

    public static final long STATS_MS = Long.getLong("openhouse.openhost.stats", 0L) * 1000;
    private static long statsFrom, statsTicks, statsTickAt, statsNanos, statsWorst;

    public static void statsTickStart() {
        statsTickAt = System.nanoTime();
    }

    public static void statsTickEnd(MinecraftServer s) {
        long took = System.nanoTime() - statsTickAt;
        long now = System.currentTimeMillis();
        if (statsFrom == 0) { statsFrom = now; return; }
        statsTicks++;
        statsNanos += took;
        statsWorst = Math.max(statsWorst, took);
        if (now - statsFrom < STATS_MS) return;
        Runtime r = Runtime.getRuntime();
        int players = s.playerList == null ? 0 : s.playerList.playerEntities.size();
        LOG.info(String.format(java.util.Locale.ROOT, "stats: tps %.1f  mspt avg %.1f max %.1f  mem %d/%d MB  players %d",
                statsTicks * 1000.0 / (now - statsFrom), statsNanos / 1e6 / Math.max(1, statsTicks), statsWorst / 1e6,
                (r.totalMemory() - r.freeMemory()) >> 20, r.maxMemory() >> 20, players));
        statsFrom = now;
        statsTicks = statsNanos = statsWorst = 0;
    }

    public static volatile boolean restartRequested;

    public static void restart(MinecraftServer s) {
        restartRequested = true;
        LOG.info("restarting the server - saving the world first");
        s.initiateShutdown();
    }

    private static final java.util.regex.Pattern SECRET = java.util.regex.Pattern.compile("(?i)^(\\s*/?\\s*(?:oh|roomcode)\\s+password\\s+)(?!off\\s*$)(\\S.*)$");

    public static String hideSecret(String line) {
        if (line == null) return null;
        java.util.regex.Matcher m = SECRET.matcher(line);
        return m.matches() ? m.group(1) + "••••" : line;
    }

    volatile boolean pub;
    private String pub_said;
    private static int pub_cnt;

    synchronized boolean setPublic(boolean on) {
        if (pub == on) return false;
        pub = on;
        boolean wl_off = on && whitelist;
        if (wl_off) { whitelist = false; LOG.info("Whitelist off: a public room is for anybody who finds it."); }
        if (!LAN || wl_off) save();
        LOG.info(on ? "This room is on the public rooms list now: anybody can see its code there." : "This room is off the public rooms list.");
        lobby_push();
        return wl_off;
    }

    synchronized void lobby_push() {
        Host h = host;
        if (h == null) return;
        String j = null;
        if (pub && enabled) {
            int n = 0, max = 0;
            try {
                net.minecraft.server.MinecraftServer s = net.minecraft.server.MinecraftServer.getInstance();
                n = VoiceRelay.players(s).size();
                max = s.maxPlayers;
            } catch (Throwable ignored) { }
            j = openhouse.Json.write(openhouse.Json.map("n", n, "max", max, "pw", !password.isEmpty() || whitelist, "oh", openhouse.Version.VERSION));
        }
        if (java.util.Objects.equals(j, pub_said)) return;
        pub_said = j;
        h.lobby(j);
    }

    public static void lobby_tick() {
        if (++pub_cnt % 60 != 0) return;
        ServerRoom r = get();
        if (r != null && (r.pub || r.pub_said != null)) r.lobby_push();
    }

    synchronized void setPassword(String pw) {
        password = pw == null ? "" : pw;
        save();
    }

    synchronized boolean setWhitelist(boolean on) {
        whitelist = on;
        boolean pub_off = on && pub;
        if (pub_off) { pub = false; LOG.info(PUB_OFF_MARKER + " can join it now."); }
        save();
        if (pub_off) lobby_push();
        return pub_off;
    }

    synchronized boolean whitelistAdd(String name) {
        boolean added = whitelistNames.add(name.toLowerCase(java.util.Locale.ROOT));
        if (added) save();
        return added;
    }

    synchronized boolean whitelistRemove(String name) {
        boolean removed = whitelistNames.remove(name.toLowerCase(java.util.Locale.ROOT));
        if (removed) save();
        return removed;
    }

    java.util.List<String> whitelisted() {
        synchronized (whitelistNames) { return new java.util.ArrayList<>(whitelistNames); }
    }

    public static java.util.UUID playerId(String name, java.util.UUID sent, boolean host) {
        boolean none = sent == null || (sent.getMostSignificantBits() == 0 && sent.getLeastSignificantBits() == 0);
        if (host || !none || name == null) return sent;
        java.util.UUID id = java.util.UUID.nameUUIDFromBytes(("OfflinePlayer:" + name).getBytes(StandardCharsets.UTF_8));
        if (!LAN) adoptSharedSave(id);
        return id;
    }

    static final String ADOPTED_NOTE = ".openhouse-handed-on";
    private static void adoptSharedSave(java.util.UUID id) {
        File dir = playersDir();
        if (dir == null) return;
        File shared = new File(dir, new java.util.UUID(0, 0) + ".dat");
        File own = new File(dir, id + ".dat");
        File note = new File(dir, shared.getName() + ADOPTED_NOTE);
        if (!shared.isFile() || own.exists() || note.exists()) return;
        try {
            java.nio.file.Files.copy(shared.toPath(), own.toPath());
            java.nio.file.Files.write(note.toPath(), (id + "\n").getBytes(StandardCharsets.UTF_8));
            LOG.info("the save account-less players used to share is now {}'s own ({})", id, own.getName());
        } catch (java.io.IOException e) {
            LOG.info("couldn't hand the shared account-less save to {} ({}) - starting them fresh", id, e.toString());
        }
    }

    private volatile Host host;
    private volatile String target;
    volatile String liveCode;

    private ServerRoom() { }

    public static ServerRoom get() { return INSTANCE; }

    public static String lan_tag() {
        ServerRoom r = INSTANCE;
        String c = r.liveCode;
        if (!r.enabled || c == null || c.isEmpty()) return "";
        return "[OH]" + c + (r.password == null || r.password.isEmpty() ? "" : ",p") + "[/OH]";
    }

    public synchronized void serverStarted(MinecraftServer server) {
        load();
        if (LAN || OPENHOST) watchParent(server);
        if (!LAN && !OPENHOST && autoUpdate) updateInBackground();

        if (OPENHOST && autoUpdate && Boolean.getBoolean("openhouse.openhost.canUpdate")) watch_openhost(server);
        if (OPENHOST) {
            windowTitle(null);

            HostUi.read(HostUi.KEY, "modern");
            HostUi.read(HostUi.THEME, "dark");
        }
        String ip = server.propertyManager.getStringProperty("server-ip", "");
        int port = server.argPort >= 0 ? server.argPort : server.propertyManager.getIntProperty("server-port", 25565);

        String h = ip.isEmpty() || ip.equals("0.0.0.0") || ip.equals("::") ? "127.0.0.1" : ip;
        target = address.isEmpty() ? h + ":" + port : address;

        if (openhouse.mod.Solo.SERVER) { LOG.info("single player on a background server"); return; }
        LanAnnounce.start_if_needed(server, port);
        save();
        if (!enabled) {
            LOG.info("Room codes are off ({} or /oh on)", file.getPath());
            return;
        }
        startHost();
    }

    public static void waitForWorld() {
        String gate = System.getProperty("openhouse.worldGate");
        if (!LAN || gate == null || gate.isEmpty()) return;
        File f = new File(gate);
        if (f.isFile()) return;
        LOG.info("waiting for the host's game to finish saving the world");
        ProcessHandle parent = null;
        try { parent = ProcessHandle.of(Long.parseLong(System.getProperty("openhouse.parentPid", ""))).orElse(null); } catch (Exception ignored) { }
        long until = System.currentTimeMillis() + 10 * 60 * 1000L;
        boolean interrupted = false;
        while (!f.isFile()) {
            if ((parent != null && !parent.isAlive()) || System.currentTimeMillis() > until) {
                LOG.warn("the host's game never finished closing the world - stopping without opening it");

                Runtime.getRuntime().halt(0);
            }

            try { Thread.sleep(50); } catch (InterruptedException e) { interrupted = true; }
        }
        if (interrupted) Thread.currentThread().interrupt();
        LOG.info("the world is saved - opening it");
    }

    private volatile String crash;
    public static final String CRASH_MARKER = "OPENHOUSE CRASHED ";

    public static final String ROOMFAIL_MARKER = "OPENHOUSE ROOMFAIL ";

    public static volatile Throwable lastTickError;

    public void crashed(Throwable t) {
        if (!(LAN || OPENHOST) || crash != null) return;
        String s = t == null ? "an error" : t.toString();

        s = s.replace('\n', ' ').replace('\r', ' ');
        if (s.length() > 200) s = s.substring(0, 200) + "...";
        crash = s;
        System.out.println(CRASH_MARKER + s);
        System.out.flush();
    }

    public synchronized void serverStopping() {

        if (LAN || OPENHOST) {
            MinecraftServer server = MinecraftServer.getInstance();

            String c = crash;
            String why = !LAN ? (c == null ? "The server stopped." : "The server crashed (" + shortName(c) + "). Try again in a minute.")
                    : c == null ? "The host closed their world." : "The world crashed (" + shortName(c) + ").";
            try {
                if (server != null && server.playerList != null)
                    for (net.minecraft.server.entity.player.PlayerServer p : new java.util.ArrayList<>(server.playerList.playerEntities))
                        p.playerNetServerHandler.kickPlayer(why);
            } catch (Throwable t) {
                LOG.warn("couldn't tell players the world is closing: {}", t.toString());
            }
            Thread t = new Thread(() -> {
                try { Thread.sleep(1500); } catch (InterruptedException ignored) { }
                stopHost();
            }, "openhouse room stop");
            t.setDaemon(true);
            t.start();
            return;
        }
        stopHost();
    }

    static String shortName(String throwable) {
        int colon = throwable.indexOf(':');
        String cls = colon >= 0 ? throwable.substring(0, colon) : throwable;
        int dot = cls.lastIndexOf('.');
        cls = dot >= 0 ? cls.substring(dot + 1) : cls;
        return cls.length() > 60 ? cls.substring(0, 60) : cls;
    }

    public static void open_solo() {
        ServerRoom r = INSTANCE;
        r.save();
        if (!r.enabled) { LOG.info("Room codes are off ({} or /oh on)", r.file.getPath()); return; }
        r.startHost();
    }

    synchronized void startHost() {
        if (host != null || target == null) return;
        final Host[] self = new Host[1];

        Host h = new Host(dataDir, code, token, target, shareManifest(), s -> { if (Rtc.coarseProgress(s)) LOG.info(s); }, (c, t) -> {

            if (host != self[0]) return;
            liveCode = c;
            boolean wasTaken = takenCode != null;
            takenCode = null;
            takenCount = 0;
            if (LAN) { System.out.println(ROOM_MARKER + c); System.out.flush(); }
            if (OPENHOST) rememberLiveRoom(c, t);
            if (LAN) world_live(c, t);
            if (!c.equals(code) || !t.equals(token)) {
                code = c;
                token = t;
                save();
            }
            if (!LAN) {
                if (wasTaken) LOG.info("Room code {} is this server's now - players can join with it.", c);

                if (!Rtc.isPicked(c) && !hinted) {
                    hinted = true;
                    LOG.info("This code changes every time the server starts. For one that stays, type: oh set <name>   (6-16 letters/digits, e.g. oh set MYWORLD)");
                }
            }
            if (OPENHOST) windowTitle("room code " + c);
        });

        h.onWarn = s -> LOG.warn(s);
        h.onTell = ServerRoom::tell_boss;
        h.onFail = s -> {
            LOG.warn(s);
            if (LAN) { System.out.println(ROOMFAIL_MARKER + s); System.out.flush(); }
            if (OPENHOST) windowTitle("room codes are off, see the log");
        };
        h.onTaken = c -> {
            if (host != self[0] || !Rtc.isPicked(c)) return;
            int n = ++takenCount;
            if (n == 2 || (n > 2 && n % 20 == 2)) {
                takenCode = c;
                LOG.warn("Room code {} is taken - another server is using it, so players can't join this one with it. "
                        + "Pick a different code: oh set <name> (6-16 letters/digits), or code= in config/openhouse.properties.", c);
                if (OPENHOST) windowTitle("room code " + c + " is taken (oh set <name>)");
            }
        };
        self[0] = h;
        host = h;
        pub_said = null;
        lobby_push();
        h.pool(FabricLoader.getInstance().getGameDir().toFile(), shareFolders);
        if (bridge) h.bridge_info(bridge_info()); else h.bridge_off();
        h.start();
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static void names_of(StringBuilder b, String tag, net.minecraft.core.data.registry.Registry r) {
        try {
            for (Object o : r) {
                String k = r.getKey(o);
                if (k == null) continue;
                b.append(tag).append('\t').append(r.getNumericIdOfItem(o)).append('\t').append(k.startsWith("minecraft:") ? k.substring(10) : k).append('\n');
            }
        } catch (Throwable ignored) { }
    }

    private java.io.File bridge_info() {
        try {
            java.io.File f = new java.io.File(dataDir, "bridge-info.txt");
            StringBuilder b = new StringBuilder();
            net.minecraft.core.lang.I18n i18n = net.minecraft.core.lang.I18n.getInstance();

            try {
                for (String k : net.minecraft.core.net.packet.PacketMessageTranslatable.ID2KEY_MAP)
                    b.append("M\t").append(k).append('\t').append(i18n.translateKey(k).replace('\n', ' ').replace('\t', ' ')).append('\n');
            } catch (Throwable ignored) { }

            try {
                java.util.Properties lang = lang_entries(i18n);
                if (lang != null) for (String k : lang.stringPropertyNames())
                    if (k.startsWith("container.")) b.append("L\t").append(k).append('\t').append(clean(lang.getProperty(k))).append('\n');
            } catch (Throwable ignored) { }
            names_of(b, "W", net.minecraft.core.data.registry.Registries.WORLD_TYPES);
            names_of(b, "G", net.minecraft.core.data.registry.Registries.BIOMES);

            int[] lit = net.minecraft.core.block.Blocks.lightEmission;
            for (net.minecraft.core.block.Block<?> bl : net.minecraft.core.block.Blocks.blocksList) {
                if (bl == null) continue;
                String kind;
                int rgb = 0x808080;
                double h = 1;
                try {
                    kind = block_kind(bl);
                    rgb = net.minecraft.core.block.material.MaterialColor.getColorFromIndex(net.minecraft.core.block.material.MaterialColor.getColorIndexFromBlock(bl, 0));
                    h = bl.getLogic().getBoundsRaw().maxY - bl.getLogic().getBoundsRaw().minY;
                } catch (Throwable t) { kind = "cube"; }
                b.append("B\t").append(bl.id()).append('\t').append(bl.namespaceId()).append('\t').append(kind).append('\t')
                        .append(Integer.toHexString(rgb & 0xffffff)).append('\t').append(lit != null && bl.id() < lit.length ? lit[bl.id()] : 0)
                        .append('\t').append(String.format(java.util.Locale.ROOT, "%.3f", h)).append('\t').append(name_of(i18n, bl.getLanguageKey(0)))
                        .append('\t').append(facing(bl)).append('\n');
            }
            for (net.minecraft.core.item.Item it : net.minecraft.core.item.Item.itemsList) {
                if (it == null || it.id < 16384) continue;
                String n;
                try { n = it.getTranslatedName(new net.minecraft.core.item.ItemStack(it)); } catch (Throwable t) { n = ""; }
                b.append("I\t").append(it.id).append('\t').append(it.namespaceID).append('\t').append(item_kind(it)).append('\t').append(clean(n)).append('\n');
            }

            try { mobs(b); } catch (Throwable t) { LOG.info("no mob list for other versions: {}", t.toString()); }
            java.nio.file.Files.write(f.toPath(), b.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8));
            return f;
        } catch (Throwable t) {
            LOG.warn("couldn't write the chat lines for players on other BTA versions: {}", t.toString());
            return null;
        }
    }

    static void mobs(StringBuilder b) {
        net.minecraft.core.world.World w = null;
        try { w = MinecraftServer.getInstance().getDimensionWorld(0); } catch (Throwable ignored) { }
        for (net.minecraft.core.entity.EntityDispatcher.EntityDispatcherEntry<?> e : net.minecraft.core.entity.EntityDispatcher.getInstance().entries) {
            Class<?> c = e.entityClass;
            if (c == null || e.namespaceID == null || !net.minecraft.core.entity.Mob.class.isAssignableFrom(c) || net.minecraft.core.entity.player.Player.class.isAssignableFrom(c)) continue;
            String kind = net.minecraft.core.entity.animal.MobWaterAnimal.class.isAssignableFrom(c) ? "water"
                    : net.minecraft.core.entity.MobFlying.class.isAssignableFrom(c) ? "flying"
                    : net.minecraft.core.entity.monster.MobMonster.class.isAssignableFrom(c) ? "monster"
                    : net.minecraft.core.entity.animal.MobAnimal.class.isAssignableFrom(c) ? "animal" : "mob";
            float wd = 0.6f, ht = 1.8f;
            try {
                net.minecraft.core.entity.Entity en = w == null ? null : net.minecraft.core.entity.EntityDispatcher.getInstance().createEntityInWorld(e.entityClass, w);
                if (en != null) { wd = en.bbWidth; ht = en.bbHeight; }
            } catch (Throwable ignored) { }
            b.append("E\t").append(e.namespaceID).append('\t').append(kind).append('\t')
                    .append(String.format(java.util.Locale.ROOT, "%.2f\t%.2f", wd, ht)).append('\n');
        }
    }

    static String name_of(net.minecraft.core.lang.I18n i18n, String key) {
        try {
            String k = key.endsWith(".name") ? key : key + ".name";

            java.util.Properties have = lang_entries(i18n);

            if (have == null || !have.containsKey(k)) return "";
            String n = i18n.translateKey(k);
            return n == null || n.equals(k) ? "" : clean(n);
        } catch (Throwable t) { return ""; }
    }

    static java.util.Properties lang_entries(net.minecraft.core.lang.I18n i18n) {
        try {
            Object lang = i18n.getCurrentLanguage();
            for (Class<?> c = lang == null ? null : lang.getClass(); c != null; c = c.getSuperclass()) {
                try {
                    java.lang.reflect.Field f = c.getDeclaredField("entries");
                    f.setAccessible(true);
                    Object p = f.get(lang);
                    return p instanceof java.util.Properties ? (java.util.Properties) p : null;
                } catch (NoSuchFieldException ignored) { }
            }
        } catch (Throwable ignored) { }
        return null;
    }
    static String clean(String n) { return n == null ? "" : n.replace('\t', ' ').replace('\n', ' ').trim(); }

    static final String SIDES = "DOWN UP NORTH SOUTH WEST EAST";
    static String facing(net.minecraft.core.block.Block<?> bl) {
        try {
            java.lang.reflect.Method m = null;
            for (Class<?> c = bl.getLogic().getClass(); c != null && m == null; c = c.getSuperclass())
                try { m = c.getDeclaredMethod("getDirectionFromMeta", int.class); } catch (NoSuchMethodException ignored) { }
            if (m == null || !java.lang.reflect.Modifier.isStatic(m.getModifiers()) || !m.getReturnType().isEnum()) return "";
            m.setAccessible(true);
            StringBuilder b = new StringBuilder(16);
            boolean turns = false;
            for (int meta = 0; meta < 16; meta++) {
                char ch = '-';
                try {
                    Object d = m.invoke(null, meta);
                    int i = d == null ? -1 : java.util.Arrays.asList(SIDES.split(" ")).indexOf(((Enum<?>) d).name());
                    if (i >= 0) ch = (char) ('0' + i);
                } catch (Throwable ignored) { }
                if (meta > 0 && ch != b.charAt(0)) turns = true;
                b.append(ch);
            }
            return turns ? b.toString() : "";
        } catch (Throwable t) { return ""; }
    }

    static String block_kind(net.minecraft.core.block.Block<?> bl) {
        Object l = bl.getLogic();
        if (l instanceof net.minecraft.core.block.BlockLogicFluid)
            return bl.getMaterial() == net.minecraft.core.block.material.Materials.LAVA ? "lava" : "water";
        if (l instanceof net.minecraft.core.block.BlockLogicSlab) return "slab";
        if (l instanceof net.minecraft.core.block.BlockLogicStairs) return "stairs";
        if (l instanceof net.minecraft.core.block.BlockLogicFenceGate) return "gate";
        if (l instanceof net.minecraft.core.block.BlockLogicFence || l instanceof net.minecraft.core.block.BlockLogicFenceThin) return "fence";
        if (l instanceof net.minecraft.core.block.BlockLogicTorch) return "torch";
        if (l instanceof net.minecraft.core.block.BlockLogicFlower) return "plant";
        if (l instanceof net.minecraft.core.block.BlockLogicLayerBase) return "layer";
        if (l instanceof net.minecraft.core.block.BlockLogicDoor) return "door";
        if (l instanceof net.minecraft.core.block.BlockLogicTrapDoor) return "trapdoor";
        if (l instanceof net.minecraft.core.block.BlockLogicLadder) return "ladder";
        if (l instanceof net.minecraft.core.block.BlockLogicButton) return "button";
        if (l instanceof net.minecraft.core.block.BlockLogicPressurePlate) return "plate";
        if (l instanceof net.minecraft.core.block.BlockLogicChest) return "chest";
        if (l instanceof net.minecraft.core.block.BlockLogicLeavesBase) return "leaves";
        if (l instanceof net.minecraft.core.block.BlockLogicFire) return "fire";
        if (l instanceof net.minecraft.core.block.BlockLogicTransparent) return "glass";
        if (l instanceof net.minecraft.core.block.BlockLogicWorkbench) return "workbench";

        try {
            if (bl.isEntityTile && bl.entitySupplier != null && bl.getLogic().isCubeShaped()) {
                Object te = bl.entitySupplier.get();

                if (te instanceof net.minecraft.core.block.entity.TileEntityFurnace || te instanceof net.minecraft.core.block.entity.TileEntityFurnaceBlast
                        || te instanceof net.minecraft.core.block.entity.TileEntityTrommel) return "furnace";
                if (te instanceof net.minecraft.core.block.entity.TileEntityDispenser) return "dispenser";
                if (te instanceof net.minecraft.core.player.inventory.container.Container) return "box";
            }
        } catch (Throwable ignored) { }
        return bl.getLogic().isCubeShaped() ? "cube" : "other";
    }

    static String item_kind(net.minecraft.core.item.Item it) {
        if (it instanceof net.minecraft.core.item.tool.ItemToolPickaxe) return "pickaxe";
        if (it instanceof net.minecraft.core.item.tool.ItemToolAxe) return "axe";
        if (it instanceof net.minecraft.core.item.tool.ItemToolShovel) return "shovel";
        if (it instanceof net.minecraft.core.item.tool.ItemToolSword) return "sword";
        if (it instanceof net.minecraft.core.item.tool.ItemToolHoe) return "hoe";
        if (it instanceof net.minecraft.core.item.ItemFood) return "food";
        if (it instanceof net.minecraft.core.item.ItemBow) return "bow";
        if (it instanceof net.minecraft.core.item.ItemArmor) return "armor";
        return "item";
    }

    volatile String takenCode;
    private int takenCount;
    private boolean hinted;

    static void windowTitle(String what) {
        if (java.awt.GraphicsEnvironment.isHeadless()) return;
        String title = "OpenHost" + (what != null ? " - " + what : "");
        javax.swing.SwingUtilities.invokeLater(() -> {
            try {
                HostWindow mine = HostWindow.current;
                for (java.awt.Frame f : java.awt.Frame.getFrames()) {
                    if (mine != null && f == mine.frame) continue;
                    String t = f.getTitle();
                    if (f.isDisplayable() && t != null && (t.equals("Minecraft server") || t.startsWith("OpenHost"))) f.setTitle(title);
                }
            } catch (Throwable ignored) { }
        });
    }

    synchronized void stopHost() {
        Host h = host;
        host = null;
        liveCode = null;
        takenCode = null;
        takenCount = 0;
        if (h != null) h.stop();
    }

    boolean running() { return host != null; }

    private java.io.File shareManifest() {
        if (!shareMods) return null;

        String given = System.getProperty("openhouse.shareManifest");
        if (given != null && !given.isEmpty() && new java.io.File(given).isFile()) {
            LOG.info("sharing the host's mods with players who join by code");
            return new java.io.File(given);
        }
        try {

            String real = System.getProperty("openhouse.openhost.mods");
            String prop = real != null && !real.isEmpty() ? real : System.getProperty("fabric.modsFolder");
            java.io.File folder = prop != null && !prop.isEmpty() ? new java.io.File(prop) : new java.io.File(FabricLoader.getInstance().getGameDir().toFile(), "mods");
            java.util.List<openhouse.ModShare.Mod> mods = openhouse.ModShare.scan(folder);

            mods.removeIf(m -> openhouse.mod.OpenHouseMod.MOD_ID.equals(m.id));

            java.util.Set<String> benched = new java.util.HashSet<>(java.util.Arrays.asList(System.getProperty("openhouse.openhost.benched", "").split("/")));
            mods.removeIf(m -> benched.contains(m.file));

            java.io.File tp = new java.io.File(FabricLoader.getInstance().getGameDir().toFile(), "texturepacks");
            java.util.List<openhouse.ModShare.Mod> packs = openhouse.ModShare.texturePacks(tp);

            java.io.File[] dirs = tp.listFiles(java.io.File::isDirectory);
            if (dirs != null) { java.util.Arrays.sort(dirs); for (java.io.File d : dirs) {
                if (openhouse.ModShare.built_pack(d)) continue;
                try { java.io.File z = openhouse.ModShare.zip_pack(d, new java.io.File(dataDir, "share-packs")); if (z != null) packs.add(openhouse.ModShare.texturePack(z)); }
                catch (java.io.IOException e) { LOG.info("can't zip texture pack {} to share: {}", d.getName(), e.toString()); }
            } }
            if (!packs.isEmpty()) LOG.info("sharing {} texture pack{} with players who join by code (theirs to turn on)", packs.size(), packs.size() == 1 ? "" : "s");
            mods.addAll(packs);

            java.io.File gd = FabricLoader.getInstance().getGameDir().toFile();

            java.util.List<java.io.File> jars = new java.util.ArrayList<>();
            for (openhouse.ModShare.Mod m : mods) if (m.path != null) jars.add(m.path);
            java.util.List<java.io.File> in_mods = openhouse.ModShare.originals_in(folder, openhouse.ModShare.bridge_keys(jars));
            mods.removeIf(m -> m.path != null && in_mods.contains(m.path));
            java.util.List<openhouse.ModShare.Mod> orig = openhouse.ModShare.originals(gd, in_mods, new java.io.File(gd, "originals"), new java.io.File(dataDir, "originals"));
            if (!orig.isEmpty()) LOG.info("sharing {} original mod file{} (art the ports read) with players who join by code", orig.size(), orig.size() == 1 ? "" : "s");
            mods.addAll(orig);
            int modCount = mods.size() - packs.size() - orig.size();
            LOG.info("sharing {} mod{} with players who join by code", modCount, modCount == 1 ? "" : "s");

            dataDir.mkdirs();
            java.io.File cfg = openhouse.ModShare.zipConfigs(FabricLoader.getInstance().getConfigDir().toFile(),
                    new java.io.File(dataDir, "share-config.zip"), n -> n.equalsIgnoreCase(file.getName()));
            if (cfg != null) mods.add(openhouse.ModShare.extra(cfg, "openhouse:config", "the server's mod settings"));
            java.io.File table = uselessNumericalTable();
            if (table != null) mods.add(openhouse.ModShare.extra(table, "openhouse:uselessnumerical", "the world's id table"));

            try {
                String ids = openhouse.mod.ShareIds.list();
                if (ids != null) {
                    java.io.File idf = new java.io.File(dataDir, "share-ids.txt");
                    java.nio.file.Files.write(idf.toPath(), ids.getBytes(java.nio.charset.StandardCharsets.UTF_8));
                    mods.add(openhouse.ModShare.extra(idf, "openhouse:ids", "the server's block and item numbers"));
                }
            } catch (Exception e) { LOG.warn("can't list the item numbers to share: {}", e.toString()); }
            return openhouse.ModShare.writeHostManifest(mods, new java.io.File(dataDir, "share.json"));
        } catch (Exception e) {
            LOG.warn("can't list this server's mods to share: {}", e.toString());
            return null;
        }
    }

    private java.io.File lastRoomFile() { return new java.io.File(dataDir, "live-room.properties"); }

    private void rememberLiveRoom(String c, String t) {
        Properties p = new Properties();
        p.setProperty("code", c);
        p.setProperty("token", t);
        dataDir.mkdirs();
        try (java.io.FileOutputStream out = new java.io.FileOutputStream(lastRoomFile())) {
            p.store(out, "OpenHost: the room code this run of OpenHost is using (kept across Restart now)");
        } catch (Exception e) {
            LOG.warn("can't note the live room code for a restart: {}", e.toString());
        }
    }

    private java.io.File uselessNumericalTable() {
        if (!FabricLoader.getInstance().isModLoaded("uselessnumerical")) return null;
        MinecraftServer s = MinecraftServer.getInstance();
        if (s == null) return null;
        String level = s.argWorld != null ? s.argWorld : s.propertyManager.getStringProperty("level-name", "world");
        java.io.File world = new java.io.File(level);
        try {
            Class<?> c = Class.forName("gungun974.uselessnumerical.MinecraftIdsConfiguration");
            Object conf = c.getMethod("getInstance").invoke(null);
            c.getMethod("saveWorldConfiguration", java.io.File.class).invoke(conf, world);
        } catch (Throwable t) {
            LOG.info("couldn't have UselessNumerical write its id table ({}) - sharing the saved one", t.toString());
        }
        java.io.File saved = new java.io.File(world, "uselessNumericalSave.dat");
        if (!saved.isFile()) return null;
        try {
            java.io.File copy = new java.io.File(dataDir, "share-uselessnumerical.dat");
            java.nio.file.Files.copy(saved.toPath(), copy.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            return copy;
        } catch (java.io.IOException e) {
            LOG.warn("can't copy the world's UselessNumerical table to share: {}", e.toString());
            return null;
        }
    }

    private void watchParent(MinecraftServer server) {
        String pid = System.getProperty("openhouse.parentPid", "");
        if (pid.isEmpty()) return;
        try {
            java.util.Optional<ProcessHandle> parent = ProcessHandle.of(Long.parseLong(pid));
            if (!parent.isPresent()) { server.initiateShutdown(); return; }
            parent.get().onExit().thenRun(() -> {
                LOG.info(OPENHOST ? "OpenHost was closed - stopping the server" : "the game that opened this world has closed - stopping the server");
                server.initiateShutdown();
            });
        } catch (Exception e) {
            LOG.warn("can't watch the game that started this server: {}", e.toString());
        }
    }

    int players() { Host h = host; return h == null ? 0 : h.players; }

    synchronized void changeCode(String newCode) {
        stopHost();
        code = newCode;
        token = "";
        save();
        if (enabled) startHost();
    }

    synchronized void setEnabled(boolean on) {
        enabled = on;
        save();
        if (on) startHost(); else stopHost();
    }

    volatile String shareFolders = openhouse.ShareFolders.DEFAULT;
    volatile boolean bridge = true;

    private void load() {
        Properties p = new Properties();
        if (file.isFile()) {
            try (InputStreamReader in = new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8)) {
                p.load(in);
            } catch (Exception e) {
                LOG.warn("can't read {}: {} - using defaults", file, e.toString());
            }
        }
        enabled = !"false".equalsIgnoreCase(p.getProperty("enabled", "true").trim());
        String c = p.getProperty("code", "").trim();

        File wf = world_code_file();
        if (wf != null) {
            Properties w = new Properties();
            if (wf.isFile()) try (InputStreamReader in = new InputStreamReader(new FileInputStream(wf), StandardCharsets.UTF_8)) { w.load(in); } catch (Exception e) { LOG.warn("can't read {}: {}", wf, e.toString()); }
            c = w.getProperty("code", "").trim();
            p.setProperty("token", w.getProperty("token", ""));
        }
        code = c.isEmpty() ? "" : (Rtc.normalizeCode(c) != null ? Rtc.normalizeCode(c) : "");
        if (!c.isEmpty() && code.isEmpty()) LOG.warn("code \"{}\" in {} isn't a room code (6-16 letters/digits) - picking one", c, file.getName());
        address = p.getProperty("address", "").trim();
        token = p.getProperty("token", "").trim();

        shareFolders = p.getProperty(openhouse.ShareFolders.SETTING, openhouse.ShareFolders.DEFAULT).trim();

        bridge = !"off".equalsIgnoreCase(p.getProperty("version-bridge", "on").trim());

        if (!Rtc.isPicked(code)) {
            code = "";
            token = "";

            String[] lv = world_last();
            if (lv != null) { code = lv[0]; token = lv[1]; LOG.info("opened again soon after: keeping room code {}", code); }
            if (OPENHOST && Boolean.getBoolean("openhouse.openhost.restarted")) {
                Properties last = new Properties();
                try (InputStreamReader in = new InputStreamReader(new FileInputStream(lastRoomFile()), StandardCharsets.UTF_8)) {
                    last.load(in);
                    String c2 = Rtc.normalizeCode(last.getProperty("code", ""));
                    if (c2 != null && !Rtc.isPicked(c2)) { code = c2; token = last.getProperty("token", ""); }
                } catch (Exception ignored) { }
            }
        }
        shareMods = !"false".equalsIgnoreCase(p.getProperty("shareMods", "true").trim());
        autoUpdate = !"false".equalsIgnoreCase(p.getProperty("autoUpdate", "true").trim());
        pauseSeasons = !"false".equalsIgnoreCase(p.getProperty("pauseSeasonsWhenEmpty", "true").trim());
        pauseDaylight = !"false".equalsIgnoreCase(p.getProperty("pauseDaylightWhenEmpty", "true").trim());

        password = p.getProperty("password", "");
        pub = !LAN && "true".equalsIgnoreCase(p.getProperty("public", "false").trim());
        whitelist = "true".equalsIgnoreCase(p.getProperty("whitelist", "false").trim());
        whitelistNames.clear();
        for (String n : p.getProperty("whitelistPlayers", "").split(",")) {
            n = n.trim().toLowerCase(java.util.Locale.ROOT);
            if (!n.isEmpty()) whitelistNames.add(n);
        }
    }

    @SuppressWarnings("unused") private volatile Process swap;

    private static final java.util.Map<String, Boolean> ACCOUNTS = new java.util.concurrent.ConcurrentHashMap<>();

    private static final java.util.Map<String, String> ACCOUNT_IDS = new java.util.concurrent.ConcurrentHashMap<>();

    public static Boolean mojangAccount(String name) {
        if (!name.matches("[A-Za-z0-9_]{3,16}")) return Boolean.FALSE;
        String key = name.toLowerCase(java.util.Locale.ROOT);
        Boolean known = ACCOUNTS.get(key);
        if (known != null) return known;
        try {
            java.net.HttpURLConnection c = (java.net.HttpURLConnection) new java.net.URL(
                    "https://api.minecraftservices.com/minecraft/profile/lookup/name/" + name).openConnection();
            c.setConnectTimeout(5000);
            c.setReadTimeout(8000);
            c.setRequestProperty("User-Agent", "OpenHouse/" + openhouse.Version.VERSION);
            int code = c.getResponseCode();
            Boolean result = code == 200 ? Boolean.TRUE : code == 404 ? Boolean.FALSE : null;
            if (code == 200) {
                String body;
                try (java.io.InputStream in = c.getInputStream()) {
                    body = new String(in.readAllBytes(), StandardCharsets.UTF_8);
                }
                java.util.regex.Matcher m = java.util.regex.Pattern.compile("\"id\"\\s*:\\s*\"([0-9a-fA-F]{32})\"").matcher(body);
                if (m.find()) {
                    String h = m.group(1).toLowerCase(java.util.Locale.ROOT);
                    ACCOUNT_IDS.put(key, h.substring(0, 8) + "-" + h.substring(8, 12) + "-" + h.substring(12, 16) + "-" + h.substring(16, 20) + "-" + h.substring(20));
                }
            }
            if (result != null) ACCOUNTS.put(key, result);
            else LOG.info("Mojang's name lookup answered {} for {} - keeping the account check", code, name);
            return result;
        } catch (Exception e) {
            LOG.info("couldn't ask Mojang whether {} is an account ({}) - keeping the account check", name, e.toString());
            return null;
        }
    }

    public static boolean playedHere(String name) {
        String id = ACCOUNT_IDS.get(name.toLowerCase(java.util.Locale.ROOT));
        File dir = playersDir();
        if (id == null || dir == null) return true;
        return new File(dir, id + ".dat").exists() || new File(dir, name + ".dat").exists();
    }

    private static File playersDir() {
        try {
            MinecraftServer server = MinecraftServer.getInstance();
            Object st = server == null || server.getDimensionWorld(0) == null ? null : server.getDimensionWorld(0).getLevelStorage();
            for (Class<?> k = st == null ? null : st.getClass(); k != null; k = k.getSuperclass()) {
                try {
                    java.lang.reflect.Field f = k.getDeclaredField("playersDirectory");
                    f.setAccessible(true);
                    Object v = f.get(st);
                    return v instanceof File ? (File) v : null;
                } catch (NoSuchFieldException ignored) { }
            }
        } catch (Exception e) {
            LOG.info("couldn't find the world's players folder ({})", e.toString());
        }
        return null;
    }

    private volatile String staged;
    private void updateInBackground() {
        openhouse.Update.state_dir = dataDir;
        Thread t = new Thread(() -> {
            try { server_look(); } catch (Exception e) { LOG.info("couldn't check for an OpenHouse update: {}", e.toString()); }
        }, "openhouse update check");
        t.setDaemon(true);
        t.start();
        openhouse.Update.watch("openhouse update watch", () -> { String v = staged; return v != null ? v : openhouse.Version.VERSION; },
                this::server_look, e -> LOG.info("couldn't check for an OpenHouse update: {}", e));
    }

    private synchronized void server_look() throws Exception {
        String mine = FabricLoader.getInstance().getModContainer("openhouse")
                .map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse("");
        File self = Rtc.self();
        if (!self.isFile()) return;
        for (openhouse.Update.Release r : openhouse.Update.mod_all(openhouse.Update.gameVersion(mine))) {
            String v = staged;
            if (v != null && openhouse.Version.compare(r.version, v) <= 0) return;
            File jar = openhouse.Update.download(r, new File(dataDir, "update"), null);
            String why = openhouse.mod.UpdateBeforeLoad.fits(jar);
            if (why != null) { LOG.info("OpenHouse {} isn't for this BTA ({}): looking at the one before it", r.version, why); jar.delete(); continue; }

            Process old = swap;
            if (old != null && old.isAlive()) { old.destroy(); old.waitFor(5, java.util.concurrent.TimeUnit.SECONDS); }
            staged = null;
            swap = openhouse.Update.startSwap(self, jar, dataDir, java.util.Collections.singletonList(self.getParentFile().getAbsolutePath()),
                    java.util.Collections.<String>emptyList(), new File(System.getProperty("user.dir")));
            staged = r.version;
            LOG.info("OpenHouse {} is out (this server has {}) and downloaded: it goes in when this server stops, so restart the server to use it. "
                    + "If it isn't in after a restart, replace {} with {} yourself.", r.version, openhouse.Version.VERSION, self.getName(), jar.getPath());
            return;
        }
    }

    public static volatile boolean updateRequested;
    static final int EMPTY_CHECKS = Integer.getInteger("openhouse.openhost.emptyChecks", 6);
    private volatile String oh_staged;

    private void watch_openhost(MinecraftServer server) {
        openhouse.Update.state_dir = dataDir;
        openhouse.Update.watch("openhost update watch", () -> { String v = oh_staged; return v != null ? v : openhouse.Version.VERSION; },
                this::openhost_look, e -> LOG.info("couldn't check for a newer OpenHost: {}", e));
        Thread t = new Thread(() -> {
            int empty = 0;
            try {
                while (!updateRequested) {
                    Thread.sleep(10_000);
                    if (oh_staged == null) { empty = 0; continue; }
                    int on;
                    try { on = server.playerList.playerEntities.size(); } catch (RuntimeException e) { continue; }

                    empty = on == 0 && players() == 0 ? empty + 1 : 0;
                    if (empty < EMPTY_CHECKS) continue;
                    LOG.info("OpenHost {} is ready and nobody's on: restarting onto it", oh_staged);
                    updateRequested = true;
                    server.initiateShutdown();
                }
            } catch (InterruptedException ignored) { }
        }, "openhost update restart");
        t.setDaemon(true);
        t.start();
    }

    private synchronized void openhost_look() throws Exception {
        openhouse.Update.Release r = openhouse.Update.openhost_newest();
        if (r == null) return;
        String v = oh_staged;
        if (v != null && openhouse.Version.compare(r.version, v) <= 0) return;
        File dir = new File(dataDir, "update");
        File jar = openhouse.Update.download(r, dir, null);
        File keep = new File(dir, "OpenHost-" + r.version + ".jar");
        java.nio.file.Files.move(jar.toPath(), keep.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        openhouse.mod.OpenHost.write_next(dataDir, r.version, keep, r.sha256);
        oh_staged = r.version;
        LOG.info("OpenHost {} is out (this is {}): downloaded, the server restarts onto it once nobody's on", r.version, openhouse.Version.VERSION);
    }

    static String escapeValue(String v) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < v.length(); i++) {
            char c = v.charAt(i);
            if (c == '\\') b.append("\\\\");
            else if (c == '\n') b.append("\\n");
            else if (c == '\r') b.append("\\r");
            else if (c == ' ' && i == 0) b.append("\\ ");
            else b.append(c);
        }
        return b.toString();
    }

    static final long RECENT = 30 * 60_000L;
    private volatile Thread live_beat;
    static File world_live_file() { File wf = world_code_file(); return wf == null ? null : new File(wf.getPath() + ".live"); }
    void world_live(String c, String t) {
        File f = world_live_file();
        if (f == null || Rtc.isPicked(c)) return;
        write_live(f, c, t);
        if (live_beat != null) return;
        Thread th = new Thread(() -> {
            try {
                while (true) {
                    Thread.sleep(60_000L);
                    String lc = liveCode;
                    if (host != null && lc != null && lc.equals(code) && !Rtc.isPicked(lc)) write_live(f, lc, token);
                }
            } catch (InterruptedException ignored) { }
        }, "openhouse room seen");
        th.setDaemon(true);
        live_beat = th;
        th.start();
    }
    static void write_live(File f, String c, String t) {
        Properties p = new Properties();
        p.setProperty("code", c);
        p.setProperty("token", t == null ? "" : t);
        p.setProperty("at", Long.toString(System.currentTimeMillis()));
        try (java.io.FileOutputStream out = new java.io.FileOutputStream(f)) { p.store(out, "OpenHouse: this world's last room code, reused if it's opened again soon"); }
        catch (Exception ignored) { }
    }

    static String[] world_last() {
        File f = world_live_file();
        if (f == null || !f.isFile()) return null;
        Properties p = new Properties();
        try (InputStreamReader in = new InputStreamReader(new FileInputStream(f), StandardCharsets.UTF_8)) { p.load(in); } catch (Exception e) { return null; }
        String c = Rtc.normalizeCode(p.getProperty("code", ""));
        long at;
        try { at = Long.parseLong(p.getProperty("at", "0").trim()); } catch (NumberFormatException e) { return null; }
        long age = System.currentTimeMillis() - at;
        if (c == null || Rtc.isPicked(c) || age < 0 || age > RECENT) return null;
        return new String[] { c, p.getProperty("token", "") };
    }

    static File world_code_file() {
        String f = System.getProperty("openhouse.worldCodeFile");
        return f == null || f.isEmpty() ? null : new File(f);
    }

    synchronized void save() {
        File wf = world_code_file();
        if (wf != null) {
            try (Writer w = new OutputStreamWriter(new java.io.FileOutputStream(wf), StandardCharsets.UTF_8)) {
                w.write("# OpenHouse: this world's own room code when it's opened to friends (pause menu > Room Code, or /oh set).\n"
                        + "code=" + (Rtc.isPicked(code) ? code : "") + "\n"
                        + "token=" + (Rtc.isPicked(code) ? token : "") + "\n");
            } catch (Exception e) {
                LOG.warn("can't write {}: {}", wf, e.toString());
            }
        }
        file.getParentFile().mkdirs();
        try (Writer w = new OutputStreamWriter(new java.io.FileOutputStream(file), StandardCharsets.UTF_8)) {
            w.write("# OpenHouse: players join this server by room code (Multiplayer > Room Code with the\n"
                    + "# mod, or the OpenHouse helper), no port forwarding.\n"
                    + "# In game / console: /oh, and for ops /oh new, /oh set <CODE>, /oh on|off\n"
                    + "\n"
                    + "# true or false\n"
                    + "enabled=" + enabled + "\n"
                    + "\n"
                    + "# The room code players type to join: a name of your own, 6-16 letters/digits\n"
                    + "# (another server already using it? the console says so, pick another). Empty = a\n"
                    + "# new random one (like XQZ273) every time the server starts.\n"
                    + "code=" + (Rtc.isPicked(code) && wf == null ? code : "") + "\n"
                    + "\n"
                    + "# Where room players are sent. Empty = this server (its server-ip / server-port).\n"
                    + "address=" + address + "\n"
                    + "\n"
                    + "# Offer this server's mods to players who join by code, so they play with the same\n"
                    + "# mods (they're asked first). true or false\n"
                    + "shareMods=" + shareMods + "\n"
                    + "\n"
                    + "# Folders of a mod's own beside this server that players may add to, so everyone\n"
                    + "# can use what anyone brought, BTEmu's game cartridges for instance. Folder\n"
                    + "# names separated by commas, or off for none.\n"
                    + openhouse.ShareFolders.SETTING + "=" + shareFolders + "\n"
                    + "\n"
                    + "# Download newer OpenHouse versions by itself; they go in when the server stops.\n"
                    + "# true or false\n"
                    + "autoUpdate=" + autoUpdate + "\n"
                    + "\n"
                    + "# Seasons stay where they are while nobody is on (the day clock waits too). Same switch\n"
                    + "# as the gamerule pauseSeasonsWhenEmpty: change either one, the other follows. true or false\n"
                    + "pauseSeasonsWhenEmpty=" + pauseSeasons + "\n"
                    + "\n"
                    + "# Day and night stay where they are while nobody is on. Same switch as the gamerule\n"
                    + "# pauseDaylightWhenEmpty: change either one, the other follows. Seasons follow the same clock, so either\n"
                    + "# setting on holds both. true or false\n"
                    + "pauseDaylightWhenEmpty=" + pauseDaylight + "\n"
                    + "\n"
                    + "# A password players need to join (OpenHouse asks them once and remembers it). Empty = none.\n"
                    + "# Change it any time with /oh password <new> or /oh password off. Players already on stay.\n"
                    + "password=" + escapeValue(password) + "\n"
                    + "\n"
                    + "# Only let in the players listed below (and ops). true or false. /oh whitelist on|off|add|remove\n"
                    + "whitelist=" + whitelist + "\n"
                    + "# Player names, separated by commas.\n"
                    + "whitelistPlayers=" + String.join(", ", whitelisted()) + "\n"
                    + "\n"
                    + "# On the public rooms list: anybody with OpenHouse sees this server's room code there and can\n"
                    + "# join (a password or the whitelist still decides who gets in). true or false. /oh public on|off\n"
                    + "public=" + (pub && !LAN) + "\n"
                    + "\n"
                    + "# Keeps your code registered to this server between restarts. Don't share it; empty it to\n"
                    + "# start fresh.\n"
                    + "token=" + (Rtc.isPicked(code) && wf == null ? token : "") + "\n");
        } catch (Exception e) {
            LOG.warn("can't write {}: {}", file, e.toString());
        }
    }
}
