package openhouse.mod.beta.game;

public class TextureLavaFX extends TextureFX {
    public float[] field_2701 = new float[256], field_2702 = new float[256], field_2703 = new float[256], field_2704 = new float[256];
    public int down = 0;

    public TextureLavaFX() { super(237); }
    @Override public void onTick() {
        if (this instanceof TextureLavaFlowFX) down++;
        for (int x = 0; x < 16; x++) for (int y = 0; y < 16; y++) {
            float s = 0f;
            int dx = (int) (MathHelper.sin(y * (float) Math.PI * 2f / 16f) * 1.2f), dy = (int) (MathHelper.sin(x * (float) Math.PI * 2f / 16f) * 1.2f), i = x + y * 16;
            for (int a = x - 1; a <= x + 1; a++) for (int b = y - 1; b <= y + 1; b++) s += field_2701[(a + dx & 15) + (b + dy & 15) * 16];
            int r = x + 1 & 15, d = (y + 1 & 15) * 16;
            field_2702[i] = s / 10f + (field_2703[i] + field_2703[r + y * 16] + field_2703[r + d] + field_2703[x + d]) / 4f * 0.8f;
            field_2703[i] = Math.max(0f, field_2703[i] + field_2704[i] * 0.01f);
            field_2704[i] -= 0.06f;
            if (Math.random() < 0.005) field_2704[i] = 1.5f;
        }
        float[] t = field_2702; field_2702 = field_2701; field_2701 = t;
        for (int i = 0; i < 256; i++) {
            float v = Math.max(0f, Math.min(1f, field_2701[i - down / 3 * 16 & 255] * 2f));
            put(i, (int) (v * 100f + 155f), (int) (v * v * 255f), (int) (v * v * v * v * 128f), 255);
        }
    }
}
