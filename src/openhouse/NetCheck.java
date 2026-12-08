package openhouse;

import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.HttpURLConnection;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.URL;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Properties;

public final class NetCheck {
    private NetCheck() { }

    public static final class Result {
        public final List<String> codes = new ArrayList<>();
        public final List<String> notes = new ArrayList<>();
        public boolean bad() { for (String c : codes) if (!c.equals("relay") && !c.equals("strict")) return true; return false; }

        public String sig() { List<String> s = new ArrayList<>(codes); s.remove("strict"); return String.join(",", s); }
    }

    public static volatile Result result;
    static volatile Thread running;

    public static synchronized void startInBackground() {
        if (running != null && running.isAlive()) return;
        result = null;
        Thread t = new Thread(() -> {
            Result r;
            try { r = run(); } catch (Throwable e) { r = new Result(); r.notes.add("check failed: " + Rtc.why(e)); }
            result = r;
            final Result fr = r;
            try { OhCrash.section("Network check", () -> (fr.codes.isEmpty() ? "fine" : String.join(", ", fr.codes)) + "\n" + String.join("\n", fr.notes)); } catch (Throwable ignored) { }
            try { OhCrash.note("network check: " + (r.codes.isEmpty() ? "fine" : String.join(",", r.codes))); } catch (Throwable ignored) { }
        }, "OpenHouse network check");
        t.setDaemon(true);
        running = t;
        t.start();
    }

    static Result run() throws Exception {
        Result r = new Result();

        String fake = System.getenv("OPENHOUSE_TEST_NETCHECK");
        if (fake != null) {
            for (String c : fake.split(",")) if (!c.trim().isEmpty()) r.codes.add(c.trim());
            r.notes.add("faked (OPENHOUSE_TEST_NETCHECK)");
            if (!fake.isEmpty()) Thread.sleep(800);
            return r;
        }
        if (sac()) r.codes.add("sac");
        int s1 = http(Rtc.SIGNALS[0].replace("wss://", "https://").replaceAll("/peerjs\\?.*", "/peerjs/id"));
        int s2 = http(Rtc.SIGNALS[1].replace("wss://", "https://").replaceAll("/peerjs\\?.*", "/peerjs/id"));
        r.notes.add("matchmaking: peerjs " + s1 + ", backup " + s2);
        boolean any_web = s1 > 0 || s2 > 0 || http("https://github.com/") > 0 || tcp("1.1.1.1", 443);
        if (!any_web) { r.codes.add(0, "offline"); return r; }
        if (s1 != 200 && s2 != 200) r.codes.add(0, "matchmaking");

        String[] mapped = stun(new String[][] { { "stun.cloudflare.com", "3478" }, { "stun.l.google.com", "19302" } });
        r.notes.add("stun: " + Arrays.toString(mapped));
        boolean udp = mapped[0] != null || mapped[1] != null;
        if (mapped[0] != null && mapped[1] != null && !port(mapped[0]).equals(port(mapped[1]))) r.codes.add("strict");
        if (!udp) {
            String relay = relay_tls();
            r.notes.add("relay over tls 443: " + relay);
            if (relay.equals("ok")) r.codes.add("relay");
            else if (!relay.startsWith("unknown")) r.codes.add("blocked");
            else r.codes.add("relay");
        }

        if (r.bad()) r.codes.remove("relay");
        return r;
    }

    static String port(String hostport) { return hostport.substring(hostport.lastIndexOf(':') + 1); }

    static int http(String url) {
        try {
            HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
            c.setConnectTimeout(5000);
            c.setReadTimeout(5000);
            c.setRequestProperty("User-Agent", "openhouse");
            int code = c.getResponseCode();
            c.disconnect();
            return code;
        } catch (Exception e) {
            return -1;
        }
    }

    static boolean tcp(String host, int port) {
        try (Socket s = new Socket()) { s.connect(new InetSocketAddress(host, port), 4000); return true; } catch (Exception e) { return false; }
    }

    static final int MAGIC = 0x2112A442;

    static String[] stun(String[][] servers) {
        String[] out = new String[servers.length];
        try (DatagramSocket s = new DatagramSocket()) {
            s.setSoTimeout(700);
            InetSocketAddress[] to = new InetSocketAddress[servers.length];
            byte[][] tids = new byte[servers.length][12];
            for (int i = 0; i < servers.length; i++) {
                try { to[i] = new InetSocketAddress(InetAddress.getByName(servers[i][0]), Integer.parseInt(servers[i][1])); } catch (Exception ignored) { }
                new SecureRandom().nextBytes(tids[i]);
            }
            for (int tries = 0; tries < 4; tries++) {
                for (int i = 0; i < servers.length; i++) {
                    if (out[i] != null || to[i] == null) continue;
                    ByteBuffer b = ByteBuffer.allocate(20).putShort((short) 1).putShort((short) 0).putInt(MAGIC).put(tids[i]);
                    s.send(new DatagramPacket(b.array(), 20, to[i]));
                }
                long until = System.currentTimeMillis() + 700;
                while (System.currentTimeMillis() < until) {
                    DatagramPacket p = new DatagramPacket(new byte[1024], 1024);
                    try { s.receive(p); } catch (java.net.SocketTimeoutException e) { break; }
                    byte[] d = Arrays.copyOf(p.getData(), p.getLength());
                    for (int i = 0; i < servers.length; i++)
                        if (d.length >= 20 && Arrays.equals(Arrays.copyOfRange(d, 8, 20), tids[i])) out[i] = mapped(d);
                }
                boolean all = true;
                for (int i = 0; i < servers.length; i++) if (out[i] == null && to[i] != null) all = false;
                if (all) break;
            }
        } catch (Exception ignored) { }
        return out;
    }

