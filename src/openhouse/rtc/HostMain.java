package openhouse.rtc;

import dev.onvoid.webrtc.CreateSessionDescriptionObserver;
import dev.onvoid.webrtc.PeerConnectionFactory;
import dev.onvoid.webrtc.PeerConnectionObserver;
import dev.onvoid.webrtc.RTCAnswerOptions;
import dev.onvoid.webrtc.RTCConfiguration;
import dev.onvoid.webrtc.RTCDataChannel;
import dev.onvoid.webrtc.RTCDataChannelBuffer;
import dev.onvoid.webrtc.RTCDataChannelInit;
import dev.onvoid.webrtc.RTCStatsType;
import dev.onvoid.webrtc.RTCStats;
import dev.onvoid.webrtc.RTCDataChannelObserver;
import dev.onvoid.webrtc.RTCDataChannelState;
import dev.onvoid.webrtc.RTCIceCandidate;
import dev.onvoid.webrtc.RTCIceGatheringState;
import dev.onvoid.webrtc.RTCIceServer;
import dev.onvoid.webrtc.RTCPeerConnection;
import dev.onvoid.webrtc.RTCPeerConnectionState;
import dev.onvoid.webrtc.RTCSdpType;
import dev.onvoid.webrtc.RTCSessionDescription;
import dev.onvoid.webrtc.SetSessionDescriptionObserver;
import dev.onvoid.webrtc.media.audio.HeadlessAudioDeviceModule;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.ByteBuffer;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.LinkedBlockingQueue;
import openhouse.Json;
import openhouse.WsClient;

public final class HostMain {
    static final String PREFIX = openhouse.Rtc.PREFIX;
    static final String ALPHABET = openhouse.Rtc.ALPHABET;

    static final long MAX_BUFFERED = 4L << 20;

    static final long GAME_BUFFERED = 64L << 10;

    static final long OPEN_TIMEOUT_MS = 45000;

    static final int MAX_PEERS = 48, MAX_PEERS_PER_SRC = 4, OFFERS_PER_MIN_SRC = 12, OFFERS_PER_MIN = 90;
    static final long QUEUE_GAME = 4L << 20, QUEUE_MODS = 12L << 20, QUEUE_ALL = 40L << 20;
    static final long ROOM_UPLOADS_PER_DAY = 1L << 30;
    static final java.util.concurrent.atomic.AtomicLong queued_all = new java.util.concurrent.atomic.AtomicLong();
    static final Map<String, long[]> offers_by = new ConcurrentHashMap<>();
    static long offers_min, offers_cnt;

    static synchronized boolean offerOk(String src) {
        long min = System.currentTimeMillis() / 60000;
        if (offers_min != min) { offers_min = min; offers_cnt = 0; offers_by.clear(); }
        if (++offers_cnt > OFFERS_PER_MIN) return false;
        long[] c = offers_by.computeIfAbsent(src, k -> new long[1]);
        if (++c[0] > OFFERS_PER_MIN_SRC) return false;
        if (peers.size() >= MAX_PEERS) return false;
        int mine = 0;
        for (Peer p : peers.values()) if (p.remote.equals(src) && !p.closed) mine++;
        return mine < MAX_PEERS_PER_SRC;
    }

    static long uploads_day, uploads_taken;
    static synchronized long uploadsLeft() {
        long day = System.currentTimeMillis() / 86400000L;
        if (day != uploads_day) { uploads_day = day; uploads_taken = 0; }
        return ROOM_UPLOADS_PER_DAY - uploads_taken;
    }
    static synchronized void uploaded(long n) { uploadsLeft(); uploads_taken += n; }

    static final class ByteQ extends LinkedBlockingQueue<byte[]> {
        final java.util.concurrent.atomic.AtomicLong n = new java.util.concurrent.atomic.AtomicLong();
        boolean put_capped(byte[] b, long cap) {
            if (n.get() + b.length > cap || queued_all.get() + b.length > QUEUE_ALL) return false;
            n.addAndGet(b.length);
            queued_all.addAndGet(b.length);
            return super.offer(b);
        }
        byte[] gone(byte[] b) {
            if (b != null && b.length > 0 && n.getAndAdd(-b.length) >= b.length) queued_all.addAndGet(-b.length);
            if (n.get() < 0) n.set(0);
            return b;
        }

        void release() { long left = n.getAndSet(0); if (left > 0) queued_all.addAndGet(-left); }
        @Override public byte[] take() throws InterruptedException { return gone(super.take()); }
        @Override public byte[] poll() { return gone(super.poll()); }
        @Override public byte[] poll(long t, java.util.concurrent.TimeUnit u) throws InterruptedException { return gone(super.poll(t, u)); }
        @Override public void clear() { byte[] b; while ((b = poll()) != null) { } }
    }

    static final String JOINER_PREFIX = "bta-join-";

    static volatile String code;
    static String targetHost;
    static int targetPort;
    static PeerConnectionFactory factory;
    static final WsClient[] sigs = new WsClient[openhouse.Rtc.SIGNALS.length];
    static final Map<String, Peer> peers = new ConcurrentHashMap<>();
    static final SecureRandom rnd = new SecureRandom();

    static void log(String s) { synchronized (System.out) { System.out.println("LOG " + s); System.out.flush(); } }

    static final boolean DEBUG = System.getenv("OPENHOUSE_DEBUG") != null;
    static void debug(String s) { if (DEBUG) log(String.format("%tT.%<tL %s", System.currentTimeMillis(), s)); }

    static volatile java.io.File poolRoot;
    static volatile java.util.List<String> poolFolders = java.util.Collections.emptyList();

    static volatile String shareJson;
    static final Map<String, java.io.File> shareFiles = new ConcurrentHashMap<>();
    static final String MODS_LABEL = "openhouse-mods";

    static final String ASSIST_LABEL = "openhouse-assist";

    static volatile openhouse.bridge.Bridge.HostInfo bridge_info;
    static volatile int server_proto;
    static volatile boolean bridge_off;

    static openhouse.bridge.Bridge.HostInfo read_info(java.io.File f) {
        try {
            return openhouse.bridge.Bridge.HostInfo.parse(java.nio.file.Files.readAllLines(f.toPath(), java.nio.charset.StandardCharsets.UTF_8));
        } catch (Exception e) {
            log("can't read " + f + ": " + e);
            return null;
        }
    }

