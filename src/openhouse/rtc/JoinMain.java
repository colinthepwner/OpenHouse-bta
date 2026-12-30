package openhouse.rtc;

import openhouse.Json;
import openhouse.WsClient;
import dev.onvoid.webrtc.CreateSessionDescriptionObserver;
import dev.onvoid.webrtc.PeerConnectionFactory;
import dev.onvoid.webrtc.PeerConnectionObserver;
import dev.onvoid.webrtc.RTCConfiguration;
import dev.onvoid.webrtc.RTCDataChannel;
import dev.onvoid.webrtc.RTCDataChannelBuffer;
import dev.onvoid.webrtc.RTCDataChannelInit;
import dev.onvoid.webrtc.RTCDataChannelObserver;
import dev.onvoid.webrtc.RTCDataChannelState;
import dev.onvoid.webrtc.RTCIceCandidate;
import dev.onvoid.webrtc.RTCIceGatheringState;
import dev.onvoid.webrtc.RTCIceServer;
import dev.onvoid.webrtc.RTCIceTransportPolicy;
import dev.onvoid.webrtc.RTCOfferOptions;
import dev.onvoid.webrtc.RTCPeerConnection;
import dev.onvoid.webrtc.RTCPeerConnectionState;
import dev.onvoid.webrtc.RTCSdpType;
import dev.onvoid.webrtc.RTCSessionDescription;
import dev.onvoid.webrtc.RTCStats;
import dev.onvoid.webrtc.RTCStatsType;
import dev.onvoid.webrtc.SetSessionDescriptionObserver;
import dev.onvoid.webrtc.media.audio.HeadlessAudioDeviceModule;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.LinkedBlockingQueue;

public final class JoinMain {

    static final long MAX_BUFFERED = 4L << 20;

    static final long OPEN_TIMEOUT_MS = 25000;
    static final long PROBE_TIMEOUT_MS = 15000;
    static final SecureRandom rnd = new SecureRandom();

    static String room;
    static volatile String self;
    static volatile String token;
    static boolean relayOnly;
    static boolean pack;
    static boolean assist;
    static volatile PeerConnectionFactory factory;
    static volatile WsClient signal;
    static volatile boolean signalOpen;

    static volatile int srv;
    static volatile boolean switching;
    static volatile int drops;
    static volatile int cuts;
    static final int CUTS = 3;
    static boolean probedOnce;
    static final Object state = new Object();
    static volatile boolean probing;
    static volatile long missingAt;
    static final Map<String, Link> links = new ConcurrentHashMap<>();

    static void out(String line) { synchronized (System.out) { System.out.println(line); System.out.flush(); } }
    static void log(String s) { out("LOG " + s); }

    static final boolean DEBUG = System.getenv("OPENHOUSE_DEBUG") != null;
    static void debug(String s) { if (DEBUG) log(String.format("%tT.%<tL %s", System.currentTimeMillis(), s)); }

