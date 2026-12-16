package openhouse.mod.beta.game;

public class TextureWatchFX extends TextureFX {
    public Minecraft mc;
    public int[] watchIconImageData, dialImageData;
    public double field_1440, field_1441;

    public TextureWatchFX(Minecraft m) { super(70); mc = m; tileImage = 1; }
    @Override public void onTick() {
        if (watchIconImageData == null) { watchIconImageData = picture(); dialImageData = mc.field_2814.method_1092("/misc/dial.png"); }
        double to = 0;
        if (mc.field_2804 != null && mc.field_2806 != null) {
            to = -mc.field_2804.getCelestialAngle(1f) * Math.PI * 2;
            if (openhouse.mod.beta.SWorld.get_worldProvider(mc.field_2804).isNether) to = Math.random() * Math.PI * 2;
        }
        field_1441 = (field_1441 + turn(to - field_1440) * 0.1) * 0.8;
        field_1440 += field_1441;
        double sin = Math.sin(field_1440), cos = Math.cos(field_1440);
        for (int i = 0; i < 256; i++) {
            int c = watchIconImageData[i], r = c >> 16 & 255, b = c & 255;
            if (r == b && (c >> 8 & 255) == 0 && b > 0 && dialImageData.length >= 256) {
                double x = -(i % 16 / 15.0 - 0.5), y = i / 16 / 15.0 - 0.5;
                int d = dialImageData[((int) ((x * cos + y * sin + 0.5) * 16) & 15) + ((int) ((y * cos - x * sin + 0.5) * 16) & 15) * 16];
                put(i, (d >> 16 & 255) * r / 255, (d >> 8 & 255) * r / 255, (d & 255) * r / 255, d >>> 24);
            } else argb(i, c);
        }
    }
}