    static int server_proto() {
        int p = server_proto;
        if (p != 0) return p;
        p = openhouse.bridge.Bridge.probe(targetHost, targetPort, 3000);
        if (p != 0) { server_proto = p; debug("the server is BTA " + openhouse.bridge.Bridge.name(p)); }
        return p;
    }

    static volatile int share_mods;
    static void loadShare(java.io.File manifest) {
        try {
            String text = new String(java.nio.file.Files.readAllBytes(manifest.toPath()), java.nio.charset.StandardCharsets.UTF_8);
            Map<String, Object> root = Json.obj(Json.parse(text));
            Map<String, Object> paths = root == null ? null : Json.obj(root.remove("paths"));
            if (paths != null) for (Map.Entry<String, Object> e : paths.entrySet()) shareFiles.put(e.getKey(), new java.io.File(String.valueOf(e.getValue())));

            root.put("openhouse", openhouse.Version.VERSION);
            root.put("ohp", openhouse.Version.PROTOCOL);

            int cnt = 0;
            Object ml = root.get("mods");
            if (ml instanceof java.util.List) for (Object o : (java.util.List<?>) ml) {
                Map<String, Object> e = Json.obj(o);
                String id = e == null ? null : Json.str(e.get("id"));
                if (id != null && !id.equals("openhouse") && !id.startsWith("openhouse:")) cnt++;
            }
            share_mods = cnt;
            shareJson = Json.write(root);
            log("sharing " + shareFiles.size() + " mod files with joiners");
        } catch (Exception e) {
            log("can't read the shared mod list " + manifest + ": " + e);
        }
    }

    public static void main(String[] args) throws Exception {
        code = args.length > 0 ? args[0].toUpperCase() : "";
        String target = args.length > 1 ? args[1] : "127.0.0.1:25565";
        int c = target.lastIndexOf(':');
        targetHost = c > 0 ? target.substring(0, c) : target;
        targetPort = c > 0 ? Integer.parseInt(target.substring(c + 1)) : 25565;
        if (!validCode(code)) code = newCode();

        String token = args.length > 2 && !args[2].isEmpty() ? args[2] : Long.toString(rnd.nextLong() & Long.MAX_VALUE, 36);

        if (args.length > 3 && !args[3].isEmpty()) loadShare(new java.io.File(args[3]));

        if (args.length > 4 && !args[4].isEmpty()) {
            String[] pool = args[4].split("\t");
            java.util.List<String> fs = openhouse.ShareFolders.folders(pool.length > 1 ? pool[1] : null);
            if (!pool[0].isEmpty() && !fs.isEmpty()) {
                poolRoot = new java.io.File(pool[0]);
                poolFolders = fs;
                log("players may add to this server's " + String.join(", ", fs) + " folder" + (fs.size() == 1 ? "" : "s"));
            }
        }

        if (args.length > 5 && args[5].equals("off")) { bridge_off = true; log("players on other BTA versions: off (version-bridge=off)"); }
        else if (args.length > 5 && !args[5].isEmpty()) bridge_info = read_info(new java.io.File(args[5]));

        Thread watch = new Thread(() -> {

            try {
                java.io.BufferedReader in = new java.io.BufferedReader(new java.io.InputStreamReader(System.in, java.nio.charset.StandardCharsets.UTF_8));
                String l;
                while ((l = in.readLine()) != null) {
                    if (!l.startsWith("PUB ")) continue;
                    String j = l.substring(4).trim();
                    lobby_json = j.startsWith("{") ? j : null;
                }
            } catch (IOException ignored) { }
            for (Peer p : new ArrayList<>(peers.values())) {
                try { RTCDataChannel ch = p.dc; if (ch != null) ch.close(); } catch (Throwable ignored) { }
            }
            try { Thread.sleep(400); } catch (InterruptedException ignored) { }
            System.exit(0);
        }, "parent watch");
        watch.setDaemon(true);
        watch.start();

        try {
            factory = new PeerConnectionFactory(new HeadlessAudioDeviceModule());
            Ice.keep_fresh(HostMain::log);
        } catch (Throwable e) {
            System.out.println(openhouse.Rtc.NO_LIB + openhouse.Rtc.why(e));
            System.out.flush();
            System.exit(3);
        }

        Thread lb = new Thread(() -> lobby_loop(token), "openhouse public list");
        lb.setDaemon(true);
        lb.start();

        for (int k = 1; k < openhouse.Rtc.SIGNALS.length; k++) {
            final int kk = k;
            Thread t = new Thread(() -> sig_loop(kk, token), "openhouse signal " + k);
            t.setDaemon(true);
            t.start();
        }
        sig_loop(0, token);
    }

    static void sig_loop(int k, String token) {
        String name = openhouse.Rtc.SIGNAL_NAMES[k];
        int taken = 0, down = 0;
        while (true) {
            final Object done = new Object();
            final String[] why = { null };
            final boolean[] idTaken = { false };
            final String mine = code;
            try {
                WsClient s = WsClient.connect(openhouse.Rtc.SIGNALS[k] + "&id=" + PREFIX + mine + "&token=" + token + "&version=1.5.4", new WsClient.Listener() {
                    public void onText(String text) {
                        debug(k + " in  " + (text.length() > 200 ? text.substring(0, 200) + "..." : text));
                        Map<String, Object> m = Json.obj(Json.parse(text));
                        if (m == null) return;
                        String type = Json.str(m.get("type"));
                        if ("ID-TAKEN".equals(type)) idTaken[0] = true;
                        onSignal(k, m);
                    }
                    public void onClosed(String w) { synchronized (done) { why[0] = w; done.notifyAll(); } }
                });
                sigs[k] = s;
                long[] beats = { System.currentTimeMillis(), System.currentTimeMillis() };
                if (down > 0) log("reached the " + name + " again");
                down = 0;

                synchronized (done) {
                    while (why[0] == null && mine.equals(code)) {
                        done.wait(5000);
                        if (why[0] == null) {
                            try { openhouse.Rtc.beat(k, s, beats); } catch (IOException e) { break; }
                        }
                    }
                }
                sigs[k] = null;
                s.close();
            } catch (Exception e) {
                sigs[k] = null;

                if (down++ == 0) log("can't reach the " + name + " (" + e.getMessage() + "), trying again shortly");
            }
            if (idTaken[0]) {

                synchronized (System.out) { System.out.println("TAKEN " + mine); System.out.flush(); }
                if (!openhouse.Rtc.isPicked(mine) && ++taken >= 4) {
                    synchronized (HostMain.class) { if (mine.equals(code)) { code = openhouse.RoomCodes.reroll(code); log("code was taken, using a new one"); } }
                    taken = 0;
                }
            } else taken = 0;
            try { Thread.sleep(idTaken[0] ? 15000 : down > 20 ? 300000 : down > 3 ? 30000 : down > 0 ? 5000 : mine.equals(code) ? 5000 : 200); }
            catch (InterruptedException e) { return; }
        }
    }

