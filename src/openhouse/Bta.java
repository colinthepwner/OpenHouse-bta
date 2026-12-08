package openhouse;

public final class Bta {
    private Bta() { }

    public static final class V {
        public final String name;
        public final int proto, fam;
        public final boolean old_text;
        public final String server_sha;
        String url;
        V(String name, int proto, int fam, boolean old_text, String server_sha) {
            this.name = name; this.proto = proto; this.fam = fam; this.old_text = old_text; this.server_sha = server_sha;
        }
        V(String name, int proto, int fam, boolean old_text, String server_sha, String url) { this(name, proto, fam, old_text, server_sha); this.url = url; }
        public String server_url() { return url != null ? url : nightly() ? DL + "nightly/" + name + "/server.jar" : DL + "release/v" + name + "/server.jar"; }

        public boolean nightly() { return name.matches(DATE); }
        public boolean beta() { return fam == 173; }
        public boolean is8() { return fam == 8; }
        @Override public String toString() { return name; }
    }

    public static final V[] ALL = {
        new V("8.0.1", 32769, 8, false, "8a148b80ee71f54c328a5a0b9d4859ed6ff5310d3317405a14e74357da940106"),
        new V("8.0", 32768, 8, false, "f8fb1e85c98462cb3e57a46b856f4b27183a719d6170faabcd6129f73df212b2"),
        new V("7.3_04", 29444, 7, false, "7bc8509b735e8dc952a3c20d1ad9fb4f1132137fe506ad42cfb751b037dcc767"),
        new V("7.3_03", 29443, 7, false, "5a70980e2c05453d190edbb70e92cc9298d8b49739cc4acd3dc6eed50b9fc541"),
        new V("7.3_02", 29442, 7, false, "33695b09f8ab881705d677ed8bede6628d99ea20c8542c1a39e4bf5e1b76449f"),
        new V("7.3_01", 29441, 7, false, "22dfe11a42e385ef297c0617dbec09df7859dbc86b3449028e6e32e745d1f426"),
        new V("7.3", 29472, 7, true, "8bf680219b4f5e4233ac1456f5ba4d6e72ae90412f10602fdb75f4f6e7baa5f3"),
        new V("7.2_01", 29184, 72, true, "a633edbe5e621d2348f085abab6f401dab51fdaa5401c144bad887ac324e9521"),
        new V("7.2", 29184, 72, true, "85427a7c9b0b948ff1b2e90631ac20e4a0f8f373b21d15b8eebccfe0e8394ad7"),
        new V("7.1_01", 28928, 72, true, "34afc18288b145dde27bb5920bb13181b4d371ab8c399356d48d23b79a406cbe"),
        new V("7.1", 28928, 72, true, "c9968ecc2a5a2fa6f1aec1f48ba1f267f4f7eae538c495c9ddfde681e7e0eabd"),

        new V("b1.7.3", 14, 173, true, "033a127e4a25a60b038f15369c89305a3d53752242a1cff11ae964954e79ba4d", "https://files.betacraft.uk/server-archive/beta/b1.7.3.jar"),
    };

    static final String DL = "https://downloads.betterthanadventure.net/bta-server/";
    static final String DATE = "\\d{4}-\\d{2}-\\d{2}";

    static final String NIGHTLY_FROM = "2026-07-26";

    public static V byName(String name) {
        if (name == null) return null;
        String n = name.trim();
        for (V v : ALL) if (v.name.equals(n)) return v;

        for (V v : ALL) if (fabric(v.name).equals(n)) return v;

        if (n.startsWith("1.0.0-beta.7.3")) return byName("b1.7.3");
        return newer(n, 0);
    }

    static final java.util.Map<String, V> NEWER = new java.util.concurrent.ConcurrentHashMap<>();
    static V newer(String name, int proto) {
        if (name != null && name.matches(DATE)) {

            if (name.compareTo(NIGHTLY_FROM) < 0) return null;
            return NEWER.computeIfAbsent("n" + name, k -> new V(name, 0, ALL[0].fam, false, null));
        }
        if (name != null) {
            String n = name.replaceAll("^1\\.0\\.0-beta\\.", "");
            if (!n.matches("\\d+\\.\\d+(\\.\\d+)?(_\\d+)?") || cmp(n, ALL[0].name) <= 0) return null;
            return NEWER.computeIfAbsent("n" + n, k -> new V(n, 0, ALL[0].fam, false, null));
        }
        if (proto <= ALL[0].proto || proto > 0xFFFF) return null;
        return NEWER.computeIfAbsent("p" + proto, k -> new V("newer than " + ALL[0].name + " (protocol " + proto + ")", proto, ALL[0].fam, false, null));
    }

