package openhouse.mod.beta;

import java.nio.IntBuffer;

public class Cursor {
    public final int w, h, hot_x, hot_y;
    public final int[] px;

    public long at;

    public Cursor(int width, int height, int xHotspot, int yHotspot, int numImages, IntBuffer images, IntBuffer delays) {
        w = width; h = height; hot_x = xHotspot; hot_y = height - 1 - yHotspot;
        px = new int[w * h];
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) px[(h - 1 - y) * w + x] = images.get(images.position() + y * w + x);
    }
    public static int getMinCursorSize() { return 1; }
    public static int getMaxCursorSize() { return 64; }
    public static int getCapabilities() { return 3; }
    public void destroy() { if (at != 0 && !Beta.server()) openhouse.mod.beta.client.Cursors.drop(this); }
}