    static volatile String lobby_json;

    static final java.util.concurrent.ConcurrentLinkedDeque<Long> DROPS = new java.util.concurrent.ConcurrentLinkedDeque<>();
    static int drops() {
        long cut = System.currentTimeMillis() - 1800000L;
        Long f;
        while ((f = DROPS.peekFirst()) != null && f < cut) DROPS.pollFirst();
        return DROPS.size();
    }

    static long knock_sec;
    static int knocks;

    static void lobby_answer(WsClient s, Map<String, Object> m) {
        String j = lobby_json, src = Json.str(m.get("src"));
        Map<String, Object> p = Json.obj(m.get("payload"));
        if (s == null || j == null || src == null || p == null || !openhouse.Lobby.TAG.equals(Json.str(p.get("oh")))) return;
        String t = Json.str(p.get("t"));
        if (t == null || t.length() > 40) return;
        long sec = System.currentTimeMillis() / 1000;
        if (sec != knock_sec) { knock_sec = sec; knocks = 0; }
        if (++knocks > 40) return;
        Map<String, Object> room;
        try { room = Json.obj(Json.parse(j)); } catch (RuntimeException e) { return; }
        if (room == null) return;
        room.put("code", code);
        room.put("drops", drops());
        room.put("mods", share_mods);
        if (!(room.get("game") instanceof String) && server_proto != 0) room.put("game", openhouse.bridge.Bridge.name(server_proto));
        try { s.send(Json.write(Json.map("type", "ANSWER", "dst", src, "payload", Json.map("oh", openhouse.Lobby.TAG, "t", t, "room", room)))); }
        catch (IOException ignored) { }
    }

    static void lobby_loop(String token) {
        int slot = rnd.nextInt(openhouse.Lobby.SLOTS), tried = 0, down = 0;
        boolean full_said = false;
        while (true) {
            try {
                if (lobby_json == null) { Thread.sleep(500); continue; }

                if (server_proto == 0 && !bridge_off) { try { server_proto(); } catch (Throwable ignored) { } }
                final Object done = new Object();
                final boolean[] end = { false }, taken = { false }, open = { false };
                final WsClient[] me = { null };
                final String id = openhouse.Lobby.slot(slot);
                WsClient s = WsClient.connect(openhouse.Lobby.url() + "&id=" + id + "&token=" + token + "&version=1.5.4", new WsClient.Listener() {
                    public void onText(String text) {
                        Map<String, Object> m;
                        try { m = Json.obj(Json.parse(text)); } catch (RuntimeException e) { return; }
                        if (m == null) return;
                        String type = Json.str(m.get("type"));
                        if ("ID-TAKEN".equals(type)) taken[0] = true;
                        else if ("OPEN".equals(type)) { open[0] = true; debug("public rooms list: on it as " + id); }
                        else if ("OFFER".equals(type)) lobby_answer(me[0], m);
                    }
                    public void onClosed(String w) { synchronized (done) { end[0] = true; done.notifyAll(); } }
                });
                me[0] = s;
                down = 0;
                long[] beats = { System.currentTimeMillis(), System.currentTimeMillis() };
                synchronized (done) {
                    while (!end[0] && lobby_json != null) {
                        done.wait(1000);
                        if (!end[0]) { try { openhouse.Rtc.beat(1, s, beats); } catch (IOException e) { break; } }
                    }
                }
                s.close();
                if (open[0]) { tried = 0; full_said = false; }

                if (taken[0]) {
                    slot = (slot + 1) % openhouse.Lobby.SLOTS;
                    if (++tried >= openhouse.Lobby.SLOTS) {
                        tried = 0;
                        if (!full_said) { full_said = true; log("the public rooms list is full right now, this room joins it as soon as there's a place"); }
                        Thread.sleep(60000);
                    }
                    continue;
                }
                if (lobby_json != null) Thread.sleep(3000);
            } catch (InterruptedException e) {
                return;
            } catch (Exception e) {

                try { Thread.sleep(++down > 10 ? 120000 : 10000); } catch (InterruptedException e2) { return; }
            }
        }
    }

    static boolean validCode(String c) {
        return c != null && c.equals(openhouse.Rtc.normalizeCode(c));
    }

    static String newCode() {
        return openhouse.RoomCodes.next();
    }

    static final Map<String, Long> MISMATCH_SAID = new java.util.concurrent.ConcurrentHashMap<>();

    static String share_as(String ver) {
        Map<String, Object> root = Json.obj(Json.parse(shareJson));
        if (root == null) return shareJson;
        root.put("openhouse", ver);
        return Json.write(root);
    }

    static void mismatch(String remote, String theirs) {
        long now = System.currentTimeMillis();
        Long last = MISMATCH_SAID.put(remote == null ? "" : remote, now);
        if (last != null && now - last < 60000) return;
        String v = openhouse.Version.VERSION;
        String line = theirs == null
                ? "A player tried to join with an old OpenHouse (before 1.0.2). This server runs " + v + ", so they were asked to update."
                : openhouse.Version.compare(theirs, v) < 0
                ? "A player tried to join with OpenHouse " + openhouse.Version.base(theirs) + ", older than this server's " + v + ", so they were asked to update."
                : "A player tried to join with OpenHouse " + openhouse.Version.base(theirs) + ", newer than this server's " + v + ". Update this server to let them in.";
        synchronized (System.out) { System.out.println("WARN " + line); System.out.flush(); }
    }

    static void tell(String line) {
        synchronized (System.out) { System.out.println("TELL " + line.replace('\n', ' ')); System.out.flush(); }
    }

    static void sendSignal(int k, Map<String, Object> m) {
        WsClient s = sigs[k];
        if (s == null) return;
        String text = Json.write(m);
        debug(k + " out " + (text.length() > 200 && !text.contains("\"CANDIDATE\"") ? text.substring(0, 200) + "..." : text));
        try { s.send(text); } catch (IOException e) { log("signaling send failed: " + e.getMessage()); }
    }