    static String mapped(byte[] d) {
        int ln = ((d[2] & 0xff) << 8) | (d[3] & 0xff);
        for (int i = 20; i + 4 <= 20 + ln && i + 4 <= d.length; ) {
            int t = ((d[i] & 0xff) << 8) | (d[i + 1] & 0xff), l = ((d[i + 2] & 0xff) << 8) | (d[i + 3] & 0xff);
            if ((t == 0x0020 || t == 0x0001) && l >= 8 && i + 12 <= d.length) {
                int port = ((d[i + 6] & 0xff) << 8) | (d[i + 7] & 0xff);
                byte[] ip = Arrays.copyOfRange(d, i + 8, i + 12);
                if (t == 0x0020) {
                    port ^= MAGIC >>> 16;
                    for (int k = 0; k < 4; k++) ip[k] ^= (byte) (MAGIC >>> (24 - 8 * k));
                }
                return (ip[0] & 0xff) + "." + (ip[1] & 0xff) + "." + (ip[2] & 0xff) + "." + (ip[3] & 0xff) + ":" + port;
            }
            i += 4 + l + ((4 - l % 4) % 4);
        }
        return "?";
    }

    static String relay_tls() {
        String host = null, user = null, pass = null;
        int port = 443;
        try {
            HttpURLConnection c = (HttpURLConnection) new URL(env("OPENHOUSE_TURN", "https://oh-signal.mcre.workers.dev/turn")).openConnection();
            c.setConnectTimeout(5000);
            c.setReadTimeout(5000);
            c.setRequestProperty("User-Agent", "openhouse");
            if (c.getResponseCode() != 200) return "unknown (logins: HTTP " + c.getResponseCode() + ")";
            ByteArrayOutputStream b = new ByteArrayOutputStream();
            try (InputStream in = c.getInputStream()) { byte[] buf = new byte[4096]; for (int n; (n = in.read(buf)) > 0 && b.size() < 65536; ) b.write(buf, 0, n); }
            Map<String, Object> m = Json.obj(Json.parse(new String(b.toByteArray(), StandardCharsets.UTF_8)));
            Object arr = m == null ? null : m.get("iceServers");
            if (arr instanceof List) for (Object o : (List<?>) arr) {
                Map<String, Object> s = Json.obj(o);
                if (s == null || Json.str(s.get("username")) == null) continue;
                Object u = s.get("urls");
                List<Object> urls = u instanceof List ? new ArrayList<Object>((List<?>) u) : new ArrayList<Object>(Arrays.asList(u));
                for (Object x : urls) {
                    String url = String.valueOf(x);
                    if (url.startsWith("turns:") && url.contains(":443")) {
                        String hp = url.substring(6, url.indexOf('?') > 0 ? url.indexOf('?') : url.length());
                        host = hp.substring(0, hp.lastIndexOf(':'));
                        user = Json.str(s.get("username"));
                        pass = Json.str(s.get("credential"));
                    }
                }
            }
        } catch (Exception e) {
            return "unknown (logins: " + Rtc.why(e) + ")";
        }
        if (host == null) return "unknown (no tls 443 relay in the logins)";
        try (Socket raw = new Socket()) {
            raw.connect(new InetSocketAddress(host, port), 5000);
            javax.net.ssl.SSLSocket s = (javax.net.ssl.SSLSocket) ((javax.net.ssl.SSLSocketFactory) javax.net.ssl.SSLSocketFactory.getDefault()).createSocket(raw, host, port, true);
            s.setSoTimeout(5000);
            s.startHandshake();
            OutputStream o = s.getOutputStream();
            DataInputStream in = new DataInputStream(s.getInputStream());
            byte[] proto = attr(0x0019, new byte[] { 17, 0, 0, 0 });
            o.write(msg(0x0003, rnd12(), Arrays.asList(proto), null));
            byte[] r1 = read(in);
            Map<Integer, byte[]> a = attrs(r1);
            byte[] realm = a.get(0x0014), nonce = a.get(0x0015);
            if (realm == null || nonce == null) return "no 401 from the relay";
            byte[] key = MessageDigest.getInstance("MD5").digest((user + ":" + new String(realm, StandardCharsets.UTF_8) + ":" + pass).getBytes(StandardCharsets.UTF_8));
            o.write(msg(0x0003, rnd12(), Arrays.asList(proto, attr(0x0006, user.getBytes(StandardCharsets.UTF_8)), attr(0x0014, realm), attr(0x0015, nonce)), key));
            byte[] r2 = read(in);
            int type = ((r2[0] & 0xff) << 8) | (r2[1] & 0xff);
            return type == 0x0103 ? "ok" : "refused (type " + Integer.toHexString(type) + ")";
        } catch (Exception e) {
            return "failed: " + Rtc.why(e);
        }
    }

