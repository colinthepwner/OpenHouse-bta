package openhouse.mod.beta.game;

import java.util.Random;

public class TexturePortalFX extends TextureFX {
    public int portalTickCounter = 0;
    public byte[][] portalTextureData = new byte[32][1024];

    public TexturePortalFX() {
        super(14);
        Random r = new Random(100L);
        for (int n = 0; n < 32; n++) {
            for (int x = 0; x < 16; x++) for (int y = 0; y < 16; y++) {
                float s = 0f;
                for (int k = 0; k < 2; k++) {
                    float a = wrap((x - k * 8) / 8f), b = wrap((y - k * 8) / 8f), d = a * a + b * b;
                    float w = (float) Math.atan2(b, a) + (n / 32f * (float) Math.PI * 2f - d * 10f + k * 2) * (k * 2 - 1);
                    s += (MathHelper.sin(w) + 1f) / 2f / (d + 1f) * 0.5f;
                }
                s += r.nextFloat() * 0.1f;
                put(y * 16 + x, (int) (s * s * 200f + 55f), (int) (s * s * s * s * 255f), (int) (s * 100f + 155f), (int) (s * 100f + 155f));
            }
            System.arraycopy(imageData, 0, portalTextureData[n], 0, 1024);
        }
    }
    static float wrap(float f) { return f < -1f ? f + 2f : f >= 1f ? f - 2f : f; }
    @Override public void onTick() { System.arraycopy(portalTextureData[++portalTickCounter & 31], 0, imageData, 0, 1024); }
}
