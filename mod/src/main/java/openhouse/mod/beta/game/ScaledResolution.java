package openhouse.mod.beta.game;

public class ScaledResolution {
    public int scaledWidth;
    public int scaledHeight;
    public double field_2389;
    public double field_2390;
    public int scaleFactor;

    public ScaledResolution(GameSettings gs, int w, int h) {

        scaleFactor = Minecraft.gui_scale(w, h);
        if (scaleFactor <= 0) {
            int max = gs == null || gs.guiScale == 0 ? 1000 : gs.guiScale;
            for (scaleFactor = 1; scaleFactor < max && w / (scaleFactor + 1) >= 320 && h / (scaleFactor + 1) >= 240; ) scaleFactor++;
        }
        field_2389 = (double) w / scaleFactor;
        field_2390 = (double) h / scaleFactor;
        scaledWidth = (int) Math.ceil(field_2389);
        scaledHeight = (int) Math.ceil(field_2390);
    }
    public int getScaledWidth() { return scaledWidth; }
    public int getScaledHeight() { return scaledHeight; }
}
