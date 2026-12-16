package openhouse.mod.beta.ml;

import openhouse.mod.beta.game.TextureFX;

import java.awt.image.BufferedImage;

public class ModTextureStatic extends TextureFX {
    private int[] pixels;

    public ModTextureStatic(int slot, int dst, BufferedImage im) { this(slot, 1, dst, im); }
    public ModTextureStatic(int slot, int size, int dst, BufferedImage im) {
        super(slot);
        tileSize = size; tileImage = dst;
        pixels = new int[256];
        int w = im.getWidth(), h = im.getHeight();
        for (int i = 0; i < 256; i++) pixels[i] = im.getRGB((i & 15) * w / 16, (i >> 4) * h / 16);
        update();
    }
    public void update() { paint(pixels, imageData); }
    @Override public void onTick() { }
    static void paint(int[] px, byte[] out) {
        for (int i = 0; i < px.length; i++) {
            out[i * 4] = (byte) (px[i] >> 16); out[i * 4 + 1] = (byte) (px[i] >> 8); out[i * 4 + 2] = (byte) px[i]; out[i * 4 + 3] = (byte) (px[i] >>> 24);
        }
    }

    public static BufferedImage scale2x(BufferedImage im) {
        int w = im.getWidth(), h = im.getHeight();
        BufferedImage o = new BufferedImage(w * 2, h * 2, 2);
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
            int e = im.getRGB(x, y), b = y == 0 ? e : im.getRGB(x, y - 1), d = x == 0 ? e : im.getRGB(x - 1, y), f = x >= w - 1 ? e : im.getRGB(x + 1, y), g = y >= h - 1 ? e : im.getRGB(x, y + 1);
            boolean cut = b != g && d != f;
            o.setRGB(x * 2, y * 2, cut && d == b ? d : e);
            o.setRGB(x * 2 + 1, y * 2, cut && b == f ? f : e);
            o.setRGB(x * 2, y * 2 + 1, cut && d == g ? d : e);
            o.setRGB(x * 2 + 1, y * 2 + 1, cut && g == f ? f : e);
        }
        return o;
    }
}
