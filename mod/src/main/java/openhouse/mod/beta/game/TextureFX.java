package openhouse.mod.beta.game;

public class TextureFX {
    public byte[] imageData = new byte[1024];
    public int iconIndex;
    public boolean anaglyphEnabled = false;
    public int textureId = 0, tileSize = 1, tileImage = 0;

    public TextureFX(int slot) { iconIndex = slot; }
    public void onTick() { }

    void put(int i, int r, int g, int b, int a) {
        if (anaglyphEnabled) { int x = (r * 30 + g * 59 + b * 11) / 100, y = (r * 30 + g * 70) / 100; b = (r * 30 + b * 70) / 100; r = x; g = y; }
        i *= 4;
        imageData[i] = (byte) r; imageData[i + 1] = (byte) g; imageData[i + 2] = (byte) b; imageData[i + 3] = (byte) a;
    }
    void argb(int i, int c) { put(i, c >> 16 & 255, c >> 8 & 255, c & 255, c >>> 24); }

    int[] picture() {
        int[] px = new int[256];
        if (openhouse.mod.beta.Beta.server()) return px;
        try { openhouse.mod.beta.client.Pages.image(tileImage == 1 ? "/gui/items.png" : "/terrain.png").getRGB(iconIndex % 16 * 16, iconIndex / 16 * 16, 16, 16, px, 0, 16); }
        catch (java.io.IOException ignored) { }
        return px;
    }
    static double turn(double d) {
        while (d < -Math.PI) d += Math.PI * 2;
        while (d >= Math.PI) d -= Math.PI * 2;
        return Math.max(-1, Math.min(1, d));
    }
    public void bindImage(RenderEngine re) { re.bindTexture(re.getTexture(tileImage == 1 ? "/gui/items.png" : "/terrain.png")); }
}
