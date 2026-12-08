package openhouse.rtc;

import openhouse.Json;
import dev.onvoid.webrtc.RTCIceServer;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

final class Ice {

    static final String URL_ = env("OPENHOUSE_TURN", "https://oh-signal.mcre.workers.dev/turn");
    static final long FRESH_MS = 6L * 3600 * 1000;
    static final long RETRY_MS = 60000;

    static volatile List<RTCIceServer> turn = new ArrayList<RTCIceServer>();
    static volatile long got, tried;
    static String said;
    static final Object lock = new Object();

    static String env(String k, String d) { String s = System.getenv(k); return s != null && !s.isEmpty() ? s : d; }

    static ArrayList<RTCIceServer> servers() {
        ArrayList<RTCIceServer> out = new ArrayList<RTCIceServer>();
        RTCIceServer stun = new RTCIceServer();

        stun.urls = Arrays.asList("stun:stun.cloudflare.com:3478", "stun:stun.l.google.com:19302");
        out.add(stun);
        out.addAll(turn);
        return out;
    }

    static boolean hasRelay() { return !turn.isEmpty(); }

    static void fetch(java.util.function.Consumer<String> log) {
        if ("off".equals(URL_)) return;
        synchronized (lock) { fetch_locked(log); }
    }

    static void keep_fresh(final java.util.function.Consumer<String> log) {
        Thread t = new Thread(new Runnable() { public void run() {
            while (true) {
                fetch(log);
                try { Thread.sleep(hasRelay() ? 30 * 60000L : RETRY_MS); } catch (InterruptedException e) { return; }
            }
        } }, "openhouse relay logins");
        t.setDaemon(true);
        t.start();
    }

    private static void fetch_locked(java.util.function.Consumer<String> log) {
        long now = System.currentTimeMillis();
        if (!turn.isEmpty() && now - got < FRESH_MS) return;
        if (now - tried < RETRY_MS) return;
        tried = now;
        try {
            HttpURLConnection c = (HttpURLConnection) new URL(URL_).openConnection();
            c.setConnectTimeout(5000);
            c.setReadTimeout(5000);
            c.setRequestProperty("User-Agent", "openhouse");
            if (c.getResponseCode() != 200) { fail(log, "relay logins: HTTP " + c.getResponseCode()); return; }
            ByteArrayOutputStream b = new ByteArrayOutputStream();
            try (InputStream in = c.getInputStream()) {
                byte[] buf = new byte[4096];
                int n;
                while ((n = in.read(buf)) > 0 && b.size() < 65536) b.write(buf, 0, n);
            }
            String body = new String(b.toByteArray(), StandardCharsets.UTF_8);

            if (!body.trim().startsWith("{")) { fail(log, "relay logins: the matchmaking worker has no relay yet (old worker)"); return; }
            List<RTCIceServer> got_ = parse(body);
            if (got_.isEmpty()) { fail(log, "relay logins: none in the answer"); return; }
            synchronized (lock) { turn = got_; got = System.currentTimeMillis(); }
            said = null;
            log.accept("relay ready (" + got_.get(0).urls.size() + " ways in)");
        } catch (Exception e) {
            fail(log, "relay logins: " + openhouse.Rtc.why(e));
        }
    }
    static void fail(java.util.function.Consumer<String> log, String why) { if (!why.equals(said)) log.accept(why); said = why; }

    static List<RTCIceServer> parse(String text) {
        List<RTCIceServer> out = new ArrayList<RTCIceServer>();
        Map<String, Object> m = Json.obj(Json.parse(text));
        Object arr = m == null ? null : m.get("iceServers");
        if (!(arr instanceof List)) return out;
        for (Object o : (List<?>) arr) {
            Map<String, Object> s = Json.obj(o);
            if (s == null) continue;
            String user = Json.str(s.get("username")), cred = Json.str(s.get("credential"));
            if (user == null || cred == null) continue;
            List<String> urls = new ArrayList<String>();
            Object u = s.get("urls");
            if (u instanceof String) urls.add((String) u);
            else if (u instanceof List) for (Object x : (List<?>) u) if (x instanceof String) urls.add((String) x);
            List<String> keep = new ArrayList<String>();
            for (String x : urls) if ((x.startsWith("turn:") || x.startsWith("turns:")) && !x.contains(":53?") && !x.endsWith(":53")) keep.add(x);
            if (keep.isEmpty()) continue;
            RTCIceServer t = new RTCIceServer();
            t.urls = keep;
            t.username = user;
            t.password = cred;
            out.add(t);
        }
        return out;
    }
}