    static void onSignal(int k, Map<String, Object> m) {
        String type = Json.str(m.get("type"));
        String src = Json.str(m.get("src"));
        Map<String, Object> payload = Json.obj(m.get("payload"));
        if ("OPEN".equals(type)) {
            synchronized (System.out) { System.out.println("ROOM " + code); System.out.flush(); }
        } else if ("OFFER".equals(type) && payload != null && src != null) {
            String cid = Json.str(payload.get("connectionId"));
            Map<String, Object> sdp = Json.obj(payload.get("sdp"));
            if (cid == null || sdp == null) return;
            if (!peers.containsKey(cid) && !offerOk(src)) { debug("offer from " + src + " dropped (flood caps)"); return; }

            Peer had = peers.get(cid);
            if (had != null && Boolean.TRUE.equals(payload.get("restart")) && !had.closed && had.piped) {
                log("a player's network changed, moving their connection over");
                had.remote = src;
                had.via = k;
                had.down_at = 0;
                had.offer(Json.str(sdp.get("sdp")));
                return;
            }
            Peer old = peers.remove(cid);
            if (old != null) old.close();
            Peer p = new Peer(src, cid, MODS_LABEL.equals(Json.str(payload.get("label"))), Json.str(payload.get("oh")), payload.get("ohp"));
            p.pack = Boolean.TRUE.equals(payload.get("pack"));
            p.assist = ASSIST_LABEL.equals(Json.str(payload.get("label")));
            p.pace = Boolean.TRUE.equals(payload.get("pace"));
            p.web = !src.startsWith(JOINER_PREFIX);
            p.via = k;
            peers.put(cid, p);
            p.offer(Json.str(sdp.get("sdp")));
            Thread w = new Thread(() -> {
                try { Thread.sleep(OPEN_TIMEOUT_MS); } catch (InterruptedException ignored) { }
                if (!p.piped && !p.closed) p.close();
            }, "openhouse open watchdog");
            w.setDaemon(true);
            w.start();
        } else if ("CANDIDATE".equals(type) && payload != null && Boolean.TRUE.equals(payload.get("bye"))) {

            Peer p = peers.get(Json.str(payload.get("connectionId")));
            if (p != null && p.remote.equals(src) && !p.piped) p.close();
        } else if ("CANDIDATE".equals(type) && payload != null) {
            Peer p = peers.get(Json.str(payload.get("connectionId")));
            Map<String, Object> c = Json.obj(payload.get("candidate"));
            if (p != null && c != null) {
                Object idx = c.get("sdpMLineIndex");
                p.candidate(Json.str(c.get("sdpMid")), idx instanceof Number ? ((Number) idx).intValue() : 0, Json.str(c.get("candidate")));
            }
        } else if ("LEAVE".equals(type) || "EXPIRE".equals(type)) {
            for (Peer p : new ArrayList<>(peers.values())) if (p.remote.equals(src)) p.close();
        } else if ("ERROR".equals(type)) {
            log(openhouse.Rtc.SIGNAL_NAMES[k] + " error: " + (payload != null ? payload.get("msg") : ""));
        } else if ("ID-TAKEN".equals(type)) {

            debug("room code " + code + " is still registered elsewhere");
        }
    }

    static final class Peer implements PeerConnectionObserver {
        volatile String remote;
        final String cid;
        final boolean mods;
        volatile boolean assist;
        final String theirVersion;
        volatile boolean pack;
        final Object their_proto;

        volatile boolean web;
        volatile int via;
        volatile boolean pace;
        volatile Pacer pacer;
        volatile java.util.concurrent.ScheduledFuture<?> pacing, netting;
        volatile int srv_port;
        final RTCPeerConnection pc;
        final List<RTCIceCandidate> early = new ArrayList<>();
        boolean remoteSet;
        volatile RTCDataChannel dc;
        volatile Socket tcp;
        volatile Thread upThread;
        static final long UP_LINGER_MS = 1000;
        static final long UP_DRAIN_MS = UP_LINGER_MS + 2000;
        final ByteQ toServer = new ByteQ();
        volatile boolean closed;

        Peer(String remote, String cid, boolean mods, String theirVersion, Object their_proto) {
            this.remote = remote;
            this.cid = cid;
            this.mods = mods;
            this.theirVersion = theirVersion;
            this.their_proto = their_proto;
            RTCConfiguration cfg = new RTCConfiguration();

            cfg.iceServers = Ice.servers();
            pc = factory.createPeerConnection(cfg, this);
        }

        void offer(String sdp) {
            pc.setRemoteDescription(new RTCSessionDescription(RTCSdpType.OFFER, sdp), new SetSessionDescriptionObserver() {
                public void onSuccess() {
                    synchronized (Peer.this) {
                        remoteSet = true;
                        for (RTCIceCandidate c : early) pc.addIceCandidate(c);
                        early.clear();
                    }
                    pc.createAnswer(new RTCAnswerOptions(), new CreateSessionDescriptionObserver() {
                        public void onSuccess(RTCSessionDescription answer) {
                            pc.setLocalDescription(answer, new SetSessionDescriptionObserver() {
                                public void onSuccess() {
                                    sendSignal(via, Json.map("type", "ANSWER", "dst", remote, "payload",
                                            Json.map("sdp", Json.map("type", "answer", "sdp", Hide.sdp(answer.sdp)), "type", "data", "connectionId", cid)));
                                }
                                public void onFailure(String e) { log("setLocalDescription: " + e); close(); }
                            });
                        }
                        public void onFailure(String e) { log("createAnswer: " + e); close(); }
                    });
                }
                public void onFailure(String e) { log("setRemoteDescription: " + e); close(); }
            });
        }

        void candidate(String mid, int index, String sdp) {
            if (sdp == null || sdp.isEmpty()) return;
            hide.theirs(sdp);
            RTCIceCandidate c = new RTCIceCandidate(mid, index, sdp);
            synchronized (this) {
                if (closed) return;
                if (!remoteSet) { early.add(c); return; }
            }
            try { pc.addIceCandidate(c); } catch (RuntimeException e) { debug(cid + " candidate not added: " + e); }
        }

