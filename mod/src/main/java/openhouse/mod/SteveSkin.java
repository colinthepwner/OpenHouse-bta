package openhouse.mod;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import javax.imageio.ImageIO;

public final class SteveSkin {
    private SteveSkin() { }

    public static final String PREFIX = "https://openhouse.invalid/steve/";
    static final boolean ON = !"0".equals(System.getProperty("openhouse.steveskins"));

    static final int[] CHAT = { 0xffffff, 0xffaa00, 0xfc26a3, 0x5ed2ff, 0xfff152, 0x65ea13, 0xff7fec, 0x6e6e6e,
                                0xb3b3b3, 0x09a0ae, 0x7824ff, 0x0d4dff, 0x8f5224, 0x268217, 0xe82020, 0x303030 };

    static final String[] BLOCKS = { "cobbled_stone_mossy", "cobbled_stone_mossy_retro", "brick_polished_stone_mossy", "cobbled_limestone_mossy",
            "cobbled_stone_mossy", "cobbled_stone_mossy_retro", "brick_polished_stone_mossy",
            "cobbled_stone", "cobbled_stone_retro", "brick_stone", "brick_polished_stone", "cobbled_permafrost",
            "cobbled_limestone", "brick_granite" };

    public static boolean ours(String url) { return url != null && url.startsWith(PREFIX); }

    public static String url(String name, int chat_code) {
        try { return PREFIX + (chat_code & 15) + "/" + URLEncoder.encode(name.toLowerCase(Locale.ROOT), "UTF-8") + ".png"; }
        catch (Exception e) { return null; }
    }

    public static int code_for(String name, int chat_color) { return chat_color != 0 ? chat_color & 15 : NameColor.code_of(name); }

    public static String swap_for(String name, int chat_color, String skin_url) {
        if (!ON || name == null || name.isEmpty()) return null;
        if (skin_url == null || ours(skin_url) || is_steve_url(skin_url)) return url(name, code_for(name, chat_color));
        return null;
    }

    static final Map<String, Boolean> steve_urls = new ConcurrentHashMap<>();

    static boolean is_steve_url(String url) {
        Boolean b = steve_urls.get(url);
        if (b != null) return b;
        boolean st = false;
        HttpURLConnection c = null;
        try {
            c = (HttpURLConnection) new URL(url).openConnection();
            c.setConnectTimeout(8000); c.setReadTimeout(8000);
            if (c.getResponseCode() / 100 == 2) {
                try (InputStream in = c.getInputStream()) { st = looks_like_steve(ImageIO.read(in)); }
            } else return false;
        } catch (Exception e) { return false; }
        finally { if (c != null) c.disconnect(); }
        steve_urls.put(url, st);
        return st;
    }

    public static boolean looks_like_steve(BufferedImage im) {
        BufferedImage b = base();
        if (im == null || b == null || im.getWidth() < 32 || im.getHeight() < 16) return false;
        int hit = 0, all = 0;
        int[][] rects = { { 8, 8, 16, 16 }, { 20, 20, 28, 32 }, { 4, 20, 8, 32 }, { 44, 20, 48, 32 } };
        for (int[] r : rects) for (int y = r[1]; y < r[3]; y++) for (int x = r[0]; x < r[2]; x++) {
            int a = b.getRGB(x, y);
            int ix = x * im.getWidth() / 64, iy = y * im.getWidth() / 64;
            if (iy >= im.getHeight()) return false;
            int p = im.getRGB(ix, iy);
            all++;
            if (Math.abs(((a >> 16) & 255) - ((p >> 16) & 255)) < 24 && Math.abs(((a >> 8) & 255) - ((p >> 8) & 255)) < 24 && Math.abs((a & 255) - (p & 255)) < 24) hit++;
        }
        return hit * 100 >= all * 93;
    }

    static volatile BufferedImage base_im;

    static BufferedImage base() {
        BufferedImage b = base_im;
        if (b != null) return b;
        b = read("/assets/minecraft/textures/entity/char/0.png");
        if (b == null) b = read("/mob/char.png");
        if (b == null) return null;
        BufferedImage c = new BufferedImage(b.getWidth(), b.getHeight(), BufferedImage.TYPE_INT_ARGB);
        c.getGraphics().drawImage(b, 0, 0, null);
        return base_im = c;
    }

    static BufferedImage read(String res) {
        InputStream in = null;
        try {
            in = SteveSkin.class.getResourceAsStream(res);
            if (in == null) { ClassLoader cl = Thread.currentThread().getContextClassLoader(); if (cl != null) in = cl.getResourceAsStream(res.substring(1)); }
            return in == null ? null : ImageIO.read(in);
        } catch (Exception e) { return null; }
        finally { try { if (in != null) in.close(); } catch (Exception ignored) { } }
    }

