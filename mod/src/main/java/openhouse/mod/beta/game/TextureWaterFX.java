package openhouse.mod.beta.game;

public class TextureWaterFX extends TextureFX {
    public float[] field_2566 = new float[256], field_2567 = new float[256], field_2568 = new float[256], field_2569 = new float[256];
    public int tickCounter = 0;

    public TextureWaterFX() { super(205); }
    @Override public void onTick() {
        boolean f = this instanceof TextureWaterFlowFX;
        tickCounter++;
        for (int x = 0; x < 16; x++) for (int y = 0; y < 16; y++) {
            float s = 0f;
            for (int k = -1; k <= 1; k++) s += f ? field_2566[x + (y + k - 1 & 15) * 16] : field_2566[(x + k & 15) + y * 16];
            field_2567[x + y * 16] = s / (f ? 3.2f : 3.3f) + field_2568[x + y * 16] * 0.8f;
        }
        for (int i = 0; i < 256; i++) {
            field_2568[i] = Math.max(0f, field_2568[i] + field_2569[i] * 0.05f);
            field_2569[i] -= f ? 0.3f : 0.1f;
            if (Math.random() < (f ? 0.2 : 0.05)) field_2569[i] = 0.5f;
        }
        float[] t = field_2567; field_2567 = field_2566; field_2566 = t;
        for (int i = 0; i < 256; i++) {
            float v = Math.max(0f, Math.min(1f, field_2566[f ? i - tickCounter * 16 & 255 : i]));
            v *= v;
            put(i, (int) (32f + v * 32f), (int) (50f + v * 64f), 255, (int) (146f + v * 50f));
        }
    }
}
