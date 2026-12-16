package openhouse.mod.beta.game;

import net.minecraft.client.render.renderer.GLRenderer;
import net.minecraft.client.render.tessellator.TessellatorGeneral;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;

public class ModelRenderer {
    public float rotationPointX, rotationPointY, rotationPointZ;
    public float rotateAngleX, rotateAngleY, rotateAngleZ;
    public boolean mirror, showModel = true, field_2300;
    public boolean compiled;
    public int displayList;
    public int textureOffsetX, textureOffsetY;

    public final List<float[][]> quads = new ArrayList<>();

    public ModelRenderer(int u, int v) { textureOffsetX = u; textureOffsetY = v; }

    public void addBox(float x, float y, float z, int w, int h, int d) { addBox(x, y, z, w, h, d, 0f); }
    public void addBox(float x, float y, float z, int w, int h, int d, float grow) {
        float x1 = x - grow, y1 = y - grow, z1 = z - grow, x2 = x + w + grow, y2 = y + h + grow, z2 = z + d + grow;
        if (mirror) { float t = x2; x2 = x1; x1 = t; }
        float[] v0 = { x1, y1, z1 }, v1 = { x2, y1, z1 }, v2 = { x2, y2, z1 }, v3 = { x1, y2, z1 };
        float[] v4 = { x1, y1, z2 }, v5 = { x2, y1, z2 }, v6 = { x2, y2, z2 }, v7 = { x1, y2, z2 };
        int u = textureOffsetX, v = textureOffsetY;
        quad(v5, v1, v2, v6, u + d + w, v + d, u + d + w + d, v + d + h);
        quad(v0, v4, v7, v3, u, v + d, u + d, v + d + h);
        quad(v5, v4, v0, v1, u + d, v, u + d + w, v + d);
        quad(v2, v3, v7, v6, u + d + w, v, u + d + w + w, v + d);
        quad(v1, v0, v3, v2, u + d, v + d, u + d + w, v + d + h);
        quad(v4, v5, v6, v7, u + d + w + d, v + d, u + d + w + d + w, v + d + h);
    }

    void quad(float[] a, float[] b, float[] c, float[] e, int u1, int v1, int u2, int v2) {
        float[][] q = {
            { a[0], a[1], a[2], u2 / 64f, v1 / 32f }, { b[0], b[1], b[2], u1 / 64f, v1 / 32f },
            { c[0], c[1], c[2], u1 / 64f, v2 / 32f }, { e[0], e[1], e[2], u2 / 64f, v2 / 32f } };
        if (mirror) { float[][] r = new float[4][]; for (int i = 0; i < 4; i++) r[i] = q[3 - i]; q = r; }
        quads.add(q);
    }

    public void setRotationPoint(float x, float y, float z) { rotationPointX = x; rotationPointY = y; rotationPointZ = z; }

    public static final float DEG = 57.29578f;
    public void render(float s) {
        if (field_2300 || !showModel) return;
        Matrix4f m = GLRenderer.modelM4f();
        Matrix4f keep = new Matrix4f(m);
        m.translate(rotationPointX * s, rotationPointY * s, rotationPointZ * s);
        if (rotateAngleZ != 0) m.rotateZ(rotateAngleZ);
        if (rotateAngleY != 0) m.rotateY(rotateAngleY);
        if (rotateAngleX != 0) m.rotateX(rotateAngleX);
        draw(s);
        m.set(keep);
    }
    public void renderWithRotation(float s) {
        if (field_2300 || !showModel) return;
        Matrix4f m = GLRenderer.modelM4f();
        Matrix4f keep = new Matrix4f(m);
        m.translate(rotationPointX * s, rotationPointY * s, rotationPointZ * s);
        if (rotateAngleY != 0) m.rotateY(rotateAngleY);
        if (rotateAngleX != 0) m.rotateX(rotateAngleX);
        if (rotateAngleZ != 0) m.rotateZ(rotateAngleZ);
        draw(s);
        m.set(keep);
    }

    public void postRender(float s) {
        if (field_2300 || !showModel) return;
        Matrix4f m = GLRenderer.modelM4f();
        m.translate(rotationPointX * s, rotationPointY * s, rotationPointZ * s);
        if (rotateAngleZ != 0) m.rotateZ(rotateAngleZ);
        if (rotateAngleY != 0) m.rotateY(rotateAngleY);
        if (rotateAngleX != 0) m.rotateX(rotateAngleX);
    }

    public void compileDisplayList(float s) { displayList = openhouse.mod.beta.client.GL11.list(() -> draw(s)); compiled = true; }

    public static boolean square;
    void draw(float s) {
        if (quads.isEmpty()) return;
        TessellatorGeneral t = GLRenderer.getTessellator();
        t.startDrawingQuads();
        for (float[][] q : quads) {

            float ax = q[1][0] - q[0][0], ay = q[1][1] - q[0][1], az = q[1][2] - q[0][2];
            float bx = q[1][0] - q[2][0], by = q[1][1] - q[2][1], bz = q[1][2] - q[2][2];
            float nx = by * az - bz * ay, ny = bz * ax - bx * az, nz = bx * ay - by * ax;
            float l = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
            if (l > 0) t.setNormal(nx / l, ny / l, nz / l);
            for (float[] c : q) t.addVertexWithUV(c[0] * s, c[1] * s, c[2] * s, c[3], square ? c[4] / 2 : c[4]);
        }
        t.draw();
    }
}