    static int cmp(String a, String b) {
        String[] x = a.replace('_', '.').split("\\."), y = b.replace('_', '.').split("\\.");
        for (int i = 0; i < Math.max(x.length, y.length); i++) {
            int p = i < x.length ? Integer.parseInt(x[i]) : 0, q = i < y.length ? Integer.parseInt(y[i]) : 0;
            if (p != q) return Integer.compare(p, q);
        }
        return 0;
    }

    static String fabric(String n) { return n.replaceAll("_0?(\\d+)$", ".$1").replaceAll("^(\\d+\\.\\d+)$", "$1.0"); }

    public static V byProto(int proto) {
        for (V v : ALL) if (v.proto == proto) return v;
        return newer(null, proto);
    }

    static final int[][] LACK_80 = { { 1118, 490 }, { 1119, 490 }, { 1128, 470 }, { 1129, 470 } };
    static final int[][] LACK_801 = { { 288, 280 } };
    static final int[][] LACK_731 = { { 471, 470 }, { 472, 470 }, { 493, 491 }, { 713, 710 }, { 714, 711 }, { 16549, 16451 } };
    static final int[][] LACK_730 = { { 471, 470 }, { 472, 470 }, { 493, 491 }, { 713, 710 }, { 714, 711 }, { 16549, 16451 },
            { 1004, 156 }, { 1005, 156 }, { 1006, 156 }, { 1007, 156 }, { 1050, 173 }, { 1051, 173 }, { 1052, 173 }, { 1053, 173 } };

    static final int[][] LACK_72 = {
        { 45, 800 },
        { 134, 133 },
        { 192, 190 },
        { 232, 1 },
        { 233, 1 },
        { 261, 1 },
        { 354, 350 },
        { 364, 360 },
        { 374, 370 },
        { 384, 380 },
        { 394, 390 },
        { 404, 400 },
        { 414, 410 },
        { 471, 470 },
        { 472, 470 },
        { 493, 491 },
        { 524, 520 },
        { 525, 520 },
        { 561, 560 },
        { 574, 571 },
        { 598, 592 },
        { 599, 593 },
        { 713, 710 },
        { 714, 711 },
        { 793, 790 },
        { 802, 11 },
        { 803, 800 },
        { 804, 131 },
        { 805, 144 },
        { 806, 141 },
        { 807, 156 },
        { 808, 161 },
        { 809, 173 },
        { 811, 810 },
        { 852, 850 },
        { 853, 851 },
        { 866, 800 },
        { 892, 80 },
        { 1004, 156 },
        { 1005, 156 },
        { 1006, 156 },
        { 1007, 156 },
        { 1050, 173 },
        { 1051, 173 },
        { 1052, 173 },
        { 1053, 173 },
        { 16537, 16458 },
        { 16538, 16479 },
        { 16549, 16451 },
    };

    static final int[][] LACK_71 = {
        { 44, 40 },
        { 45, 800 },
        { 111, 70 },
        { 134, 133 },
        { 174, 173 },
        { 175, 173 },
        { 176, 161 },
        { 177, 173 },
        { 192, 190 },
        { 232, 1 },
        { 233, 1 },
        { 261, 1 },
        { 286, 280 },
        { 287, 280 },
        { 299, 290 },
        { 300, 290 },
        { 318, 310 },
        { 319, 310 },
        { 332, 331 },
        { 333, 331 },
        { 334, 330 },
        { 335, 330 },
        { 354, 350 },
        { 364, 360 },
        { 374, 370 },
        { 384, 380 },
        { 394, 390 },
        { 404, 400 },
        { 414, 410 },
        { 471, 470 },
        { 472, 470 },
        { 493, 491 },
        { 524, 520 },
        { 525, 520 },
        { 561, 560 },
        { 573, 570 },
        { 574, 571 },
        { 594, 590 },
        { 595, 591 },
        { 596, 590 },
        { 597, 591 },
        { 598, 592 },
        { 599, 593 },
        { 601, 600 },
        { 631, 60 },
        { 632, 60 },
        { 713, 710 },
        { 714, 711 },
        { 793, 790 },
        { 802, 11 },
        { 803, 800 },
        { 804, 131 },
        { 805, 144 },
        { 806, 141 },
        { 807, 156 },
        { 808, 161 },
        { 809, 173 },
        { 811, 810 },
        { 841, 840 },
        { 852, 850 },
        { 853, 851 },
        { 865, 860 },
        { 866, 800 },
        { 892, 80 },
        { 1000, 156 },
        { 1001, 141 },
        { 1002, 156 },
        { 1003, 144 },
        { 1004, 156 },
        { 1005, 156 },
        { 1006, 156 },
        { 1007, 156 },
        { 1050, 173 },
        { 1051, 173 },
        { 1052, 173 },
        { 1053, 173 },
        { 16532, 16452 },
        { 16533, 16452 },
        { 16534, 16415 },
        { 16535, 16482 },
        { 16536, 16408 },
        { 16537, 16458 },
        { 16538, 16479 },
        { 16549, 16451 },
    };
    static int[][] lacks(int proto) {
        V v = byProto(proto);
        if (v == null) return new int[0][];
        switch (v.name) {
            case "8.0": return LACK_80;
            case "8.0.1": return LACK_801;
            case "7.3_01": return LACK_731;
            case "7.3": return LACK_730;
            case "7.2_01": case "7.2": return LACK_72;
            case "7.1_01": case "7.1": return LACK_71;
            default: return new int[0][];
        }
    }