    public static BufferedImage image(String url) {
        String rest = url.substring(PREFIX.length());
        int sl = rest.indexOf('/');
        int code = Integer.parseInt(rest.substring(0, sl));
        String name = rest.substring(sl + 1);
        if (name.endsWith(".png")) name = name.substring(0, name.length() - 4);
        try { name = URLDecoder.decode(name, "UTF-8"); } catch (Exception ignored) { }
        return make(name, code);
    }

    static long seed_of(String name) {
        long h = 0x9E3779B97F4A7C15L;
        for (byte by : name.toLowerCase(Locale.ROOT).getBytes(StandardCharsets.UTF_8)) { h ^= by & 255; h *= 0x100000001B3L; }
        h ^= h >>> 31; h *= 0xBF58476D1CE4E5B9L; h ^= h >>> 29;
        return h;
    }

    public static BufferedImage make(String name, int code) {
        BufferedImage b = base();
        if (b == null) return null;
        int w = b.getWidth(), hgt = b.getHeight();
        BufferedImage out = new BufferedImage(w, hgt, BufferedImage.TYPE_INT_ARGB);
        long seed = seed_of(name);
        java.util.Random rnd = new java.util.Random(seed);
        boolean beard = (seed & 1) == 0;

        int name_rgb = CHAT[code & 15];
        float[] nh = Color.RGBtoHSB((name_rgb >> 16) & 255, (name_rgb >> 8) & 255, name_rgb & 255, null);
        boolean grey = nh[1] < 0.12f;

        float s_sat = nh[1] * (nh[1] > 0.6f ? 0.55f : 0.7f), s_bri = nh[2] < 0.55f ? 0.5f + nh[2] * 0.4f : Math.min(0.82f, nh[2] * 0.85f);
        int shirt = Color.HSBtoRGB(nh[0], s_sat, s_bri);

        float p_hue = grey ? rnd.nextFloat() : (nh[0] + 0.5f) % 1f;
        boolean[] noisy = { false };
        int[] tex = block(seed, noisy);
        if (tex != null) tex = paint(tex, p_hue);
        int[] win = tex != null && !noisy[0] ? best_window(tex) : null;

        float shirt_mean = 0, pants_mean = 0; int ns = 0, np = 0;
        for (int y = 16; y < hgt; y++) for (int x = 0; x < w; x++) {
            int p = b.getRGB(x, y);
            if (is_shirt(p)) { shirt_mean += lum(p); ns++; } else if (is_pants(p)) { pants_mean += lum(p); np++; }
        }
        shirt_mean = ns > 0 ? shirt_mean / ns : 0.5f; pants_mean = np > 0 ? pants_mean / np : 0.25f;
        int plain_pants = Color.HSBtoRGB(p_hue, grey ? 0.3f : 0.45f, 0.42f);

        for (int y = 0; y < hgt; y++) for (int x = 0; x < w; x++) {
            int p = b.getRGB(x, y);
            if ((p >>> 24) == 0 || y < 16) { out.setRGB(x, y, p); continue; }
            if (is_shirt(p)) {
                float r = 1 + (lum(p) / shirt_mean - 1) * 0.85f;
                out.setRGB(x, y, 0xFF000000 | mul(shirt, r));
            } else if (is_pants(p)) {
                int c;
                if (tex == null) c = mul(plain_pants, 1 + (lum(p) / pants_mean - 1) * 0.5f);
                else {

                    boolean left = y >= 48;
                    int u, v;
                    if (win != null) {
                        int lx = x & 3;
                        u = (win[0] + (left ? 3 - lx : lx)) & 15;
                        v = (win[1] + (y >= 30 && y < 32 ? y - 20 : y - (left ? 52 : 20))) & 15;
                    } else { u = left ? 15 - (x & 15) : x & 15; v = (y - (left ? 52 : 20)) & 15; }
                    c = tex[v * 16 + u];
                }
                out.setRGB(x, y, 0xFF000000 | c);
            } else out.setRGB(x, y, p);
        }
        if (w == 64) {

            int tone = SKIN[(int) ((seed >>> 48) % SKIN.length)];
            boolean dark = lum(tone) < 0.4f;
            int hair = hair(out, seed, dark);
            int lip = skin(out, b, tone);
            if (beard) beard(out, hair, lip);
            int eye = stand_out(eye_color(seed, grey ? -1 : nh[0], p_hue, dark), out.getRGB(11, 12), dark);
            for (int[] e : new int[][] { { 10, 12 }, { 13, 12 } }) if (is_iris(b.getRGB(e[0], e[1]))) out.setRGB(e[0], e[1], 0xFF000000 | eye);
        }
        return out;
    }