    static String env(String k, String d) { String s = System.getenv(k); return s != null && !s.isEmpty() ? s : d; }
    static byte[] rnd12() { byte[] b = new byte[12]; new SecureRandom().nextBytes(b); return b; }

    static byte[] attr(int t, byte[] v) {
        int pad = (4 - v.length % 4) % 4;
        ByteBuffer b = ByteBuffer.allocate(4 + v.length + pad).putShort((short) t).putShort((short) v.length).put(v);
        return b.array();
    }

    static byte[] msg(int type, byte[] tid, List<byte[]> attrs, byte[] key) throws Exception {
        ByteArrayOutputStream body = new ByteArrayOutputStream();
        for (byte[] x : attrs) body.write(x);
        if (key != null) {
            byte[] hdr = ByteBuffer.allocate(20).putShort((short) type).putShort((short) (body.size() + 24)).putInt(MAGIC).put(tid).array();
            javax.crypto.Mac mac = javax.crypto.Mac.getInstance("HmacSHA1");
            mac.init(new javax.crypto.spec.SecretKeySpec(key, "HmacSHA1"));
            mac.update(hdr);
            mac.update(body.toByteArray());
            body.write(attr(0x0008, mac.doFinal()));
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.write(ByteBuffer.allocate(20).putShort((short) type).putShort((short) body.size()).putInt(MAGIC).put(tid).array());
        body.writeTo(out);
        return out.toByteArray();
    }

    static byte[] read(DataInputStream in) throws Exception {
        byte[] h = new byte[20];
        in.readFully(h);
        int ln = ((h[2] & 0xff) << 8) | (h[3] & 0xff);
        byte[] all = Arrays.copyOf(h, 20 + ln);
        in.readFully(all, 20, ln);
        return all;
    }

    static Map<Integer, byte[]> attrs(byte[] d) {
        Map<Integer, byte[]> out = new java.util.HashMap<>();
        int ln = ((d[2] & 0xff) << 8) | (d[3] & 0xff);
        for (int i = 20; i + 4 <= 20 + ln; ) {
            int t = ((d[i] & 0xff) << 8) | (d[i + 1] & 0xff), l = ((d[i + 2] & 0xff) << 8) | (d[i + 3] & 0xff);
            if (i + 4 + l > d.length) break;
            out.put(t, Arrays.copyOfRange(d, i + 4, i + 4 + l));
            i += 4 + l + ((4 - l % 4) % 4);
        }
        return out;
    }

    static boolean sac() {
        if (!System.getProperty("os.name", "").toLowerCase(java.util.Locale.ROOT).contains("win")) return false;
        try {
            Process p = new ProcessBuilder("reg", "query", "HKLM\\SYSTEM\\CurrentControlSet\\Control\\CI\\Policy", "/v", "VerifiedAndReputablePolicyState").redirectErrorStream(true).start();
            ByteArrayOutputStream b = new ByteArrayOutputStream();
            try (InputStream in = p.getInputStream()) { byte[] buf = new byte[1024]; for (int n; (n = in.read(buf)) > 0; ) b.write(buf, 0, n); }
            p.waitFor();
            String s = new String(b.toByteArray(), StandardCharsets.UTF_8);
            return s.matches("(?s).*VerifiedAndReputablePolicyState\\s+REG_DWORD\\s+0x1\\b.*");
        } catch (Exception e) {
            return false;
        }
    }

    public static boolean shouldShow(File gameDir, Result r) {
        File f = new File(new File(gameDir, "openhouse"), "netcheck.properties");
        Properties p = new Properties();
        if (f.isFile()) try (InputStream in = new FileInputStream(f)) { p.load(in); } catch (Exception ignored) { }
        String sig = r.sig(), had = p.getProperty("shown", "");
        if (sig.isEmpty()) {
            if (!had.isEmpty()) { p.remove("shown"); save(f, p); }
            return false;
        }
        if (sig.equals(had) && System.getenv("OPENHOUSE_TEST_NETCHECK") == null) return false;
        p.setProperty("shown", sig);
        save(f, p);
        return true;
    }

    static void save(File f, Properties p) {
        f.getParentFile().mkdirs();
        try (OutputStream o = new FileOutputStream(f)) { p.store(o, "OpenHouse network check (what was last shown)"); } catch (Exception ignored) { }
    }
}