        final Hide hide = new Hide(true, c -> sendSignal(via, Json.map("type", "CANDIDATE", "dst", remote, "payload",
                Json.map("candidate", Json.map("candidate", c.sdp, "sdpMid", c.sdpMid, "sdpMLineIndex", c.sdpMLineIndex),
                         "type", "data", "connectionId", Peer.this.cid))));
        @Override public void onIceCandidate(RTCIceCandidate c) { if (!closed) hide.mine(c); }
        @Override public void onIceGatheringChange(RTCIceGatheringState s) { if (s == RTCIceGatheringState.COMPLETE) hide.gathered(); }

        volatile long down_at;
        static final long GRACE_MS = 35000;
        @Override public void onConnectionChange(RTCPeerConnectionState s) {
            debug(cid + " connection " + s);
            if (s == RTCPeerConnectionState.CONNECTED) { down_at = 0; return; }
            if (s == RTCPeerConnectionState.CLOSED || (s == RTCPeerConnectionState.FAILED && !(piped && !mods))) { close(); return; }
            if ((s == RTCPeerConnectionState.FAILED || s == RTCPeerConnectionState.DISCONNECTED) && down_at == 0) {
                final long at = down_at = System.currentTimeMillis();
                if (piped && !mods) DROPS.add(at);
                Pacer.CLOCK.schedule(() -> {
                    if (!closed && down_at == at) { log("a player's connection didn't come back, closing it"); close(); }
                }, GRACE_MS, java.util.concurrent.TimeUnit.MILLISECONDS);
            }
        }

        @Override public void onDataChannel(RTCDataChannel channel) {
            debug(cid + " data channel arrived (" + channel.getState() + ")");
            dc = channel;
            channel.registerObserver(new RTCDataChannelObserver() {
                public void onBufferedAmountChange(long previous) { }
                public void onStateChange() {
                    RTCDataChannelState st = channel.getState();
                    if (st == RTCDataChannelState.OPEN) startPipe();
                    else if (st == RTCDataChannelState.CLOSED) close();
                }
                public void onMessage(RTCDataChannelBuffer b) {
                    if (closed) return;

                    ByteBuffer d = b.data;
                    byte[] bytes = new byte[d.remaining()];
                    d.get(bytes);

                    if (DEBUG && bytes.length > 0 && bytes[0] == (byte) 255) debug(cid + " joiner sent a disconnect packet (" + bytes.length + " bytes)");

                    if (!toServer.put_capped(bytes, mods ? QUEUE_MODS : QUEUE_GAME)) {
                        log("a player sent more than the room can hold - disconnected them");
                        new Thread(Peer.this::close, "openhouse flood close").start();
                    }
                }
            });

            if (channel.getState() == RTCDataChannelState.OPEN) startPipe();
        }

        void start_pacer() {
            try {
                RTCDataChannelInit init = new RTCDataChannelInit();
                init.ordered = false;
                init.maxRetransmits = 0;
                final RTCDataChannel ch = pc.createDataChannel(Pacer.LABEL, init);
                final Pacer p = new Pacer(b -> {
                    if (ch.getState() != RTCDataChannelState.OPEN) return false;
                    try { ch.send(new RTCDataChannelBuffer(ByteBuffer.wrap(b), true)); return true; } catch (Exception e) { return false; }
                });
                ch.registerObserver(new RTCDataChannelObserver() {
                    public void onBufferedAmountChange(long previous) { }
                    public void onStateChange() { }
                    public void onMessage(RTCDataChannelBuffer b) {
                        ByteBuffer d = b.data;
                        byte[] x = new byte[d.remaining()];
                        d.get(x);
                        p.pong(x);
                    }
                });
                p.buffered = () -> { RTCDataChannel d = dc; return d == null ? 0 : d.getBufferedAmount(); };
                pacer = p;
                pacing = Pacer.CLOCK.scheduleAtFixedRate(p::tick, Pacer.TICK_MS, Pacer.TICK_MS, java.util.concurrent.TimeUnit.MILLISECONDS);
            } catch (Throwable t) {
                debug(cid + " no pacer: " + t);
            }
        }

        void net_report() {
            if (closed || srv_port <= 0) return;
            try {
                pc.getStats(report -> {
                    try {
                        Map<String, RTCStats> all = report.getStats();
                        for (RTCStats st : all.values()) {
                            if (st.getType() != RTCStatsType.CANDIDATE_PAIR) continue;
                            Map<String, Object> a = st.getAttributes();
                            if (!"succeeded".equals(String.valueOf(a.get("state"))) || !Boolean.TRUE.equals(a.get("nominated"))) continue;
                            RTCStats lc = all.get(String.valueOf(a.get("localCandidateId")));
                            RTCStats rc = all.get(String.valueOf(a.get("remoteCandidateId")));
                            boolean relay = (lc != null && "relay".equals(String.valueOf(lc.getAttributes().get("candidateType"))))
                                    || (rc != null && "relay".equals(String.valueOf(rc.getAttributes().get("candidateType"))));
                            Object rtt = a.get("currentRoundTripTime");
                            int ms = rtt instanceof Number ? (int) Math.round(((Number) rtt).doubleValue() * 1000) : -1;
                            if (ms < 0) continue;
                            synchronized (System.out) { System.out.println("NET " + srv_port + " " + ms + " " + (relay ? "relay" : "direct")); System.out.flush(); }
                            return;
                        }
                    } catch (Throwable ignored) { }
                });
            } catch (Throwable ignored) { }
        }

        volatile boolean piped;
        synchronized void startPipe() {
            debug(cid + " channel open" + (piped ? " (already piped)" : "") + (closed ? " (already closed)" : ""));
            if (piped || closed) return;
            piped = true;
            if (pace) start_pacer();
            Runnable job = assist ? this::pipe_assist : mods ? this::serveMods : openhouse.Version.compatible(theirVersion, their_proto) ? this::pipe : this::refuse;
            Thread t = new Thread(job, assist ? "openhouse assist" : mods ? "openhouse mods" : "openhouse player");
            t.setDaemon(true);
            t.start();
        }