    public static void main(String[] args) throws Exception {
        if (args.length < 1) { System.err.println("usage: JoinMain <room peer id> [port] [--relay]"); System.exit(2); }
        room = args[0];
        int port = 0;
        for (int k = 1; k < args.length; k++) {
            if (args[k].equals("--relay")) relayOnly = true;
            else if (args[k].equals("--pack")) pack = true;
            else if (args[k].equals("--assist")) assist = true;
            else port = Integer.parseInt(args[k]);
        }
        newIdentity();

        ServerSocket v4 = new ServerSocket();
        try {
            v4.bind(new InetSocketAddress(InetAddress.getByName("127.0.0.1"), port), 16);
        } catch (IOException e) {
            if (port == 0) throw e;

            log("port " + port + " is in use, using another");
            v4 = new ServerSocket();
            v4.bind(new InetSocketAddress(InetAddress.getByName("127.0.0.1"), 0), 16);
        }
        int bound = v4.getLocalPort();
        ServerSocket v6 = null;
        try {
            v6 = new ServerSocket();
            v6.bind(new InetSocketAddress(InetAddress.getByName("::1"), bound), 16);
        } catch (IOException e) {
            v6 = null;
        }
        out("PORT " + bound);

        Thread watch = new Thread(() -> {
            try {
                BufferedReader r = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8));
                String line;
                while ((line = r.readLine()) != null) {
                    if (line.trim().equalsIgnoreCase("PROBE")) startProbe();
                    else if (line.startsWith("MOD") || line.startsWith("FOLDERS")) modCommand(line);
                }
            } catch (IOException ignored) { }
            System.exit(0);
        }, "openhouse parent watch");
        watch.setDaemon(true);
        watch.start();

        Thread sig = new Thread(JoinMain::signalLoop, "openhouse signaling loop");
        sig.setDaemon(true);
        sig.start();
        Thread pre = new Thread(() -> Ice.fetch(JoinMain::log), "openhouse relay logins");
        pre.setDaemon(true);
        pre.start();

        try {
            factory = new PeerConnectionFactory(new HeadlessAudioDeviceModule());
            synchronized (state) { state.notifyAll(); }
        } catch (Throwable e) {
            System.out.println(openhouse.Rtc.NO_LIB + openhouse.Rtc.why(e));
            System.out.flush();
            System.exit(3);
        }

        if (v6 != null) {
            final ServerSocket s6 = v6;
            Thread t = new Thread(() -> acceptLoop(s6), "openhouse accept v6");
            t.setDaemon(true);
            t.start();
        }
        acceptLoop(v4);
    }

    static volatile boolean test_dropped;
    static void testDrop(Socket s) {
        String v = System.getenv("OPENHOUSE_TEST_DROP");
        if (v == null || test_dropped) return;
        long ms;
        try { ms = Long.parseLong(v.trim()); } catch (NumberFormatException e) { return; }
        Thread t = new Thread(() -> {
            try { Thread.sleep(ms); } catch (InterruptedException e) { return; }
            if (test_dropped || s.isClosed()) return;
            test_dropped = true;
            log("TEST: dropping the game's connection now (OPENHOUSE_TEST_DROP)");
            try { s.close(); } catch (IOException ignored) { }
        }, "openhouse test drop");
        t.setDaemon(true);
        t.start();
    }

    static volatile boolean test_mod_dropped;
    static boolean test_mod_drop(long got) {
        String v = System.getenv("OPENHOUSE_TEST_MODDROP");
        if (v == null || test_mod_dropped) return false;
        try { if (got < Long.parseLong(v.trim())) return false; } catch (NumberFormatException e) { return false; }
        test_mod_dropped = true;
        return true;
    }

    static void acceptLoop(ServerSocket ss) {
        while (true) {
            try {
                Socket s = ss.accept();
                s.setTcpNoDelay(true);
                testDrop(s);
                Link l = new Link(s);
                Thread t = new Thread(() -> { learn_host(); l.begin(); }, "openhouse link");
                t.setDaemon(true);
                t.start();
            } catch (IOException e) {
                log("accept failed: " + e.getMessage());
                try { Thread.sleep(500); } catch (InterruptedException ie) { return; }
            }
        }
    }

    static void newIdentity() {
        self = HostMain.JOINER_PREFIX + randomId(16);
        token = randomId(12);
    }

    static String randomId(int n) {
        String a = "abcdefghijklmnopqrstuvwxyz0123456789";
        StringBuilder b = new StringBuilder();
        for (int k = 0; k < n; k++) b.append(a.charAt(rnd.nextInt(a.length())));
        return b.toString();
    }

    static void signalLoop() {
        int fails = 0, k = 0;
        while (true) {
            final Object done = new Object();
            final String[] why = { null };
            final boolean[] idTaken = { false };
            boolean hop = false;
            try {
                k = srv;
                WsClient s = WsClient.connect(openhouse.Rtc.SIGNALS[k] + "&id=" + self + "&token=" + token + "&version=1.5.4", new WsClient.Listener() {
                    public void onText(String text) {
                        debug("in  " + (text.length() > 200 ? text.substring(0, 200) + "..." : text));
                        Map<String, Object> m;
                        try { m = Json.obj(Json.parse(text)); } catch (RuntimeException e) { return; }
                        if (m == null) return;
                        if ("ID-TAKEN".equals(Json.str(m.get("type")))) idTaken[0] = true;
                        onSignal(m);
                    }
                    public void onClosed(String w) { synchronized (done) { why[0] = w; done.notifyAll(); } }
                });
                signal = s;
                long[] beats = { System.currentTimeMillis(), System.currentTimeMillis() };
                synchronized (done) {
                    while (why[0] == null) {
                        done.wait(5000);
                        if (why[0] == null) {
                            try { openhouse.Rtc.beat(k, s, beats); } catch (IOException e) { break; }
                        }
                    }
                }
                s.close();
                boolean ours = switching;
                switching = false;

                if (!signalOpen && !ours && !idTaken[0]) throw new IOException(why[0]);
                fails = 0;
                if (signalOpen && !ours) log("matchmaking connection dropped (" + why[0] + "), reconnecting");
                lost();
                if (!ours && joining()) hop = hung_up(k, why[0]);
            } catch (Exception e) {

                log("can't reach the " + openhouse.Rtc.SIGNAL_NAMES[k] + " (" + e.getMessage() + ")");
                srv = k ^ 1;
                if (++fails >= 2) out("OFFLINE " + e.getMessage());
            }
            signalOpen = false;

            for (Link l : new ArrayList<>(links.values())) l.restart();

            if (idTaken[0]) newIdentity();
            if (fails == 1 || hop) continue;
            try { Thread.sleep(3000); } catch (InterruptedException e) { return; }
        }
    }

    static boolean joining() {
        if (probing) return true;
        for (Link l : links.values()) if (!l.closed && (!l.opened || l.down_at != 0)) return true;
        return false;
    }
    static void lost() { synchronized (state) { signalOpen = false; drops++; state.notifyAll(); } }

    static boolean hung_up(int k, String why) {
        cuts++;
        if (cuts < 2 && !(probing && why != null && why.startsWith("server closed") && !why.startsWith("server closed 1000"))) return false;
        srv = k ^ 1;

        boolean on = false;
        for (Link l : links.values()) on |= l.opened && !l.closed;
        if (!on) newIdentity();
        log("trying the " + openhouse.Rtc.SIGNAL_NAMES[srv]);
        return cuts <= CUTS;
    }

    static void sendSignal(Map<String, Object> m) {
        WsClient s = signal;
        if (s == null) return;
        String text = Json.write(m);
        debug("out " + (text.length() > 200 && !text.contains("\"CANDIDATE\"") ? text.substring(0, 200) + "..." : text));
        try { s.send(text); } catch (IOException e) { log("signaling send failed: " + e.getMessage()); }
    }

    static void onSignal(Map<String, Object> m) {
        String type = Json.str(m.get("type"));
        String src = Json.str(m.get("src"));
        Map<String, Object> payload = Json.obj(m.get("payload"));
        if ("OPEN".equals(type)) {
            boolean first;
            synchronized (state) {
                signalOpen = true;
                first = !probedOnce;
                probedOnce = true;
                state.notifyAll();
            }
            out("SIGNAL");
            if (first) startProbe();
        } else if ("ANSWER".equals(type) && payload != null) {
            Link l = links.get(Json.str(payload.get("connectionId")));
            Map<String, Object> sdp = Json.obj(payload.get("sdp"));
            if (l != null && sdp != null) l.answer(Json.str(sdp.get("sdp")));
        } else if ("CANDIDATE".equals(type) && payload != null) {
            Link l = links.get(Json.str(payload.get("connectionId")));
            Map<String, Object> c = Json.obj(payload.get("candidate"));
            if (l != null && c != null) {
                Object idx = c.get("sdpMLineIndex");
                l.candidate(Json.str(c.get("sdpMid")), idx instanceof Number ? ((Number) idx).intValue() : 0, Json.str(c.get("candidate")));
            }
        } else if (("EXPIRE".equals(type) || "LEAVE".equals(type)) && room.equals(src)) {

            missingAt = System.currentTimeMillis();
            for (Link l : new ArrayList<>(links.values())) if (!l.opened) l.close();
            out("GONE");
            synchronized (state) { state.notifyAll(); }
        } else if ("ERROR".equals(type)) {
            log("matchmaking server error: " + (payload != null ? payload.get("msg") : ""));
        } else if ("ID-TAKEN".equals(type)) {
            log("our random id was taken, picking another");
        }
    }

    static void startProbe() {
        synchronized (state) {
            if (probing) return;
            probing = true;
        }
        Thread t = new Thread(() -> {
            String result = "NOANSWER";
            try { result = look(); }
            catch (InterruptedException ignored) { }
            finally { cuts = 0; synchronized (state) { probing = false; state.notifyAll(); } }
            out(result);
        }, "openhouse probe");
        t.setDaemon(true);
        t.start();
    }

    static String look() throws InterruptedException {
        boolean missing = false;
        for (int gone = 0; ; ) {
            Link p = new Link(null);
            String r = "NOANSWER";
            try { if (p.begin()) r = ask(p); }
            finally { p.close(); }
            if (r.equals("NOTFOUND")) {

                if (missing) return gone == 0 ? r : "NOANSWER";
                synchronized (state) {
                    if (drops != p.on) r = "CUT";
                    else { missing = switching = true; srv = p.via ^ 1; }
                }
            } else if (!r.equals("CUT")) return r;
            if (r.equals("CUT")) { if (++gone > CUTS) return "NOANSWER"; continue; }
            debug("room not on the " + openhouse.Rtc.SIGNAL_NAMES[p.via] + ", trying the " + openhouse.Rtc.SIGNAL_NAMES[p.via ^ 1]);
            WsClient s = signal;
            if (s != null) s.close();
            synchronized (state) { for (long till = System.currentTimeMillis() + 10000, left; drops == p.on && (left = till - System.currentTimeMillis()) > 0; ) state.wait(left); }
        }
    }
    static String ask(Link p) throws InterruptedException {
        long till = System.currentTimeMillis() + PROBE_TIMEOUT_MS, left;
        synchronized (state) {
            while (true) {
                if (p.answered) return "FOUND";
                if (missingAt >= p.since) return "NOTFOUND";
                if (drops != p.on) return "CUT";
                if ((left = till - System.currentTimeMillis()) <= 0) return "NOANSWER";
                state.wait(Math.min(left, 200));
            }
        }
    }

    static final String MODS_LABEL = "openhouse-mods";
    static final BlockingQueue<Object[]> modInbox = new LinkedBlockingQueue<>();
    static volatile Link modLink;
    static final Object modTurn = new Object();

    static void modCommand(String line) {

        boolean fold = line.startsWith("FOLDERS\t");
        Thread t = new Thread(() -> {
            synchronized (fold ? foldTurn : modTurn) {
                try {
                    if (line.equals("MODLIST")) {
                        modConnect();
                        modSend("LIST");
                        Object[] m = modInbox.poll(20, java.util.concurrent.TimeUnit.SECONDS);
                        if (m == null) throw new IOException("the host didn't send its mod list");

                        if ((Boolean) m[0]) { modDrop(); out("MODLIST none"); return; }
                        String list = new String((byte[]) m[1], StandardCharsets.UTF_8);
                        heard_host(list);
                        out("MODLIST " + list);
                    } else if (line.startsWith("MODGET\t")) {
                        String[] parts = line.split("\t");
                        java.io.File dir = new java.io.File(parts[1]);
                        if (!dir.isDirectory() && !dir.mkdirs()) throw new IOException("can't create " + dir);
                        modConnect();
                        if (parts.length > 2 && !parts[2].isEmpty())
                            for (String item : parts[2].split(",")) {
                                int c = item.indexOf(':');
                                modGetKeep(item.substring(0, c), item.substring(c + 1), dir);
                            }
                        out("MODSDONE");
                    } else if (fold) {
                        String[] parts = line.split("\t");
                        try { out("FOLDERSDONE " + offerFolders(new java.io.File(parts[1]), parts.length > 2 ? parts[2] : null)); }
                        finally { foldDrop(); }
                    } else if (line.equals("MODCLOSE")) {
                        modDrop();
                    }
                } catch (Exception e) {
                    if (fold) foldDrop(); else modDrop();
                    out("MODSFAIL " + (e.getMessage() == null ? e.toString() : e.getMessage()));
                }
            }
        }, "openhouse mods");
        t.setDaemon(true);
        t.start();
    }

    static volatile String host_ver;
    static volatile Object host_proto;
    static volatile boolean host_known;
    static volatile boolean host_resume;

    static void heard_host(String list) {
        try {
            Map<String, Object> root = Json.obj(Json.parse(list));
            if (root == null) return;
            host_ver = Json.str(root.get("openhouse"));
            host_proto = root.get("ohp");
            host_resume = Boolean.TRUE.equals(root.get("resume"));
            host_known = true;
        } catch (RuntimeException ignored) { }
    }

    static void learn_host() {
        if (host_known) return;
        synchronized (modTurn) {
            if (host_known) return;
            host_known = true;
            try {
                modConnect();
                modSend("LIST");
                Object[] m = modInbox.poll(20, java.util.concurrent.TimeUnit.SECONDS);
                if (m != null && !(Boolean) m[0]) heard_host(new String((byte[]) m[1], StandardCharsets.UTF_8));
            } catch (Exception e) {
                debug("couldn't ask the host its version first: " + e);
            } finally {
                modDrop();
            }
        }
    }

    static void modConnect() throws Exception {
        Link l = modLink;
        if (l != null && l.opened && !l.closed) return;
        modInbox.clear();
        modLink = mods_link(modInbox);
    }

    static final BlockingQueue<Object[]> foldInbox = new LinkedBlockingQueue<>();
    static volatile Link foldLink;
    static final Object foldTurn = new Object();

    static Link foldConnect() throws Exception {
        Link l = foldLink;
        if (l != null && l.opened && !l.closed) return l;
        foldInbox.clear();
        return foldLink = mods_link(foldInbox);
    }

    static void foldDrop() {
        Link l = foldLink;
        foldLink = null;
        if (l != null) l.close();
    }

    static Link mods_link(BlockingQueue<Object[]> inbox) throws Exception {
        Link l = new Link(null, true);
        l.inbox = inbox;
        if (!l.begin()) throw new IOException("can't reach the room");
        long deadline = System.currentTimeMillis() + OPEN_TIMEOUT_MS;
        synchronized (state) {
            while (!l.opened && !l.closed && System.currentTimeMillis() < deadline) state.wait(200);
        }
        if (!l.opened) { l.close(); throw new IOException("couldn't open a connection to the host for its mods"); }
        return l;
    }

    static void send_on(Link l, String text) throws Exception {
        if (l == null || l.dc == null || l.closed) throw new IOException("mod connection closed");
        l.dc.send(new RTCDataChannelBuffer(ByteBuffer.wrap(text.getBytes(StandardCharsets.UTF_8)), false));
    }

    static void modDrop() {
        Link l = modLink;
        modLink = null;
        if (l != null) l.close();
    }

    static void modSend(String text) throws Exception {
        Link l = modLink;
        if (l == null || l.dc == null) throw new IOException("mod connection closed");
        l.dc.send(new RTCDataChannelBuffer(ByteBuffer.wrap(text.getBytes(StandardCharsets.UTF_8)), false));
    }

    static int offerFolders(java.io.File root, String setting) throws Exception {
        java.util.List<String> folders = openhouse.ShareFolders.folders(setting);
        if (folders.isEmpty()) return 0;
        java.util.List<openhouse.ShareFolders.Item> items = openhouse.ShareFolders.scan(root, folders);
        if (items.isEmpty()) return 0;
        int sent = 0;
        for (int from = 0; from < items.size(); from += 150) {
            java.util.List<openhouse.ShareFolders.Item> round = items.subList(from, Math.min(items.size(), from + 150));
            Link fl = foldConnect();
            send_on(fl, "FOLDERS\n" + openhouse.ShareFolders.offer(round));
            Object[] m = foldInbox.poll(30, java.util.concurrent.TimeUnit.SECONDS);
            if (m == null) throw new IOException("the host didn't answer about shared folders");
            if ((Boolean) m[0]) return sent;
            String answer = new String((byte[]) m[1], StandardCharsets.UTF_8).trim();
            if (!answer.startsWith("WANT")) return sent;
            java.util.Set<String> want = new java.util.HashSet<>();
            for (String l : answer.split("\n")) {
                String[] f = l.trim().split(" ", 3);
                if (f.length == 3 && f[0].matches("[0-9a-f]{64}")) want.add(f[0]);
            }
            for (openhouse.ShareFolders.Item it : round) {
                if (!want.contains(it.sha256)) continue;
                if (sendFile(fl, it)) sent++;
            }
        }
        return sent;
    }

    static boolean sendFile(Link l, openhouse.ShareFolders.Item it) throws Exception {
        send_on(l, "FPUT " + it.sha256 + " " + it.size + " " + it.path);
        Object[] ok = foldInbox.poll(30, java.util.concurrent.TimeUnit.SECONDS);
        if (ok == null) throw new IOException("the host didn't answer about " + it.path);
        if ((Boolean) ok[0]) throw new IOException("unexpected bytes while offering " + it.path);
        String head = new String((byte[]) ok[1], StandardCharsets.UTF_8).trim();
        if (!head.startsWith("FOK ")) return false;
        if (l.dc == null) throw new IOException("mod connection closed");
        try (InputStream in = new java.io.FileInputStream(it.file)) {
            byte[] buf = new byte[16384];
            int n;
            while ((n = in.read(buf)) > 0) {
                while (!l.closed && l.dc.getBufferedAmount() > MAX_BUFFERED) Thread.sleep(5);
                if (l.closed) throw new IOException("the connection closed during " + it.path);
                l.dc.send(new RTCDataChannelBuffer(ByteBuffer.wrap(java.util.Arrays.copyOf(buf, n)), true));
            }
        }
        Object[] done = foldInbox.poll(60, java.util.concurrent.TimeUnit.SECONDS);
        if (done == null) throw new IOException("the host didn't confirm " + it.path);
        String word = (Boolean) done[0] ? "" : new String((byte[]) done[1], StandardCharsets.UTF_8).trim();
        return word.startsWith("FGOT ");
    }

    static final class NoRetry extends IOException { NoRetry(String m) { super(m); } }

    static void modGetKeep(String sha, String file, java.io.File dir) throws Exception {
        for (int tries = 1; ; tries++) {
            try {
                modConnect();
                modGet(sha, file, dir);
                return;
            } catch (NoRetry e) {
                throw e;
            } catch (Exception e) {
                if (tries >= 6) throw e;
                log("download of " + file + " dropped (" + e.getMessage() + "), picking it back up");
                modDrop();
                Thread.sleep(Math.min(8000, 1500L * tries));
            }
        }
    }

    static final long MAX_GET = 300L << 20, MAX_GET_ALL = 3L << 30;
    static long fetched;
    static void modGet(String sha, String file, java.io.File dir) throws Exception {
        if (!file.matches("[A-Za-z0-9._+\\-]{1,120}")) throw new NoRetry("bad file name " + file);
        java.io.File part = new java.io.File(dir, file + ".part");
        long have = host_resume && part.isFile() ? part.length() : 0;
        modSend("GET " + sha + (have > 0 ? " " + have : ""));
        Object[] m = modInbox.poll(30, java.util.concurrent.TimeUnit.SECONDS);
        if (m == null || (Boolean) m[0]) throw new IOException("no answer for " + file);
        Map<String, Object> head = Json.obj(Json.parse(new String((byte[]) m[1], StandardCharsets.UTF_8)));
        if (head == null || head.get("error") != null || !(head.get("size") instanceof Number))
            throw new NoRetry("the host can't send " + file + (head != null && head.get("error") != null ? " (" + head.get("error") + ")" : ""));
        long size = ((Number) head.get("size")).longValue();

        long from = head.get("from") instanceof Number ? ((Number) head.get("from")).longValue() : 0;
        if (from != have || from > size) from = 0;

        if (size < 0 || size > MAX_GET) throw new NoRetry(file + " is too big to take (" + (size >> 20) + " MB)");
        if (fetched + size - from > MAX_GET_ALL) throw new NoRetry("the host's files add up to more than " + (MAX_GET_ALL >> 30) + " GB");
        if (dir.getUsableSpace() > 0 && dir.getUsableSpace() < size - from + (512L << 20)) throw new NoRetry("not enough disk space for " + file);
        fetched += size - from;
        java.security.MessageDigest md = java.security.MessageDigest.getInstance("SHA-256");
        long got = 0, lastReport = 0;
        if (from > 0) {

            try (InputStream in = new java.io.FileInputStream(part)) {
                byte[] buf = new byte[65536];
                for (int n; got < from && (n = in.read(buf, 0, (int) Math.min(buf.length, from - got))) > 0; ) { md.update(buf, 0, n); got += n; }
            }
            if (got != from) { part.delete(); throw new IOException("the half-done " + file + " changed under us"); }
            log("carrying on with " + file + " from " + (from >> 10) + " KB");
        }
        try (OutputStream o = new java.io.FileOutputStream(part, from > 0)) {
            while (got < size) {
                Object[] b = modInbox.poll(30, java.util.concurrent.TimeUnit.SECONDS);
                if (b == null) throw new IOException("the transfer of " + file + " stalled");
                if (!(Boolean) b[0]) throw new IOException("unexpected message during " + file);
                byte[] bytes = (byte[]) b[1];
                if (got + bytes.length > size) { o.close(); part.delete(); throw new NoRetry("the host sent more of " + file + " than it said"); }
                o.write(bytes);
                md.update(bytes);
                got += bytes.length;
                if (test_mod_drop(got)) { o.flush(); modDrop(); throw new IOException("TEST: dropped the mod connection (OPENHOUSE_TEST_MODDROP)"); }
                if (got - lastReport >= 256 * 1024 || got >= size) { lastReport = got; out("MODPROGRESS " + sha + " " + got + " " + size); }
            }
        }
        Object[] done = modInbox.poll(30, java.util.concurrent.TimeUnit.SECONDS);
        if (done == null || (Boolean) done[0] || !new String((byte[]) done[1], StandardCharsets.UTF_8).equals("DONE " + sha))
            throw new IOException("the transfer of " + file + " didn't finish properly");
        StringBuilder hex = new StringBuilder();
        for (byte x : md.digest()) hex.append(String.format("%02x", x & 0xff));

        if (!hex.toString().equals(sha)) { part.delete(); if (from > 0) throw new IOException(file + " didn't add up after resuming"); throw new NoRetry(file + " arrived damaged (checksum)"); }
        if (file.toLowerCase(java.util.Locale.ROOT).endsWith(".jar") || file.toLowerCase(java.util.Locale.ROOT).endsWith(".zip")) {
            String bomb = openhouse.ModScan.bomb(part);
            if (bomb != null) { part.delete(); throw new NoRetry(file + " from the host was refused: " + bomb); }
        }
        java.io.File dest = new java.io.File(dir, file);
        if (dest.exists() && !dest.delete()) throw new IOException("can't replace " + dest);
        if (!part.renameTo(dest)) throw new IOException("can't move " + part + " into place");
        out("MODGOT " + sha);
    }

    static RTCConfiguration iceConfig() {
        RTCConfiguration cfg = new RTCConfiguration();

        cfg.iceServers = Ice.servers();

        if (relayOnly) cfg.iceTransportPolicy = RTCIceTransportPolicy.RELAY;
        return cfg;
    }

    static int openCount() {
        int n = 0;
        for (Link l : links.values()) if (l.opened && l.tcp != null) n++;
        return n;
    }

    static final class Link implements PeerConnectionObserver {
        final Socket tcp;
        final boolean mods;
        volatile BlockingQueue<Object[]> inbox = modInbox;
        final String cid = "dc_" + randomId(10);
        RTCPeerConnection pc;
        volatile RTCDataChannel dc;
        final List<RTCIceCandidate> early = new ArrayList<>();
        boolean remoteSet;
        volatile boolean answered, opened, closed;
        volatile long received;
        final BlockingQueue<byte[]> toGame = new LinkedBlockingQueue<>();

        Link(Socket tcp) { this(tcp, false); }
        Link(Socket tcp, boolean mods) { this.tcp = tcp; this.mods = mods; }

        String label() { return mods ? MODS_LABEL : assist && tcp != null ? HostMain.ASSIST_LABEL : cid; }

        @Override public void onDataChannel(RTCDataChannel ch) {
            if (!Pacer.LABEL.equals(ch.getLabel())) return;
            ch.registerObserver(new RTCDataChannelObserver() {
                public void onBufferedAmountChange(long previous) { }
                public void onStateChange() { }
                public void onMessage(RTCDataChannelBuffer b) {
                    ByteBuffer d = b.data;
                    byte[] x = new byte[d.remaining()];
                    d.get(x);
                    if (x.length > 64) return;
                    try { ch.send(new RTCDataChannelBuffer(ByteBuffer.wrap(x), true)); } catch (Exception ignored) { }
                }
            });
        }

        void send_offer(String sdp, boolean restart) {
            Map<String, Object> pl = Json.map(
                    "sdp", Json.map("type", "offer", "sdp", Hide.sdp(sdp)),
                    "type", "data", "connectionId", cid, "label", label(),
                    "serialization", "raw", "reliable", Boolean.TRUE,

                    "oh", mods ? openhouse.Version.VERSION : openhouse.Version.speak_as(host_ver, host_proto),

                    "ohp", mods || host_ver == null ? openhouse.Version.PROTOCOL : openhouse.Version.speak_proto(host_ver, host_proto),
                    "pack", mods ? Boolean.FALSE : (Object) pack,

                    "pace", Boolean.TRUE);

            if (restart) pl.put("restart", Boolean.TRUE);
            sendSignal(Json.map("type", "OFFER", "dst", room, "payload", pl));
        }

        volatile int on, via;
        volatile long since;
        volatile long down_at;
        volatile int ice_restarts;
        static final long RESTART_AFTER_MS = 2500, GIVE_UP_MS = 30000;

        boolean restartable() { return tcp != null && opened && !closed; }

        void lost_path() {
            if (!restartable()) { close(); return; }
            if (down_at == 0) down_at = System.currentTimeMillis();
            final long at = down_at;
            Thread t = new Thread(() -> {
                try {
                    Thread.sleep(RESTART_AFTER_MS);
                    while (!closed && down_at == at && System.currentTimeMillis() - at < GIVE_UP_MS) {
                        if (ice_restarts < 4) restart_ice();
                        Thread.sleep(8000);
                    }
                    if (!closed && down_at == at) {
                        log("the connection to the host didn't come back after a network change, dropping it");
                        close();
                    }
                } catch (InterruptedException ignored) { }
            }, "openhouse ice restart");
            t.setDaemon(true);
            t.start();
        }

        void restart_ice() {
            ice_restarts++;
            log("connection to the host stalled (network change?), finding a new path (" + ice_restarts + ")");
            try {
                synchronized (state) {
                    long dl = System.currentTimeMillis() + 15000;
                    while (!closed && !signalOpen && System.currentTimeMillis() < dl) state.wait(300);
                }
            } catch (InterruptedException e) { return; }
            if (closed || !signalOpen) return;
            Ice.fetch(JoinMain::log);
            try {

                RTCConfiguration c = pc.getConfiguration();
                c.iceServers = Ice.servers();
                pc.setConfiguration(c);
            } catch (Throwable ignored) { }
            pc.restartIce();
            RTCOfferOptions o = new RTCOfferOptions();
            o.iceRestart = true;
            pc.createOffer(o, new CreateSessionDescriptionObserver() {
                public void onSuccess(RTCSessionDescription offer) {
                    pc.setLocalDescription(offer, new SetSessionDescriptionObserver() {
                        public void onSuccess() { send_offer(offer.sdp, true); }
                        public void onFailure(String e) { log("restart setLocalDescription: " + e); }
                    });
                }
                public void onFailure(String e) { log("restart createOffer: " + e); }
            });
        }

        boolean connects() { return tcp != null || mods; }

        boolean begin() {
            boolean up;
            try {
                long deadline = System.currentTimeMillis() + 30000;
                synchronized (state) {

                    while (!closed && (!signalOpen || factory == null)) {
                        long left = deadline - System.currentTimeMillis();
                        if (left <= 0) break;
                        state.wait(Math.min(left, 500));
                    }
                    up = signalOpen && factory != null;
                    on = drops; via = srv; since = System.currentTimeMillis();
                }
                if (closed) return false;
                if (!up) {
                    log("can't reach the matchmaking server, dropping a connection");
                    close();
                    return false;
                }
            } catch (InterruptedException e) {
                close();
                return false;
            }
            if (connects()) Ice.fetch(JoinMain::log);
            synchronized (this) {
                if (closed) return false;
                pc = factory.createPeerConnection(iceConfig(), this);
            }
            links.put(cid, this);

            RTCDataChannel ch = pc.createDataChannel(label(), new RTCDataChannelInit());
            dc = ch;
            ch.registerObserver(new RTCDataChannelObserver() {
                public void onBufferedAmountChange(long previous) { }
                public void onStateChange() {
                    RTCDataChannelState st = ch.getState();
                    if (st == RTCDataChannelState.OPEN) opened();
                    else if (st == RTCDataChannelState.CLOSED) close();
                }
                public void onMessage(RTCDataChannelBuffer b) {

                    ByteBuffer d = b.data;
                    byte[] bytes = new byte[d.remaining()];
                    d.get(bytes);
                    if (mods) inbox.offer(new Object[] { b.binary, bytes });
                    else if (bytes.length > 0) { received += bytes.length; toGame.offer(bytes); }
                }
            });
            pc.createOffer(new RTCOfferOptions(), new CreateSessionDescriptionObserver() {
                public void onSuccess(RTCSessionDescription offer) {
                    pc.setLocalDescription(offer, new SetSessionDescriptionObserver() {
                        public void onSuccess() { send_offer(offer.sdp, false); }
                        public void onFailure(String e) { log("setLocalDescription: " + e); close(); }
                    });
                }
                public void onFailure(String e) { log("createOffer: " + e); close(); }
            });
            if (connects()) {
                Thread w = new Thread(() -> {
                    try { Thread.sleep(OPEN_TIMEOUT_MS); } catch (InterruptedException ignored) { }
                    if (!opened && !closed) {
                        log("couldn't connect to the room's host in time (no network path found)");

                        tell(Ice.hasRelay() ? "Couldn't reach the room's host. Try joining again."
                                : "Couldn't reach the room's host. Your network may be blocking the connection, try another one.");
                        close();
                    }
                }, "openhouse open watchdog");
                w.setDaemon(true);
                w.start();
            }
            return true;
        }

        void answer(String sdp) {
            answered = true;
            synchronized (state) { state.notifyAll(); }
            if (!connects() || sdp == null) return;
            pc.setRemoteDescription(new RTCSessionDescription(RTCSdpType.ANSWER, sdp), new SetSessionDescriptionObserver() {
                public void onSuccess() {
                    synchronized (Link.this) {
                        remoteSet = true;
                        for (RTCIceCandidate c : early) pc.addIceCandidate(c);
                        early.clear();
                    }
                }
                public void onFailure(String e) { log("setRemoteDescription: " + e); close(); }
            });
        }

        void candidate(String mid, int index, String sdp) {
            if (!connects() || sdp == null || sdp.isEmpty()) return;
            hide.theirs(sdp);
            RTCIceCandidate c = new RTCIceCandidate(mid, index, sdp);
            synchronized (this) {
                if (closed) return;
                if (!remoteSet) { early.add(c); return; }
            }
            try { pc.addIceCandidate(c); } catch (RuntimeException e) { debug(cid + " candidate not added: " + e); }
        }

        static final int RESTARTS = 2;
        int restarts;

        void restart() {
            synchronized (this) {
                if (closed || opened || tcp == null || mods || restarts >= RESTARTS) return;
                closed = true;
            }
            links.remove(cid, this);
            Link again = new Link(tcp);
            again.restarts = restarts + 1;
            log(cid + " was still connecting when the matchmaking connection dropped, trying again as " + again.cid);
            final RTCPeerConnection p = pc;
            final RTCDataChannel ch = dc;
            Thread t = new Thread(() -> {
                try { if (ch != null) { ch.unregisterObserver(); ch.close(); } } catch (Throwable ignored) { }
                try { if (p != null) p.close(); } catch (Throwable ignored) { }
            }, "openhouse close");
            t.setDaemon(true);
            t.start();
            Thread b = new Thread(again::begin, "openhouse link");
            b.setDaemon(true);
            b.start();
        }

        final Hide hide = new Hide(false, c -> sendSignal(Json.map("type", "CANDIDATE", "dst", room, "payload",
                Json.map("candidate", Json.map("candidate", c.sdp, "sdpMid", c.sdpMid, "sdpMLineIndex", c.sdpMLineIndex),
                         "type", "data", "connectionId", cid))));
        @Override public void onIceCandidate(RTCIceCandidate c) {
            debug("local candidate " + c.sdp);
            if (!connects() || closed) return;
            hide.mine(c);
        }
        @Override public void onIceGatheringChange(RTCIceGatheringState s) { if (s == RTCIceGatheringState.COMPLETE && connects() && !closed) hide.gathered(); }

        @Override public void onConnectionChange(RTCPeerConnectionState s) {
            debug(cid + " connection " + s);
            if (s == RTCPeerConnectionState.CONNECTED) {
                if (down_at != 0 && ice_restarts > 0) log("connection to the host is back (" + (System.currentTimeMillis() - down_at) + " ms)");
                down_at = 0; cuts = 0;
                ice_restarts = 0;
            } else if (s == RTCPeerConnectionState.DISCONNECTED || s == RTCPeerConnectionState.FAILED) {
                if (down_at == 0) lost_path();
            } else if (s == RTCPeerConnectionState.CLOSED) close();
        }

        private boolean piped;
        void opened() {
            debug(cid + " channel open" + (mods ? " (mods)" : tcp == null ? " (probe)" : ""));
            if (mods) {
                opened = true;
                synchronized (state) { state.notifyAll(); }
                return;
            }
            synchronized (this) {
                if (piped || closed || tcp == null) return;
                piped = true;
                opened = true;
                cuts = 0;
            }
            reportPath();
            watchFirstByte();
            Thread down = new Thread(this::down, "openhouse down");
            down.setDaemon(true);
            down.start();
            Thread up = new Thread(this::up, "openhouse up");
            up.setDaemon(true);
            up.start();
        }

        void reportPath() {
            try {
                pc.getStats(report -> {
                    String path = "unknown";
                    try {
                        Map<String, RTCStats> all = report.getStats();
                        for (RTCStats s : all.values()) {
                            if (s.getType() != RTCStatsType.CANDIDATE_PAIR) continue;
                            Map<String, Object> a = s.getAttributes();
                            if (!"succeeded".equals(String.valueOf(a.get("state"))) || !Boolean.TRUE.equals(a.get("nominated"))) continue;
                            RTCStats lc = all.get(String.valueOf(a.get("localCandidateId")));
                            RTCStats rc = all.get(String.valueOf(a.get("remoteCandidateId")));
                            String lt = lc == null ? "?" : String.valueOf(lc.getAttributes().get("candidateType"));
                            String rt = rc == null ? "?" : String.valueOf(rc.getAttributes().get("candidateType"));
                            path = ("relay".equals(lt) || "relay".equals(rt) ? "relayed" : "direct") + "(" + lt + "/" + rt + ")";
                            break;
                        }
                    } catch (Throwable ignored) { }
                    out("OPEN " + openCount() + " " + path);
                });
            } catch (Throwable t) {
                out("OPEN " + openCount() + " unknown");
            }
        }

        static final long FIRST_BYTE_MS = 15000;

        void watchFirstByte() {
            Thread w = new Thread(() -> {
                try { Thread.sleep(FIRST_BYTE_MS); } catch (InterruptedException e) { return; }
                if (closed || received > 0) return;
                log("the room's host didn't answer a connection in " + FIRST_BYTE_MS / 1000 + " s, dropping it");
                tell("The room's host didn't answer. Try joining again.");
                close();
            }, "openhouse first byte watch");
            w.setDaemon(true);
            w.start();
        }

        private volatile boolean told;

        void tell(String why) {
            if (tcp == null || received > 0 || told) return;
            told = true;
            try {
                java.io.ByteArrayOutputStream b = new java.io.ByteArrayOutputStream();
                java.io.DataOutputStream d = new java.io.DataOutputStream(b);
                d.writeByte(255);
                d.writeShort(why.length());
                d.write(why.getBytes(StandardCharsets.UTF_16BE));
                d.flush();
                OutputStream o = tcp.getOutputStream();
                o.write(b.toByteArray());
                o.flush();
            } catch (IOException ignored) {
            }
        }

        void down() {
            try {
                OutputStream o = tcp.getOutputStream();
                while (true) {
                    byte[] b = toGame.take();
                    if (b.length == 0) break;
                    o.write(b);
                    if (toGame.isEmpty()) o.flush();
                }
                o.flush();
            } catch (Exception ignored) {
            } finally {
                close();
                try { tcp.close(); } catch (IOException ignored) { }
            }
        }

        void up() {
            try {
                InputStream in = tcp.getInputStream();
                byte[] buf = new byte[16384];
                int n;
                while (!closed && (n = in.read(buf)) > 0) {
                    RTCDataChannel ch = dc;
                    if (ch == null) break;
                    while (!closed && ch.getBufferedAmount() > HostMain.GAME_BUFFERED) Thread.sleep(5);
                    ch.send(new RTCDataChannelBuffer(ByteBuffer.wrap(Arrays.copyOf(buf, n)), true));
                }
            } catch (Exception e) {
                if (!closed) log("connection ended: " + e.getMessage());
            } finally {
                close();
            }
        }

        void close() {
            synchronized (this) {
                if (closed) return;
                closed = true;
            }
            debug(cid + " closed" + (tcp == null ? (mods ? " (mods)" : " (probe)") : opened ? ", " + received + " bytes from the host" : " (never opened)"));
            links.remove(cid, this);
            toGame.offer(new byte[0]);
            tell("Lost the connection to the room's host. Try joining again.");

            if (tcp != null && !piped) {
                try { tcp.close(); } catch (IOException ignored) { }
            } else if (tcp != null) {
                Thread g = new Thread(() -> {
                    try { Thread.sleep(2000); } catch (InterruptedException ignored) { }
                    try { tcp.close(); } catch (IOException ignored) { }
                }, "openhouse close socket");
                g.setDaemon(true);
                g.start();
            }

            if (!opened && pc != null)
                sendSignal(Json.map("type", "CANDIDATE", "dst", room, "payload",
                        Json.map("candidate", Json.map("candidate", "", "sdpMid", "0", "sdpMLineIndex", 0),
                                 "type", "data", "connectionId", cid, "bye", Boolean.TRUE)));
            final boolean wasOpen = opened;

            Thread t = new Thread(() -> {
                try { RTCDataChannel ch = dc; if (ch != null) { ch.unregisterObserver(); ch.close(); } } catch (Throwable ignored) { }
                try { if (pc != null) pc.close(); } catch (Throwable ignored) { }
                if (wasOpen && tcp != null) out("CLOSED " + openCount());
            }, "openhouse close");
            t.setDaemon(true);
            t.start();
        }
    }
}