    static void beard(BufferedImage out, int hair, int lip) {
        int[][] px = { { 10, 14, 86 }, { 11, 14, -1 }, { 12, 14, -1 }, { 13, 14, 90 },
                       { 10, 15, 86 }, { 11, 15, 80 }, { 12, 15, 90 }, { 13, 15, 90 } };
        for (int[] q : px) out.setRGB(q[0], q[1], 0xFF000000 | (q[2] < 0 ? lip : mul(hair, q[2] / 100f)));
    }

    static final int[] HAIR = { 0x291c0c, 0x291c0c, 0x291c0c, 0x1c1612, 0x3a2614, 0x52361c, 0x55301a, 0x5e2e1a, 0x5e4a2c };

    static int hair(BufferedImage out, long seed, boolean dark_skin) {
        int t = dark_skin ? HAIR[(int) ((seed >>> 40) % 5)] : HAIR[(int) ((seed >>> 40) % HAIR.length)];
        if (t == 0x291c0c) return t;
        float fr = ((t >> 16) & 255) / 41f, fg = ((t >> 8) & 255) / 28f, fb = (t & 255) / 12f;
        for (int y = 0; y < 16; y++) for (int x = 0; x < 32; x++) {
            int p = out.getRGB(x, y);
            int r = (p >> 16) & 255, g = (p >> 8) & 255, bl = p & 255;
            if ((p >>> 24) == 0 || lum(p) > 0.22f || !(r > g && g > bl)) continue;
            out.setRGB(x, y, 0xFF000000 | Math.min(255, Math.round(r * fr)) << 16 | Math.min(255, Math.round(g * fg)) << 8 | Math.min(255, Math.round(bl * fb)));
        }
        return t;
    }

    static final int[] SKIN = { 0xc99a7e, 0xb8866a, 0xaa7d66, 0xaa7d66, 0xa07a58, 0x9c6c4e, 0x8a5a3e, 0x6e4430, 0x553222 };

    static int skin(BufferedImage out, BufferedImage b, int t) {
        float fr = ((t >> 16) & 255) / 170f, fg = ((t >> 8) & 255) / 125f, fb = (t & 255) / 102f;
        int lip = 0x8a4c3d;
        if (t == 0xaa7d66) return lip;
        for (int y = 0; y < b.getHeight(); y++) for (int x = 0; x < b.getWidth(); x++) {
            if (!is_skin(b.getRGB(x, y))) continue;
            out.setRGB(x, y, 0xFF000000 | scale(out.getRGB(x, y), fr, fg, fb));
        }
        return scale(lip, fr, fg, fb);
    }

    static boolean is_skin(int p) {
        int r = (p >> 16) & 255, g = (p >> 8) & 255, bl = p & 255;
        float l = lum(p);
        return (p >>> 24) != 0 && r > g && g > bl && r - bl > 30 && l > 0.22f && l < 0.85f;
    }

    static int scale(int c, float fr, float fg, float fb) {
        return Math.min(255, Math.round(((c >> 16) & 255) * fr)) << 16 | Math.min(255, Math.round(((c >> 8) & 255) * fg)) << 8 | Math.min(255, Math.round((c & 255) * fb));
    }

    static final int[] EYES = { 0x3d5e9e, 0x6a8fc4, 0x6b7f94, 0x4e7a3c, 0x7d6a33, 0x9b6b22, 0x6b4224, 0x452a16, 0x523d89 };

    static int eye_color(long seed, float shirt_hue, float pants_hue, boolean dark_skin) {
        long r = seed >>> 20;
        if (dark_skin) return EYES[4 + (int) (r % 4)];
        if (shirt_hue < 0) return EYES[(int) (r % EYES.length)];
        float want = (r & 1) == 0 ? shirt_hue : pants_hue;
        int best = 0, second = 1;
        float bd = 9, sd = 9;
        for (int i = 0; i < EYES.length; i++) {
            int e = EYES[i];
            float[] h = Color.RGBtoHSB((e >> 16) & 255, (e >> 8) & 255, e & 255, null);
            float d = Math.abs(h[0] - want); d = Math.min(d, 1 - d);
            if (d < bd) { sd = bd; second = best; bd = d; best = i; }
            else if (d < sd) { sd = d; second = i; }
        }
        return EYES[((r >>> 1) & 1) == 0 ? best : second];
    }

    static int stand_out(int eye, int skin, boolean dark_skin) {
        if (far(eye, skin)) return eye;
        int best = eye; float bd = -1;
        for (int i = dark_skin ? 4 : 0; i < (dark_skin ? 8 : EYES.length); i++) {
            float d = dist(EYES[i], skin);
            if (d > bd) { bd = d; best = EYES[i]; }
        }
        if (far(best, skin)) return best;
        return lum(best) < lum(skin) ? mul(best, 0.55f) : best;
    }