        void pipe_assist() {
            try {
                int port = assist_port();
                if (port <= 0) {
                    sendText("{\"ok\":false,\"error\":\"the host doesnt have the assistant add-on installed (or has it turned off)\"}\n");
                    Thread.sleep(800);
                    close();
                    return;
                }
                Socket s = new Socket();
                s.connect(new InetSocketAddress("127.0.0.1", port), 5000);
                s.setTcpNoDelay(true);
                tcp = s;
                log("assistant connected");
                Thread up = new Thread(() -> {
                    try {
                        OutputStream o = s.getOutputStream();
                        while (!closed) { byte[] b = toServer.take(); if (b.length == 0) break; o.write(b); o.flush(); }
                    } catch (Exception ignored) { }
                    try { s.close(); } catch (Exception ignored) { }
                }, "openhouse assist up");
                up.setDaemon(true);
                up.start();
                InputStream in = s.getInputStream();
                byte[] buf = new byte[16384];
                for (int n; !closed && (n = in.read(buf)) > 0; ) {
                    RTCDataChannel ch = dc;
                    while (!closed && ch.getBufferedAmount() > MAX_BUFFERED) Thread.sleep(5);
                    ch.send(new RTCDataChannelBuffer(ByteBuffer.wrap(Arrays.copyOf(buf, n)), true));
                }
            } catch (Exception e) {
                debug(cid + " assist pipe ended: " + e);
            }
            close();
        }

        static int assist_port() {
            java.io.File f = new java.io.File(System.getProperty("java.io.tmpdir"), "openhouse-assist-" + targetPort + ".port");
            try { return Integer.parseInt(new String(java.nio.file.Files.readAllBytes(f.toPath()), java.nio.charset.StandardCharsets.UTF_8).trim()); }
            catch (Exception e) { return 0; }
        }

        void serveMods() {
            int sent = 0;
            try {
                while (!closed) {
                    byte[] b = toServer.take();
                    if (b.length == 0) break;
                    String cmd = new String(b, java.nio.charset.StandardCharsets.UTF_8).trim();
                    if (cmd.equals("LIST")) {

                        if (!openhouse.Version.compatible(theirVersion, their_proto)) mismatch(remote, theirVersion);
                        if (theirVersion != null && openhouse.Version.compare(theirVersion, openhouse.Version.VERSION) > 0)
                            synchronized (System.out) { System.out.println("NEWER " + openhouse.Version.base(theirVersion)); System.out.flush(); }

                        String as = openhouse.Version.speak_as(theirVersion, their_proto);
                        String none = "{\"mods\":[],\"openhouse\":\"" + as + "\",\"ohp\":" + openhouse.Version.PROTOCOL + "}";
                        String list = shareJson == null || theirVersion == null ? none : as.equals(openhouse.Version.VERSION) ? shareJson : share_as(as);

                        int sp = openhouse.Version.speak_proto(theirVersion, their_proto);
                        if (sp != openhouse.Version.PROTOCOL) list = list.replaceFirst("\"ohp\"\\s*:\\s*" + openhouse.Version.PROTOCOL + "\\b", "\"ohp\":" + sp);

                        int bta = bridge_off ? 0 : server_proto();
                        if (bta != 0 && list.startsWith("{")) list = "{\"bta\":" + bta + "," + list.substring(1);

                        if (list.startsWith("{")) list = "{\"resume\":true," + list.substring(1);
                        sendText(list);
                    } else if (cmd.startsWith("GET ")) {
                        String[] g = cmd.substring(4).trim().split(" ");
                        String sha = g[0];
                        long from = 0;
                        try { if (g.length > 1) from = Long.parseLong(g[1]); } catch (NumberFormatException ignored) { }
                        java.io.File f = shareFiles.get(sha);
                        if (f == null || !f.isFile()) {
                            sendText(Json.write(Json.map("get", sha, "error", "not shared")));
                            continue;
                        }
                        if (from < 0 || from >= f.length()) from = 0;
                        sendText(Json.write(from > 0 ? Json.map("get", sha, "size", (double) f.length(), "from", (double) from) : Json.map("get", sha, "size", (double) f.length())));
                        try (InputStream in = new java.io.FileInputStream(f)) {
                            for (long left = from; left > 0; ) { long k = in.skip(left); if (k <= 0) throw new IOException("can't seek " + f.getName()); left -= k; }
                            byte[] buf = new byte[16384];
                            int n;
                            while (!closed && (n = in.read(buf)) > 0) {
                                RTCDataChannel ch = dc;
                                while (!closed && ch.getBufferedAmount() > MAX_BUFFERED) Thread.sleep(5);
                                Pacer pc_ = pacer;
                                if (pc_ != null) pc_.pay(n);
                                ch.send(new RTCDataChannelBuffer(ByteBuffer.wrap(Arrays.copyOf(buf, n)), true));
                            }
                        }
                        sendText("DONE " + sha);
                        sent++;
                    } else if (cmd.startsWith("FOLDERS")) {

                        sendText(wantedFrom(cmd));
                    } else if (cmd.startsWith("FPUT ")) {
                        takeFile(cmd);
                    }
                }
            } catch (Exception e) {
                if (!closed) log("mod transfer ended: " + e.getMessage());
            } finally {
                if (sent > 0) log("sent " + sent + " mod file" + (sent == 1 ? "" : "s") + " to a joiner");
                close();
            }
        }

        long accepted;
        final java.util.Map<String, long[]> wanted = new java.util.HashMap<>();
        final java.util.Map<String, String> wantedPath = new java.util.HashMap<>();

        String wantedFrom(String cmd) {
            java.io.File root = poolRoot;
            java.util.List<String> folders = poolFolders;
            if (root == null || folders.isEmpty()) return "WANT";
            java.util.Set<String> here = new java.util.HashSet<>();
            for (openhouse.ShareFolders.Item it : openhouse.ShareFolders.scan(root, folders)) here.add(it.sha256);
            StringBuilder b = new StringBuilder("WANT");
            int n = cmd.indexOf('\n');
            if (n < 0) return b.toString();
            long room = Math.min(openhouse.ShareFolders.MAX_TOTAL - accepted, uploadsLeft());
            for (String line : cmd.substring(n + 1).split("\n")) {
                String[] f = line.trim().split(" ", 3);
                if (f.length < 3) continue;
                String sha = f[0];
                long size;
                try { size = Long.parseLong(f[1]); } catch (NumberFormatException e) { continue; }
                String path = openhouse.ShareFolders.safePath(f[2], folders);
                if (path == null || !sha.matches("[0-9a-f]{64}") || size <= 0 || size > openhouse.ShareFolders.MAX_FILE) continue;
                if (here.contains(sha) || wanted.containsKey(sha) || size > room) continue;
                if (wanted.size() >= openhouse.ShareFolders.MAX_FILES) break;
                wanted.put(sha, new long[] { size });
                wantedPath.put(sha, path);
                room -= size;
                b.append('\n').append(sha).append(' ').append(size).append(' ').append(path);
            }
            return b.toString();
        }

