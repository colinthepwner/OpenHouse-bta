package openhouse.mod.beta.client;

public final class GLU {
    private GLU() { }
    public static void gluPerspective(float fov, float aspect, float near, float far) { GL11.m().perspective((float) Math.toRadians(fov), aspect, near, far); }
    public static void gluLookAt(float ex, float ey, float ez, float cx, float cy, float cz, float ux, float uy, float uz) { GL11.m().lookAt(ex, ey, ez, cx, cy, cz, ux, uy, uz); }
    public static void gluOrtho2D(float l, float r, float b, float t) { GL11.m().ortho(l, r, b, t, -1f, 1f); }
    public static String gluErrorString(int e) { return "GL error " + e; }
}
