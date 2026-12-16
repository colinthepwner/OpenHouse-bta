package openhouse.mod.beta.game;

public class TextureCompassFX extends TextureFX {
    public Minecraft mc;
    public int[] compassIconImageData;
    public double field_1328, field_1329;

    public TextureCompassFX(Minecraft m) { super(54); mc = m; tileImage = 1; }
    @Override public void onTick() {
        if (compassIconImageData == null) compassIconImageData = picture();
        for (int i = 0; i < 256; i++) argb(i, compassIconImageData[i]);
        double to = 0;
        if (mc.field_2804 != null && mc.field_2806 != null) {
            ChunkCoordinates s = openhouse.mod.beta.SWorld.getSpawnPoint(mc.field_2804);
            to = (mc.field_2806.yRot - 90f) * Math.PI / 180.0 - Math.atan2(s.z - mc.field_2806.z, s.x - mc.field_2806.x);
            if (openhouse.mod.beta.SWorld.get_worldProvider(mc.field_2804).isNether) to = Math.random() * Math.PI * 2;
        }
        field_1329 = (field_1329 + turn(to - field_1328) * 0.1) * 0.8;
        field_1328 += field_1329;
        double sin = Math.sin(field_1328), cos = Math.cos(field_1328);
        for (int k = -4; k <= 4; k++) put((int) (7.5 - sin * k * 0.15) * 16 + (int) (8.5 + cos * k * 0.3), 100, 100, 100, 255);
        for (int k = -8; k <= 16; k++) put((int) (7.5 + cos * k * 0.15) * 16 + (int) (8.5 + sin * k * 0.3), k >= 0 ? 255 : 100, k >= 0 ? 20 : 100, k >= 0 ? 20 : 100, 255);
    }
}
