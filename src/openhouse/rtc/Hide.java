package openhouse.rtc;

import dev.onvoid.webrtc.RTCIceCandidate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Consumer;

final class Hide {

    static final boolean STRANGER = System.getenv("OPENHOUSE_TEST_STRANGER") != null;
    final Consumer<RTCIceCandidate> out;
    final boolean first_theirs;
    final List<RTCIceCandidate> held = new ArrayList<>(), inside = new ArrayList<>(), vpns = new ArrayList<>();
    final Set<String> my_pub = new HashSet<>(), their_pub = new HashSet<>(), their_vpn = new HashSet<>();
    boolean heard, same_net, gathered;

    Hide(boolean first_theirs, Consumer<RTCIceCandidate> out) { this.first_theirs = first_theirs; this.out = out; }

    void mine(RTCIceCandidate c) {
        List<RTCIceCandidate> go = new ArrayList<>();
        synchronized (this) {
            String[] f = fields(c.sdp);
            if (f != null) {
                String type = type(f);
                if ("srflx".equals(type)) my_pub.add(f[4].toLowerCase(Locale.ROOT));
                String v = "host".equals(type) ? vpn(f[4]) : null;
                if (v != null && first_theirs && !same_net && !their_vpn.contains(v)) vpns.add(c);
                else if (v == null && "host".equals(type) && inside(f[4])) inside.add(c);
                else hold_or(go, strip(c, f));
            } else hold_or(go, c);
            same_check(go);
        }
        send(go);
    }

    void theirs(String sdp) {
        List<RTCIceCandidate> go = new ArrayList<>();
        synchronized (this) {
            String[] f = fields(sdp);
            if (f != null && "srflx".equals(type(f))) their_pub.add(f[4].toLowerCase(Locale.ROOT));
            if (!heard) { heard = true; go.addAll(held); held.clear(); }
            String v = f != null && "host".equals(type(f)) ? vpn(f[4]) : null;
            if (v != null && their_vpn.add(v)) {
                for (java.util.Iterator<RTCIceCandidate> it = vpns.iterator(); it.hasNext(); ) {
                    RTCIceCandidate c = it.next();
                    String[] g = fields(c.sdp);
                    if (g != null && v.equals(vpn(g[4]))) { go.add(c); it.remove(); }
                }
            }
            same_check(go);
        }
        send(go);
    }

    void gathered() {
        List<RTCIceCandidate> go = new ArrayList<>();
        synchronized (this) {
            gathered = true;
            same_check(go);
        }
        send(go);
    }

    private void hold_or(List<RTCIceCandidate> go, RTCIceCandidate c) {
        if (first_theirs && !heard) held.add(c); else go.add(c);
    }

    private void same_check(List<RTCIceCandidate> go) {
        if (!same_net) {
            boolean shared = false;
            for (String a : my_pub) if (their_pub.contains(a) && !STRANGER) shared = true;
            same_net = shared || (gathered && my_pub.isEmpty());
        }
        if (!same_net) return;
        for (RTCIceCandidate c : inside) hold_or(go, c);
        for (RTCIceCandidate c : vpns) hold_or(go, c);
        inside.clear();
        vpns.clear();
    }

    private void send(List<RTCIceCandidate> go) { for (RTCIceCandidate c : go) out.accept(c); }

    static String[] fields(String sdp) {
        if (sdp == null) return null;
        String s = sdp.startsWith("a=") ? sdp.substring(2) : sdp;
        if (!s.startsWith("candidate:")) return null;
        String[] f = s.trim().split(" +");
        return f.length >= 8 && "typ".equals(f[6]) ? f : null;
    }
    static String type(String[] f) { return f[7]; }

    static RTCIceCandidate strip(RTCIceCandidate c, String[] f) {
        String s = strip_raddr(c.sdp, f);
        return s == c.sdp ? c : new RTCIceCandidate(c.sdpMid, c.sdpMLineIndex, s);
    }
    static String strip_raddr(String sdp, String[] f) {
        for (int i = 8; i + 1 < f.length; i++) {
            if (!"raddr".equals(f[i])) continue;
            String zero = f[i + 1].indexOf(':') >= 0 ? "::" : "0.0.0.0";
            if (f[i + 1].equals(zero)) return sdp;
            String[] g = f.clone();
            g[i + 1] = zero;
            if (i + 3 < g.length && "rport".equals(g[i + 2])) g[i + 3] = "0";
            String s = String.join(" ", g);
            return sdp.startsWith("a=") ? "a=" + s : s;
        }
        return sdp;
    }

    static String sdp(String text) {
        if (text == null || text.indexOf("a=candidate:") < 0) return text;
        StringBuilder b = new StringBuilder(text.length());
        for (String line : text.split("\r\n", -1)) {
            String[] f = fields(line);
            if (f != null && "host".equals(type(f)) && inside(f[4])) continue;
            if (b.length() > 0) b.append("\r\n");
            b.append(f != null ? strip_raddr(line, f) : line);
        }
        return b.toString();
    }

    static boolean inside(String a) {
        a = a.toLowerCase(Locale.ROOT);
        if (a.endsWith(".local")) return false;
        if (a.indexOf(':') >= 0) {
            if (a.startsWith("[")) a = a.substring(1);
            return a.startsWith("fe8") || a.startsWith("fe9") || a.startsWith("fea") || a.startsWith("feb")
                    || a.startsWith("fc") || a.startsWith("fd")
                    || vpn(a) != null
                    || a.startsWith("::ffff:") && inside(a.substring(7));
        }
        String[] p = a.split("\\.");
        if (p.length != 4) return false;
        int o0, o1;
        try { o0 = Integer.parseInt(p[0]); o1 = Integer.parseInt(p[1]); } catch (NumberFormatException e) { return false; }
        return o0 == 10 || o0 == 127 || (o0 == 172 && o1 >= 16 && o1 <= 31) || (o0 == 192 && o1 == 168)
                || (o0 == 169 && o1 == 254) || vpn(a) != null;
    }

    static String vpn(String a) {
        a = a.toLowerCase(Locale.ROOT);
        if (a.startsWith("2620:9b:")) return "hamachi6";
        if (a.startsWith("fd7a:115c:a1e0:")) return "tailscale6";
        if (a.indexOf(':') >= 0 || a.endsWith(".local")) return null;
        String[] p = a.split("\\.");
        if (p.length != 4) return null;
        try {
            int o0 = Integer.parseInt(p[0]), o1 = Integer.parseInt(p[1]);
            return o0 == 25 ? "hamachi" : o0 == 26 ? "radmin" : o0 == 100 && o1 >= 64 && o1 <= 127 ? "tailscale" : null;
        } catch (NumberFormatException e) { return null; }
    }
}
