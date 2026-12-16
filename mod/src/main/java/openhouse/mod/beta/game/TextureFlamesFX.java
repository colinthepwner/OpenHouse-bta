package openhouse.mod.beta.game;

public class TextureFlamesFX extends TextureFX {
    public float[] field_2459 = new float[320], field_2460 = new float[320];

    public TextureFlamesFX(int n) { super(31 + n * 16); }
    @Override public void onTick() {
        for (int x = 0; x < 16; x++) for (int y = 0; y < 20; y++) {
            int n = 18;
            float s = field_2459[x + (y + 1) % 20 * 16] * n;
            for (int a = x - 1; a <= x + 1; a++) for (int b = y; b <= y + 1; b++, n++) if (a >= 0 && a < 16 && b < 20) s += field_2459[a + b * 16];
            field_2460[x + y * 16] = y == 19 ? (float) (Math.random() * Math.random() * Math.random() * 4.0 + Math.random() * 0.1 + 0.2) : s / (n * 1.06f);
        }
        float[] t = field_2460; field_2460 = field_2459; field_2459 = t;
        for (int i = 0; i < 256; i++) {
            float v = Math.max(0f, Math.min(1f, field_2459[i] * 1.8f));
            put(i, (int) (v * 155f + 100f), (int) (v * v * 255f), (int) (Math.pow(v, 10) * 255.0), v < 0.5f ? 0 : 255);
        }
    }
}
