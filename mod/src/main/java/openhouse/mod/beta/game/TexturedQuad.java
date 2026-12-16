package openhouse.mod.beta.game;

import net.minecraft.core.util.phys.Vec3;
import openhouse.mod.beta.SVec3;

public class TexturedQuad {
    public PositionTextureVertex[] vertexPositions;
    public int nVertices;
    public boolean invertNormal;
    public TexturedQuad(PositionTextureVertex[] v) { vertexPositions = v; nVertices = v.length; }

    public TexturedQuad(PositionTextureVertex[] v, int u0, int v0, int u1, int v1) {
        this(v);
        float a = 0.0015625f, b = 0.003125f;
        v[0] = v[0].setTexturePosition(u1 / 64f - a, v0 / 32f + b);
        v[1] = v[1].setTexturePosition(u0 / 64f + a, v0 / 32f + b);
        v[2] = v[2].setTexturePosition(u0 / 64f + a, v1 / 32f - b);
        v[3] = v[3].setTexturePosition(u1 / 64f - a, v1 / 32f - b);
    }
    public void flipFace() {
        PositionTextureVertex[] v = new PositionTextureVertex[vertexPositions.length];
        for (int i = 0; i < v.length; i++) v[i] = vertexPositions[v.length - i - 1];
        vertexPositions = v;
    }
    public void draw(Tessellator t, float s) {
        Vec3 a = SVec3.subtract(vertexPositions[1].vector3D, vertexPositions[0].vector3D), b = SVec3.subtract(vertexPositions[1].vector3D, vertexPositions[2].vector3D);
        Vec3 n = SVec3.normalize(SVec3.crossProduct(b, a));
        float f = invertNormal ? -1f : 1f;
        t.startDrawingQuads();
        t.setNormal((float) n.x * f, (float) n.y * f, (float) n.z * f);
        for (int i = 0; i < 4; i++) {
            PositionTextureVertex v = vertexPositions[i];
            t.addVertexWithUV((float) v.vector3D.x * s, (float) v.vector3D.y * s, (float) v.vector3D.z * s, v.texturePositionX, v.texturePositionY);
        }
        t.draw();
    }
}
