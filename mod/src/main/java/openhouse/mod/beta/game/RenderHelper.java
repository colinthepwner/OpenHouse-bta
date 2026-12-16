package openhouse.mod.beta.game;

import net.minecraft.client.render.renderer.GLRenderer;
import openhouse.mod.beta.Beta;

import java.nio.FloatBuffer;

public class RenderHelper {
    public static FloatBuffer field_2521 = GLAllocation.createDirectFloatBuffer(16);
    public static void disableStandardItemLighting() { if (!Beta.server()) GLRenderer.globalSetLightEnabled(false); }
    public static void enableStandardItemLighting() { if (!Beta.server()) GLRenderer.globalSetLightEnabled(true); }
    public static FloatBuffer method_1928(double a, double b, double c, double d) { return method_1929((float) a, (float) b, (float) c, (float) d); }
    public static FloatBuffer method_1929(float a, float b, float c, float d) {
        field_2521.clear();
        field_2521.put(a).put(b).put(c).put(d);
        field_2521.flip();
        return field_2521;
    }
}