    static boolean far(int a, int b) { return dist(a, b) >= 70 && Math.abs(lum(a) - lum(b)) >= 0.08f; }

    static float dist(int a, int b) {
        int dr = ((a >> 16) & 255) - ((b >> 16) & 255), dg = ((a >> 8) & 255) - ((b >> 8) & 255), db = (a & 255) - (b & 255);
        return (float) Math.sqrt(dr * dr + dg * dg + db * db);
    }

    static boolean is_iris(int p) {
        int r = (p >> 16) & 255, g = (p >> 8) & 255, bl = p & 255;
        return bl > r + 25 && bl > g + 25 && r < 140;
    }

    static int[] paint(int[] tex, float hue) {

        float mean = 0;
        for (int t : tex) mean += sat(t);
        mean /= tex.length;
        float cut = Math.max(0.14f, mean + 0.1f);
        int coloured = 0;
        for (int t : tex) if (sat(t) > cut) coloured++;
        boolean mossy = coloured >= 16;
        int[] o = new int[tex.length];
        for (int i = 0; i < tex.length; i++) {
            int t = tex[i];
            float[] h = Color.RGBtoHSB((t >> 16) & 255, (t >> 8) & 255, t & 255, null);
            if (mossy && h[1] > cut) o[i] = Color.HSBtoRGB(hue, Math.min(0.75f, Math.max(0.45f, h[1] * 1.4f)), Math.min(1f, h[2] * 0.95f)) & 0xFFFFFF;
            else if (mossy) o[i] = Color.HSBtoRGB(hue, 0.06f, h[2]) & 0xFFFFFF;
            else o[i] = Color.HSBtoRGB(hue, 0.32f, h[2] * 0.95f) & 0xFFFFFF;
        }
        return o;
    }

    static int[] best_window(int[] tex) {
        float mean = 0;
        for (int t : tex) mean += lum(t);
        mean /= tex.length;
        int bx = 0, by = 0; float best = -1;
        for (int oy = 0; oy < 16; oy++) for (int ox = 0; ox < 16; ox++) {
            float sc = 0;
            for (int y = 0; y < 12; y++) for (int x = 0; x < 4; x++) {
                int t = tex[((oy + y) & 15) * 16 + ((ox + x) & 15)];
                sc += Math.abs(lum(t) - mean) + sat(t) * 0.5f;
                if (x > 0) sc += Math.abs(lum(t) - lum(tex[((oy + y) & 15) * 16 + ((ox + x - 1) & 15)])) * 0.5f;
            }
            if (sc > best) { best = sc; bx = ox; by = oy; }
        }
        return new int[] { bx, by };
    }

    static int[] block(long seed, boolean[] noisy) {
        int n = BLOCKS.length, start = (int) ((seed >>> 8) % n);
        if (start < 0) start += n;
        for (int i = 0; i < n; i++) {
            BufferedImage im = read("/assets/minecraft/textures/block/" + BLOCKS[(start + i) % n] + ".png");
            if (im == null) im = read("/assets/minecraft/textures/blocks/" + BLOCKS[(start + i) % n] + ".png");
            if (im == null || im.getWidth() < 16) continue;
            int[] t = new int[256];
            int sc = im.getWidth() / 16;
            for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) t[y * 16 + x] = im.getRGB(x * sc, y * sc);
            noisy[0] = BLOCKS[(start + i) % n].startsWith("cobbled");
            return t;
        }
        return null;
    }

    static boolean is_shirt(int p) {
        int r = (p >> 16) & 255, g = (p >> 8) & 255, bl = p & 255;
        return (p >>> 24) != 0 && r < 24 && Math.abs(g - bl) < 14 && g > 64;
    }

    static boolean is_pants(int p) {
        int r = (p >> 16) & 255, g = (p >> 8) & 255, bl = p & 255;
        return (p >>> 24) != 0 && bl > r + 30 && bl > g + 30;
    }

    static float lum(int p) { return (((p >> 16) & 255) * 0.299f + ((p >> 8) & 255) * 0.587f + (p & 255) * 0.114f) / 255f; }

    static float sat(int p) {
        int r = (p >> 16) & 255, g = (p >> 8) & 255, bl = p & 255;
        int mx = Math.max(r, Math.max(g, bl)), mn = Math.min(r, Math.min(g, bl));
        return mx == 0 ? 0 : (mx - mn) / (float) mx;
    }

    static int mul(int c, float f) {
        int r = Math.min(255, Math.max(0, Math.round(((c >> 16) & 255) * f)));
        int g = Math.min(255, Math.max(0, Math.round(((c >> 8) & 255) * f)));
        int bl = Math.min(255, Math.max(0, Math.round((c & 255) * f)));
        return r << 16 | g << 8 | bl;
    }
}