        void takeFile(String cmd) throws Exception {
            String[] f = cmd.substring(5).trim().split(" ", 3);
            if (f.length < 3) { sendText("FNO - malformed"); return; }
            String sha = f[0];
            long[] want = wanted.get(sha);
            String path = wantedPath.get(sha);
            long size;
            try { size = Long.parseLong(f[1]); } catch (NumberFormatException e) { sendText("FNO " + sha + " size"); return; }
            if (want == null || path == null || size != want[0] || !path.equals(openhouse.ShareFolders.safePath(f[2], poolFolders))) {
                sendText("FNO " + sha + " not asked for");
                return;
            }
            sendText("FOK " + sha);

            java.io.File tmp = new java.io.File(poolRoot, ".openhouse-in-" + sha.substring(0, 16) + "-" + cid.hashCode() + ".part");
            java.security.MessageDigest md = java.security.MessageDigest.getInstance("SHA-256");
            long got = 0;
            java.io.File dest;
            try {
                try (java.io.OutputStream o = new java.io.BufferedOutputStream(new java.io.FileOutputStream(tmp))) {
                    while (got < size && !closed) {
                        byte[] b = toServer.poll(30, java.util.concurrent.TimeUnit.SECONDS);
                        if (b == null) throw new java.io.IOException("the transfer of " + path + " stalled");
                        if (b.length == 0) throw new java.io.IOException("the player left during " + path);
                        if (got + b.length > size) throw new java.io.IOException("too many bytes for " + path);
                        o.write(b);
                        md.update(b);
                        got += b.length;
                    }
                }
                if (closed) return;
                StringBuilder hx = new StringBuilder();
                for (byte x : md.digest()) hx.append(String.format("%02x", x));
                if (!hx.toString().equals(sha)) { sendText("FNO " + sha + " damaged"); return; }
                wanted.remove(sha);
                wantedPath.remove(sha);
                accepted += size;
                uploaded(size);
                dest = openhouse.ShareFolders.receive(poolRoot, path, tmp, sha);
            } finally {
                tmp.delete();
            }
            sendText("FGOT " + sha);

            if (dest != null) log("a player added " + path + (dest.getName().equals(new java.io.File(path).getName()) ? "" : " (as " + dest.getName() + ")") + " to this server");
        }

        void refuse() {
            String v = openhouse.Version.VERSION;
            String msg = theirVersion == null ? "This world uses OpenHouse " + v + ". Update OpenHouse to join."
                    : openhouse.Version.compare(theirVersion, v) < 0 ? "This world uses OpenHouse " + v + " (you have " + openhouse.Version.base(theirVersion) + "). Update OpenHouse to join."
                    : "This world uses OpenHouse " + v + " (you have " + openhouse.Version.base(theirVersion) + "). The host needs to update OpenHouse.";
            mismatch(remote, theirVersion);
            try {
                java.io.ByteArrayOutputStream b = new java.io.ByteArrayOutputStream();
                java.io.DataOutputStream d = new java.io.DataOutputStream(b);
                d.writeByte(255);
                d.writeShort(msg.length());
                d.write(msg.getBytes(java.nio.charset.StandardCharsets.UTF_16BE));
                d.flush();
                RTCDataChannel ch = dc;
                if (ch != null) ch.send(new RTCDataChannelBuffer(ByteBuffer.wrap(b.toByteArray()), true));
                long until = System.currentTimeMillis() + 3000;
                while (!closed && System.currentTimeMillis() < until) Thread.sleep(50);
            } catch (Exception e) {
                if (!closed) log("couldn't tell a player why: " + e.getMessage());
            } finally {
                close();
            }
        }

        void sendText(String s) throws Exception {
            RTCDataChannel ch = dc;
            while (!closed && ch.getBufferedAmount() > MAX_BUFFERED) Thread.sleep(5);
            ch.send(new RTCDataChannelBuffer(ByteBuffer.wrap(s.getBytes(java.nio.charset.StandardCharsets.UTF_8)), false));
        }

        void pipe() {

            final java.util.concurrent.CountDownLatch serverDone = new java.util.concurrent.CountDownLatch(1);
            try {
                Socket s = new Socket();
                s.connect(new InetSocketAddress(targetHost, targetPort), 5000);
                s.setTcpNoDelay(true);
                tcp = s;
                debug(cid + " piped to the server from port " + s.getLocalPort());
                srv_port = s.getLocalPort();
                netting = Pacer.CLOCK.scheduleAtFixedRate(this::net_report, 1000, 2000, java.util.concurrent.TimeUnit.MILLISECONDS);
                if (web) synchronized (System.out) { System.out.println("WEB " + s.getLocalPort()); System.out.flush(); }
                players();

                final int sp = bridge_off ? 0 : server_proto();
                final InputStream jin = new java.io.BufferedInputStream(test_record_up(new QueueIn(toServer)), 16384);
                final boolean beta_srv = sp == openhouse.bridge.BetaLayer.BETA;
                final boolean beta_cli = !bridge_off && openhouse.bridge.BetaLayer.is_beta_handshake(jin);
                final openhouse.bridge.BetaLayer bl = beta_srv != beta_cli ? new openhouse.bridge.BetaLayer(HostMain::log) : null;
                if (bl != null) bl.tell = HostMain::tell;
                if (bl != null) log(beta_cli ? "a Beta 1.7.3 player: through the Beta bridge" : "a BTA player in a Beta 1.7.3 room: through the Beta bridge");
                final openhouse.bridge.Bridge br = new openhouse.bridge.Bridge(bl != null && beta_srv ? openhouse.bridge.BetaLayer.P71 : sp, bridge_info, HostMain::log);
                br.cli_pack = pack;
                if (bl != null && beta_srv) br.srv_label = "Beta 1.7.3";
                if (bl != null && beta_cli) { bl.info = bridge_info; br.beta = bl; openhouse.bridge.BetaLayer.JARS = shareFiles::values; }
                if (pack) log("player runs this room's own mods");
                Thread up = new Thread(() -> {
                    try {
                        OutputStream out = bl != null && beta_srv ? bl.to_beta(s.getOutputStream(), true) : s.getOutputStream();
                        br.up(bl != null && beta_cli ? bl.from_beta(jin, true) : jin, out);
                        out.flush();
                        serverDone.await(UP_LINGER_MS, java.util.concurrent.TimeUnit.MILLISECONDS);
                    } catch (Exception e) {
                        if (br.bridging() && !closed) log("player connection ended (bridge): " + e.getMessage());
                    } finally {
                        try { s.close(); } catch (IOException ignored) { }
                        close();
                    }
                }, "openhouse up");
                up.setDaemon(true);
                upThread = up;
                up.start();

                try {
                    InputStream sin = test_record(s.getInputStream());
                    br.down(bl != null && beta_srv ? bl.from_beta(sin, false) : sin, bl != null && beta_cli ? bl.to_beta(new DcOut(), false) : new DcOut());
                } catch (IOException e) {
                    if (br.bridging() && !closed) log("player connection ended (bridge): " + e.getMessage());
                    close();

                    InputStream in = s.getInputStream();
                    byte[] buf = new byte[16384];
                    while (in.read(buf) > 0) { }
                }
            } catch (Exception e) {

                if (!closed) log("player connection ended: " + e.getMessage());
            } finally {
                serverDone.countDown();
                close();
            }
        }

