package openhouse.mod.beta.game;

import openhouse.mod.beta.Light;

public class Tessellator {
    public static Tessellator instance = new Tessellator(2097152);
    public static boolean convertQuadsToTriangles = false, tryVBO = false;

    public double[] pos = new double[5 * 256];
    public int[] dat = new int[4 * 256];
    public int vertexCount, drawMode, color = -1, normal, light = -1, page;
    public double textureU, textureV, xOffset, yOffset, zOffset;
    public boolean hasColor, hasTexture, hasNormals, isColorDisabled, isDrawing;

    public Tessellator(int size) { }
    public Tessellator() { }

    public void draw() {
        if (!isDrawing) {

            if (openhouse.mod.beta.Light.on()) { reset(); return; }
            throw new IllegalStateException("Not tesselating!");
        }
        isDrawing = false;
        try { if (vertexCount > 0 && !openhouse.mod.beta.Beta.server()) openhouse.mod.beta.client.Brush.flush(this); }
        finally { reset(); }
    }
    public void reset() { vertexCount = 0; hasColor = hasTexture = hasNormals = isColorDisabled = false; isDrawing = false; page = 0; }

    public Tessellator copy() {
        Tessellator c = new Tessellator(0);
        c.pos = java.util.Arrays.copyOf(pos, vertexCount * 5); c.dat = java.util.Arrays.copyOf(dat, vertexCount * 4);
        c.vertexCount = vertexCount; c.drawMode = drawMode; c.hasColor = hasColor; c.hasTexture = hasTexture; c.hasNormals = hasNormals;
        return c;
    }

    public void startDrawingQuads() { startDrawing(7); }
    public void startDrawing(int mode) {
        if (isDrawing) {
            if (!openhouse.mod.beta.Light.on()) throw new IllegalStateException("Already tesselating!");
            draw();
        }
        isDrawing = true;
        vertexCount = 0;
        drawMode = mode;
        hasColor = hasTexture = hasNormals = isColorDisabled = false;
        page = 0;
        color = -1;
        light = -1;
    }

    public void setTextureUV(double u, double v) { hasTexture = true; textureU = u; textureV = v; }
    public void setColorOpaque_F(float r, float g, float b) { setColorRGBA_F(r, g, b, 1f); }
    public void setColorRGBA_F(float r, float g, float b, float a) { setColorRGBA((int) (r * 255f), (int) (g * 255f), (int) (b * 255f), (int) (a * 255f)); }
    public void setColorOpaque(int r, int g, int b) { setColorRGBA(r, g, b, 255); }
    static int clamp(int v) { return v < 0 ? 0 : Math.min(v, 255); }
    public void setColorRGBA(int r, int g, int b, int a) {
        if (isColorDisabled) return;
        r = clamp(r); g = clamp(g); b = clamp(b); a = clamp(a);
        hasColor = true;
        color = a << 24 | r << 16 | g << 8 | b;
        light = !Light.on() ? -1 : openhouse.mod.beta.client.Brush.chunk() ? Light.of_mesh(r == 255 ? 1 : 0, g == 255 ? 1 : 0, b == 255 ? 1 : 0) : Light.of(r == 255 ? 1 : 0, g == 255 ? 1 : 0, b == 255 ? 1 : 0);
    }
    public void setColorOpaque_I(int c) { setColorOpaque(c >> 16 & 255, c >> 8 & 255, c & 255); }
    public void setColorRGBA_I(int c, int a) { setColorRGBA(c >> 16 & 255, c >> 8 & 255, c & 255, a); }
    public void disableColor() { isColorDisabled = true; }
    public void setNormal(float x, float y, float z) {
        hasNormals = true;
        normal = ((byte) (int) (x * 127f) & 255) | ((byte) (int) (y * 127f) & 255) << 8 | ((byte) (int) (z * 127f) & 255) << 16;
    }
    public void setTranslationD(double x, double y, double z) { xOffset = x; yOffset = y; zOffset = z; }
    public void setTranslationF(float x, float y, float z) { xOffset += x; yOffset += y; zOffset += z; }

    public void addVertexWithUV(double x, double y, double z, double u, double v) { setTextureUV(u, v); addVertex(x, y, z); }
    public void addVertex(double x, double y, double z) {
        int p = vertexCount * 5, d = vertexCount * 4;
        if (p + 5 > pos.length) { pos = java.util.Arrays.copyOf(pos, pos.length * 2); dat = java.util.Arrays.copyOf(dat, dat.length * 2); }
        pos[p] = x + xOffset; pos[p + 1] = y + yOffset; pos[p + 2] = z + zOffset;
        pos[p + 3] = textureU; pos[p + 4] = textureV;
        dat[d] = hasColor ? color : -1; dat[d + 1] = hasNormals ? normal : 0; dat[d + 2] = hasColor ? light : -1; dat[d + 3] = page;
        vertexCount++;
    }
}