    public static int fit(int proto, int id) {
        for (int[] l : lacks(proto)) if (l[0] == id) return l[1];
        return id;
    }

    public static boolean gap(int a, int b) { return !java.util.Arrays.deepEquals(lacks(a), lacks(b)); }

    public static int old(int proto) { V v = byProto(proto); return v == null || v.fam != 72 ? 0 : v.proto == 28928 ? 71 : 72; }

    public static int dfam(int proto) { int f = fam(proto); return f == 72 ? 7 : f; }

    public static final String[] BIOMES_71 = {"nether.nether","overworld.birch_forest","overworld.boreal_forest","overworld.desert","overworld.forest","overworld.glacier","overworld.grasslands","overworld.hell","overworld.meadow","overworld.outback","overworld.outback.grassy","overworld.plains","overworld.rainforest","overworld.retro","overworld.seasonal_forest","overworld.shrubland","overworld.swampland","overworld.swampland.muddy","overworld.taiga","overworld.tundra","paradise.paradise"};
    public static String[] biomes(int proto) { return old(proto) == 71 ? BIOMES_71 : null; }

    public static boolean has_world(int proto, String key) { return fam(proto) != 72 || !key.endsWith("skyblock"); }

    public static boolean has_cmd_tree(int proto) { V v = byProto(proto); return v != null && v.fam == 8 && v.proto > ALL[0].proto; }

    static volatile V latest;
    static volatile boolean latest_done;
    public static V latest_release() {
        if (latest_done) return latest;
        V got = null;
        try {
            java.net.HttpURLConnection c = (java.net.HttpURLConnection) new java.net.URL(DL + "release/versions.json").openConnection();
            c.setConnectTimeout(4000); c.setReadTimeout(4000);
            c.setRequestProperty("User-Agent", "OpenHouse");
            String body;
            try (java.io.InputStream in = c.getInputStream()) { java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream(); byte[] buf = new byte[4096]; for (int k; (k = in.read(buf)) > 0 && bo.size() < 1 << 20; ) bo.write(buf, 0, k); body = new String(bo.toByteArray(), java.nio.charset.StandardCharsets.UTF_8); }
            got = newest_in(body);
        } catch (Exception | Error e) { got = null; }
        latest = got;
        latest_done = true;
        return got;
    }

    static V newest_in(String body) {
        V got = null;
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("\"v([0-9][0-9._]*)\"").matcher(body);
        while (m.find()) {
            V v = newer(m.group(1), 0);
            if (v != null && (got == null || cmp(v.name, got.name) > 0)) got = v;
        }
        return got;
    }

    static final java.util.concurrent.atomic.AtomicBoolean latest_asked = new java.util.concurrent.atomic.AtomicBoolean();
    public static V latest_known() {
        if (!latest_done && latest_asked.compareAndSet(false, true)) {
            Thread t = new Thread(Bta::latest_release, "openhouse-bta-releases");
            t.setDaemon(true);
            t.start();
        }
        return latest;
    }

    public static int fam(int proto) { V v = byProto(proto); return v == null ? 0 : v.fam; }
    public static boolean known(int proto) { return byProto(proto) != null; }
    public static String nameOf(int proto) { V v = byProto(proto); return v == null ? "protocol " + proto : v.name; }
}