        static volatile boolean recorded;
        static InputStream test_record(InputStream in) {
            String f = System.getenv("OPENHOUSE_TEST_RECORD");
            if (f == null || recorded) return in;
            recorded = true;
            try {
                final OutputStream rec = new java.io.FileOutputStream(f);
                return new java.io.FilterInputStream(in) {
                    @Override public int read() throws IOException { int b = super.read(); if (b >= 0) rec.write(b); return b; }
                    @Override public int read(byte[] b, int o, int n) throws IOException { int k = super.read(b, o, n); if (k > 0) { rec.write(b, o, k); rec.flush(); } return k; }
                };
            } catch (IOException e) { return in; }
        }

        static volatile boolean recorded_up;
        static InputStream test_record_up(InputStream in) {
            String f = System.getenv("OPENHOUSE_TEST_RECORD");
            if (f == null || recorded_up) return in;
            recorded_up = true;
            try {
                final OutputStream rec = new java.io.FileOutputStream(f + ".up");
                return new java.io.FilterInputStream(in) {
                    @Override public int read() throws IOException { int b = super.read(); if (b >= 0) { rec.write(b); rec.flush(); } return b; }
                    @Override public int read(byte[] b, int o, int n) throws IOException { int k = super.read(b, o, n); if (k > 0) { rec.write(b, o, k); rec.flush(); } return k; }
                };
            } catch (IOException e) { return in; }
        }

        static final class QueueIn extends InputStream {
            final BlockingQueue<byte[]> q;
            byte[] cur;
            int at;
            boolean eof;
            QueueIn(BlockingQueue<byte[]> q) { this.q = q; }
            boolean fill() throws IOException {
                while (!eof && (cur == null || at >= cur.length)) {
                    try { cur = q.take(); } catch (InterruptedException e) { throw new IOException(e); }
                    at = 0;
                    if (cur.length == 0) eof = true;
                }
                return !eof;
            }
            @Override public int read() throws IOException { return fill() ? cur[at++] & 255 : -1; }
            @Override public int read(byte[] b, int off, int len) throws IOException {
                if (len == 0) return 0;
                if (!fill()) return -1;
                int n = Math.min(len, cur.length - at);
                System.arraycopy(cur, at, b, off, n);
                at += n;
                return n;
            }

            @Override public int available() { return (cur != null && at < cur.length ? cur.length - at : 0) + (q.isEmpty() ? 0 : 1); }
        }

        final class DcOut extends OutputStream {
            boolean sending = true;
            @Override public void write(int b) { write(new byte[] { (byte) b }, 0, 1); }
            @Override public void write(byte[] b, int off, int len) {
                while (len > 0) {
                    int n = Math.min(len, pacer != null && pacer.on ? Pacer.PIECE : 16384);
                    send_part(Arrays.copyOfRange(b, off, off + n));
                    off += n;
                    len -= n;
                }
            }
            void send_part(byte[] part) {
                if (!sending || closed) return;
                RTCDataChannel ch = dc;
                if (ch == null) { sending = false; Peer.this.close(); return; }
                try {
                    while (!closed && ch.getBufferedAmount() > GAME_BUFFERED) Thread.sleep(5);
                    Pacer pc_ = pacer;
                    if (pc_ != null && !closed) pc_.pay(part.length);
                    if (!closed) ch.send(new RTCDataChannelBuffer(ByteBuffer.wrap(part), true));
                } catch (Exception e) {

                    sending = false;
                    if (!closed) {
                        boolean gone;
                        try { gone = ch.getState() != RTCDataChannelState.OPEN; }
                        catch (Throwable t) { gone = true; }
                        if (gone) debug(cid + " channel closed by the joiner while the server was sending (" + e.getMessage() + ")");
                        else log("player connection ended: " + e.getMessage());
                    }
                    Peer.this.close();
                }
            }
        }

        static void players() {
            int n = 0;
            for (Peer p : peers.values()) if (p.tcp != null && !p.closed) n++;
            synchronized (System.out) { System.out.println("PLAYERS " + n); System.out.flush(); }
        }

        void close() {
            synchronized (this) {
                if (closed) return;
                closed = true;
            }
            debug(cid + " closed" + (piped ? "" : " (never piped)") + (pacer != null ? ", pacer " + pacer.state() : ""));
            java.util.concurrent.ScheduledFuture<?> f = pacing;
            if (f != null) f.cancel(false);
            f = netting;
            if (f != null) f.cancel(false);
            if (srv_port > 0) synchronized (System.out) { System.out.println("NET " + srv_port + " -"); System.out.flush(); }
            peers.remove(cid, this);
            toServer.offer(new byte[0]);
            toServer.release();

            final Socket s = tcp;
            final Thread up = upThread;
            if (up == null) try { if (s != null) s.close(); } catch (IOException ignored) { }

            final boolean wasPlayer = s != null;
            Thread t = new Thread(() -> {
                if (up != null) {
                    try { up.join(UP_DRAIN_MS); } catch (InterruptedException ignored) { }
                    try { s.close(); } catch (IOException ignored) { }
                }
                try { RTCDataChannel ch = dc; if (ch != null) ch.close(); } catch (Throwable ignored) { }
                try { pc.close(); } catch (Throwable ignored) { }
                if (wasPlayer) players();
            }, "openhouse close");
            t.setDaemon(true);
            t.start();
        }
    }
}
