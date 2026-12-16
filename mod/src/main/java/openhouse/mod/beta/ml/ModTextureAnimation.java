package openhouse.mod.beta.ml;

import openhouse.mod.beta.game.TextureFX;

import java.awt.image.BufferedImage;

public class ModTextureAnimation extends TextureFX {
    private final int tickRate;
    private final byte[][] images;
    private int index = 0, ticks = 0;

    public ModTextureAnimation(int slot, int dst, BufferedImage im, int rate) { this(slot, 1, dst, im, rate); }
    public ModTextureAnimation(int slot, int size, int dst, BufferedImage im, int rate) {
        super(slot);
        tileSize = size; tileImage = dst; tickRate = rate;
        int w = im.getWidth(), n = im.getHeight() / w;
        if (n <= 0) throw new IllegalArgumentException("source has no complete images");
        images = new byte[n][1024];
        int[] px = new int[256];
        for (int f = 0; f < n; f++) {
            for (int i = 0; i < 256; i++) px[i] = im.getRGB((i & 15) * w / 16, f * w + (i >> 4) * w / 16);
            ModTextureStatic.paint(px, images[f]);
        }
        imageData = images[0];
        ticks = rate;
    }
    @Override public void onTick() {
        if (ticks >= tickRate) {
            if (++index >= images.length) index = 0;
            imageData = images[index];
            ticks = 0;
        }
        ticks++;
    }
}
