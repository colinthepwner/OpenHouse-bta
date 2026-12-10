package openhouse;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;

public final class Host {
    public interface Saver { void save(String code, String token); }

    private final File dataDir;
    private final String target;
    private final Consumer<String> log;
    private final Saver saver;
    private final String token;
    private final File shareManifest;
    private volatile String code;
    private volatile Process child;

    private volatile OutputStream to_child;
    private volatile String pub;
    private volatile boolean stopping;

    public volatile int players;

    public volatile Consumer<String> onTaken;

    public volatile Consumer<String> onWarn, onTell;

    public volatile Consumer<String> onFail;
    public volatile String failed;
    private boolean takenSaid;

    public static final java.util.Map<Integer, int[]> NET = new java.util.concurrent.ConcurrentHashMap<>();

    public static final java.util.Set<Integer> WEB_PORTS = java.util.Collections.newSetFromMap(new java.util.concurrent.ConcurrentHashMap<>());

    public Host(File dataDir, String code, String token, String target, Consumer<String> log, Saver saver) {
        this(dataDir, code, token, target, null, log, saver);
    }

    public Host(File dataDir, String code, String token, String target, File shareManifest, Consumer<String> log, Saver saver) {
        this.shareManifest = shareManifest;
        this.dataDir = dataDir;
        this.code = code == null ? "" : code;
        this.token = token == null || token.isEmpty() ? Long.toString(new java.security.SecureRandom().nextLong() & Long.MAX_VALUE, 36) : token;
        this.target = target;
        this.log = log;
        this.saver = saver;
    }

    private String pool = "";

    public Host pool(java.io.File serverFolder, String setting) {
        pool = serverFolder == null ? "" : serverFolder.getAbsolutePath() + "\t" + (setting == null ? "" : setting);
        return this;
    }

    private String bridge_info = "";

    public Host bridge_info(java.io.File f) {
        bridge_info = f == null ? "" : f.getAbsolutePath();
        return this;
    }

    public Host bridge_off() {
        bridge_info = "off";
        return this;
    }

    public void lobby(String json) {
        pub = json;
        lobby_say();
    }
    private void lobby_say() {
        OutputStream o = to_child;
        String j = pub;
        if (o == null) return;
        try {
            synchronized (o) { o.write(("PUB " + (j == null ? "-" : j.replace('\n', ' ')) + "\n").getBytes(StandardCharsets.UTF_8)); o.flush(); }
        } catch (IOException ignored) { }
    }

    public void start() {
        Thread t = new Thread(this::run, "openhouse host");
        t.setDaemon(true);
        t.start();
    }

    public void stop() {
        stopping = true;
        Process p = child;
        if (p != null) p.destroy();
    }

    private void run() {
        try {
            List<File> libs = Rtc.libraries(new File(dataDir, "lib"), log);
            File self = Rtc.self();
            long backoff = 2000;
            while (!stopping) {
                long started = System.currentTimeMillis();
                Process p = Rtc.start(self, libs, "openhouse.rtc.HostMain",
                        Arrays.asList(code, target, token, shareManifest == null ? "" : shareManifest.getAbsolutePath(), pool, bridge_info));
                child = p;
                OutputStream keep = p.getOutputStream();
                to_child = keep;
                if (pub != null) lobby_say();
                BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream(), StandardCharsets.UTF_8));
                String line;
                String noLib = null;
                String said = null;
                while ((line = r.readLine()) != null) {
                    if (line.startsWith(Rtc.NO_LIB)) {
                        noLib = line.substring(Rtc.NO_LIB.length());
                    } else if (line.startsWith("ROOM ")) {
                        String c = line.substring(5).trim();
                        if (!c.equals(code)) code = c;
                        takenSaid = false;
                        saver.save(c, token);
                        if (!c.equals(said)) log.accept("Room code: " + c + "   (players: Multiplayer > Room Code, or the OpenHouse helper)");
                        said = c;
                    } else if (line.startsWith("TAKEN ")) {
                        String c = line.substring(6).trim();
                        Consumer<String> t = onTaken;
                        if (t != null) t.accept(c);
                        else if (!takenSaid) { takenSaid = true; log.accept("room code " + c + " is in use by another server, waiting for it to come free"); }
                    } else if (line.startsWith("PLAYERS ")) {
                        players = Integer.parseInt(line.substring(8).trim());
                        log.accept(players + (players == 1 ? " player" : " players") + " connected by room code");
                    } else if (line.startsWith("WARN ")) {
                        Consumer<String> w = onWarn;
                        (w != null ? w : log).accept(line.substring(5));
                    } else if (line.startsWith("NEWER ")) {
                        Update.heard(line.substring(6).trim());
                    } else if (line.startsWith("TELL ")) {
                        Consumer<String> t = onTell;
                        (t != null ? t : log).accept(line.substring(5));
                    } else if (line.startsWith("WEB ")) {
                        try {
                            if (WEB_PORTS.size() > 64) WEB_PORTS.clear();
                            WEB_PORTS.add(Integer.parseInt(line.substring(4).trim()));
                        } catch (NumberFormatException ignored) { }
                    } else if (line.startsWith("NET ")) {
                        String[] f = line.split(" ");
                        try {
                            int port = Integer.parseInt(f[1]);
                            if (f.length < 4) NET.remove(port);
                            else { if (NET.size() > 256) NET.clear(); NET.put(port, new int[] { Integer.parseInt(f[2]), "relay".equals(f[3]) ? 1 : 0 }); }
                        } catch (RuntimeException ignored) { }
                    } else if (line.startsWith("LOG ")) {
                        log.accept(line.substring(4));
                    } else if (!line.trim().isEmpty()) {
                        log.accept(line);
                    }
                }
                to_child = null;
                try { keep.close(); } catch (IOException ignored) { }
                int exit = p.waitFor();
                child = null;
                players = 0;
                NET.clear();
                if (stopping) break;
                if (noLib != null) {

                    String msg = Rtc.noLibAdvice(noLib);
                    failed = msg;
                    log.accept("room codes are off: " + noLib);
                    Consumer<String> f = onFail;
                    if (f != null) f.accept(msg);
                    break;
                }

                backoff = System.currentTimeMillis() - started > 60000 ? 2000 : Math.min(backoff * 2, 60000);
                log.accept("room process ended (exit " + exit + "), restarting in " + backoff / 1000 + " s");
                Thread.sleep(backoff);
            }
        } catch (Exception e) {
            log.accept("room codes are off: " + (e.getMessage() == null ? e.toString() : e.getMessage()));
        }
    }
}
