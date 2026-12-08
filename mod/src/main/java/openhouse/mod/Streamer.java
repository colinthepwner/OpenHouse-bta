package openhouse.mod;

import java.util.Locale;

public final class Streamer {
    private Streamer() { }

    public static final long REVEAL_MS = 1000;

    static final String[][] APPS = {
        { "obs64", "OBS" }, { "obs32", "OBS" }, { "obs", "OBS" }, { "obs-studio", "OBS" },
        { "streamlabs obs", "Streamlabs" }, { "streamlabs desktop", "Streamlabs" }, { "slobs", "Streamlabs" },
        { "xsplit.core", "XSplit" }, { "xsplit.broadcaster", "XSplit" }, { "xsplitbroadcaster", "XSplit" },
        { "twitchstudio", "Twitch Studio" }, { "twitch studio", "Twitch Studio" },
        { "prismlivestudio", "PRISM Live Studio" }, { "vmix64", "vMix" }, { "vmix", "vMix" }, { "wirecast", "Wirecast" },
        { "bdcam", "Bandicam" }, { "bandicam", "Bandicam" }, { "fraps", "Fraps" },
        { "medal", "Medal" }, { "camtasiarecorder", "Camtasia" }, { "loom", "Loom" },
        { "screenrec", "ScreenRec" }, { "evcapture", "EV Capture" }, { "meld studio", "Meld Studio" }, { "meldstudio", "Meld Studio" },
        { "tiktok live studio", "TikTok LIVE Studio" }, { "livestudio", "TikTok LIVE Studio" }, { "kick studio", "Kick Studio" },
    };

    private static volatile String mode = OpenHouseMod.setting("streamer", "auto");
    private static volatile String found;
    private static boolean was_on;
    private static Thread watch;

    public static String mode() { return mode; }
    public static String found() { return found; }

    public static void set_mode(String m) {
        mode = m;
        OpenHouseMod.put_setting("streamer", m);
    }

    public static boolean on() {
        start_watch();
        return mode.equals("on") || (mode.equals("auto") && found != null);
    }

    public static void tick() {
        boolean on = on();
        if (on && !was_on && OpenHouseDiscord.shareCode) {
            OpenHouseDiscord.shareCode = false;
            try { if (LocalServer.hosting()) PublicRooms.host_set(net.minecraft.client.Minecraft.getMinecraft(), false); } catch (Throwable ignored) { }
            OpenHouseMod.LOG.info("streamer mode on{}: the room's friends only now (off the public rooms list, no code on Discord)", found != null ? " (" + found + " is running)" : "");
        }
        was_on = on;
    }

    public static String hide(String code) {
        if (code == null) return null;
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < code.length(); i++) b.append('*');
        return b.toString();
    }

    public static String hide_codes(String t) {
        if (t == null || !on()) return null;
        String was = t;
        LocalServer ls = LocalServer.current();
        for (String c : new String[] { ls == null ? null : ls.code, OpenHouseMod.joinedRoom(), openhouse.mod.voice.Voice.server_code() })
            if (c != null && c.length() >= 4) t = t.replace(c, hide(c));
        return t.equals(was) ? null : t;
    }

    public static String shown(String code, boolean revealed) { return code == null || revealed || !on() ? code : hide(code); }

    private static final java.util.Map<Integer, Long> since = new java.util.HashMap<>();
    public static boolean revealed(int id, boolean hovered) {
        if (!hovered) { since.remove(id); return false; }
        long now = System.currentTimeMillis();
        Long t = since.putIfAbsent(id, now);
        return now - (t == null ? now : t) >= REVEAL_MS;
    }

    private static synchronized void start_watch() {
        if (watch != null) return;
        watch = new Thread(() -> {
            while (true) {
                try {
                    if (mode.equals("auto")) {
                        String f = scan();
                        if (f != null && found == null) OpenHouseMod.LOG.info("{} is running: streamer mode on (Options > Player > Streamer Mode)", f);
                        found = f;
                    }
                    Thread.sleep(10000);
                } catch (InterruptedException e) { return; }
                catch (Throwable ignored) { }
            }
        }, "openhouse streamer watch");
        watch.setDaemon(true);
        watch.setPriority(Thread.MIN_PRIORITY);
        watch.start();
    }

    static String scan() {
        return ProcessHandle.allProcesses().map(p -> p.info().command().orElse(""))
                .map(c -> { String n = c.replace('\\', '/'); n = n.substring(n.lastIndexOf('/') + 1).toLowerCase(Locale.ROOT); return n.endsWith(".exe") ? n.substring(0, n.length() - 4) : n; })
                .map(Streamer::app).filter(a -> a != null).findFirst().orElse(null);
    }

    static String app(String n) {
        for (String[] a : APPS) if (n.equals(a[0])) return a[1];
        return null;
    }
}
