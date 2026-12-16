package openhouse.mod.beta.client;

import net.minecraft.client.render.Lighting;
import net.minecraft.client.render.renderer.BlendFactor;
import net.minecraft.client.render.renderer.CompareFunc;
import net.minecraft.client.render.renderer.DrawMode;
import net.minecraft.client.render.renderer.FrontFace;
import net.minecraft.client.render.renderer.GLRenderer;
import net.minecraft.client.render.renderer.Shaders;
import net.minecraft.client.render.renderer.State;
import net.minecraft.client.render.shader.Shader;
import net.minecraft.client.render.tessellator.TessellatorGeneral;
import net.minecraft.client.render.tessellator.TessellatorShader;
import net.minecraft.client.render.texture.stitcher.TextureRegistry;
import openhouse.mod.beta.game.Tessellator;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector4f;
import org.lwjgl.opengl.GL41;

public final class Pack {
    private Pack() { }

    static final boolean ON = !openhouse.gate.Gate.v7();
    static final int MAX = 1 << 15;
    static final State[] ST = { State.BLEND, State.CULL_FACE, State.DEPTH_TEST, State.SCISSOR_TEST, State.POLYGON_OFFSET_FILL, State.LINE_SMOOTH };

    static final class Look {
        boolean tex, lit, mask;
        int id, st;
        byte rgba;
        float alpha, strength, off_f, off_u;
        BlendFactor s, d;
        CompareFunc depth;
        FrontFace front;
        final Vector4f[] sun = { new Vector4f(), new Vector4f(), new Vector4f(), new Vector4f(), new Vector4f() };
        final Matrix4f turn = new Matrix4f();

        static Vector4f[] suns() {
            Lighting.LightSource a = GLRenderer.globalGetLight0(), b = GLRenderer.globalGetLight1();
            SUNS[0] = GLRenderer.globalGetLightModelAmbient(); SUNS[1] = a.position; SUNS[2] = a.diffuse; SUNS[3] = b.position; SUNS[4] = b.diffuse;
            return SUNS;
        }
        private static final Vector4f[] SUNS = new Vector4f[5];
        static int states() { int o = 0; for (int i = 0; i < ST.length; i++) if (GLRenderer.isStateEnabled(ST[i])) o |= 1 << i; return o; }

        void now(boolean t, int i) {
            tex = t; id = i; st = states(); lit = GLRenderer.globalGetLightEnabled(); mask = GLRenderer.getDepthMask(); rgba = GLRenderer.getColorMask();
            alpha = GLRenderer.getAlphaTest(); strength = GLRenderer.getLightMapStrength(); off_f = GLRenderer.getPolygonFactor(); off_u = GLRenderer.getPolygonUnits();
            s = GLRenderer.getBlendSFactor(); d = GLRenderer.getBlendDFactor(); depth = GLRenderer.getDepthFunc(); front = GLRenderer.getFrontFace();
            Vector4f[] l = suns();
            for (int k = 0; k < l.length; k++) sun[k].set(l[k]);
            turn.set(GLRenderer.globalGetNormalTransformMatrix());
        }
        boolean still(boolean t, int i) {
            if (tex != t || t && id != i || st != states() || lit != GLRenderer.globalGetLightEnabled() || mask != GLRenderer.getDepthMask() || rgba != GLRenderer.getColorMask()
                || alpha != GLRenderer.getAlphaTest() || strength != GLRenderer.getLightMapStrength() || off_f != GLRenderer.getPolygonFactor() || off_u != GLRenderer.getPolygonUnits()
                || s != GLRenderer.getBlendSFactor() || d != GLRenderer.getBlendDFactor() || depth != GLRenderer.getDepthFunc() || front != GLRenderer.getFrontFace()) return false;
            return !lit || suns_still();
        }
        private boolean suns_still() {
            Vector4f[] l = suns();
            for (int k = 0; k < l.length; k++) if (!l[k].equals(sun[k])) return false;
            return turn.equals(GLRenderer.globalGetNormalTransformMatrix());
        }

        void set(Look was) {
            for (int i = 0; i < ST.length; i++) if (((st ^ was.st) >> i & 1) != 0) { if ((st >> i & 1) != 0) GLRenderer.enableState(ST[i]); else GLRenderer.disableState(ST[i]); }
            if (mask != was.mask) GLRenderer.setDepthMask(mask);
            if (rgba != was.rgba) GLRenderer.setColorMask((rgba & 8) != 0, (rgba & 4) != 0, (rgba & 2) != 0, (rgba & 1) != 0);
            if (off_f != was.off_f || off_u != was.off_u) GLRenderer.setPolygonOffset(off_f, off_u);
            if (s != was.s || d != was.d) GLRenderer.setBlendFunc(s, d);
            if (depth != was.depth) GLRenderer.setDepthFunc(depth);
            if (front != was.front) GLRenderer.setFrontFace(front);
            GLRenderer.setAlphaTest(alpha);
            GLRenderer.setLightMapStrength(strength);
            GLRenderer.globalSetLightEnabled(lit);
            Vector4f[] l = suns();
            for (int k = 0; k < l.length; k++) l[k].set(sun[k]);
            GLRenderer.globalGetNormalTransformMatrix().set(turn);
        }
    }

    static TessellatorShader out;
    static final Look at = new Look(), cur = new Look();
    static final Matrix4f keep = new Matrix4f();

    static int cnt;

    static boolean takes(Tessellator t) {
        return ON && Brush.deep > 0 && (t.drawMode == 7 || t.drawMode == 8) && (GLRenderer.textureM4f().properties() & Matrix4fc.PROPERTY_IDENTITY) != 0
            && (GLRenderer.modelM4f().properties() & Matrix4fc.PROPERTY_AFFINE) != 0;
    }
    static void add(Tessellator t, boolean tex, int id, int page) {
        if (cnt > 0 && (cnt > MAX || !at.still(tex, id))) flush();
        if (cnt == 0) {
            if (out == null) out = new TessellatorShader("openhouse beta pack", 1 << 20);
            at.now(tex, id);
            out.startDrawing(DrawMode.QUADS);
        }
        Matrix4f m = GLRenderer.modelM4f();
        int gl = GLRenderer.getLightIndex() & 255, col = GLRenderer.getColor(), n = t.vertexCount;
        if (t.drawMode == 8) for (int i = 0; i + 3 < n; i += 2) { put(t, i, m, gl, col); put(t, i + 1, m, gl, col); put(t, i + 3, m, gl, col); put(t, i + 2, m, gl, col); }
        else for (int i = 0; i + 3 < n; i += 4) if (page < 0 || t.dat[i * 4 + 3] == page) for (int k = i; k < i + 4; k++) put(t, k, m, gl, col);
    }
    private static void put(Tessellator t, int i, Matrix4f m, int gl, int col) {
        int d = i * 4, p = i * 5, l = t.dat[d + 2];
        out.setColor1i(t.hasColor ? t.dat[d] : col);
        if (at.tex) out.setTextureUV(t.pos[p + 3], t.pos[p + 4]);
        out.setLightmapCoord1i(l < 0 ? gl : l);
        if (at.lit) turn(m, t.hasNormals ? t.dat[d + 1] : GL11.normal); else out.setNormal(0f, 1f, 0f);
        float x = (float) t.pos[p], y = (float) t.pos[p + 1], z = (float) t.pos[p + 2];
        out.addVertex(m.m00() * x + m.m10() * y + m.m20() * z + m.m30(), m.m01() * x + m.m11() * y + m.m21() * z + m.m31(), m.m02() * x + m.m12() * y + m.m22() * z + m.m32());
        cnt++;
    }
    private static void turn(Matrix4f m, int n) {
        float a = (byte) n, b = (byte) (n >> 8), c = (byte) (n >> 16);
        float x = m.m00() * a + m.m10() * b + m.m20() * c, y = m.m01() * a + m.m11() * b + m.m21() * c, z = m.m02() * a + m.m12() * b + m.m22() * c;
        float l = (float) Math.sqrt(x * x + y * y + z * z);
        if (l > 0) { x /= l; y /= l; z /= l; }
        out.setNormal(near(x), near(y), near(z));
    }

    private static float near(float f) { int i = Math.round(f * 127f); return (i + Integer.signum(i) * 0.01f) / 127f; }

    public static boolean any() { return cnt > 0 || sides; }
    public static void flush() {
        if (sides) send();
        if (cnt == 0) return;
        cnt = 0;
        Matrix4f m = GLRenderer.modelM4f();
        keep.set(m);
        Shader sh = GLRenderer.getShader();
        int col = GLRenderer.getColor(), tex = at.tex ? Pages.on() : 0;
        cur.now(false, 0);
        try {
            m.identity();
            at.set(cur);
            GLRenderer.setShader(at.tex ? Shaders.WORLD : Shaders.COLOR_WORLD);
            GLRenderer.setColor1i(-1);
            if (tex != at.id && at.tex) GL41.glBindTexture(GL41.GL_TEXTURE_2D, at.id);
            out.draw();
        } finally {
            out.drawing = false;
            if (tex != at.id && at.tex) GL41.glBindTexture(GL41.GL_TEXTURE_2D, tex);
            GLRenderer.setColor1i(col);
            GLRenderer.setShader(sh);
            cur.set(at);
            m.set(keep);
        }
    }

    static boolean sides;
    static TessellatorShader slab;
    static final Look side = new Look(), then = new Look();
    static final Matrix4f place = new Matrix4f(), back = new Matrix4f();
    static int tint;
    static Shader by;

    static void item(Tessellator t) {
        Matrix4f m = GLRenderer.modelM4f();
        if (any() && (cnt > 0 || tint != GLRenderer.getColor() || by != GLRenderer.getShader() || !place.equals(m) || !side.still(true, 0))) flush();
        if (!sides) {
            if (slab == null) slab = new TessellatorShader("openhouse beta item", 1 << 18);
            side.now(true, 0); place.set(m); tint = GLRenderer.getColor(); by = GLRenderer.getShader();
            slab.startDrawingQuads();
            sides = true;
        }
        TessellatorGeneral was = Brush.out;
        Brush.out = slab;
        try { Brush.mesh(t, true); } finally { Brush.out = was; }
    }
    private static void send() {
        sides = false;
        Matrix4f m = GLRenderer.modelM4f();
        back.set(m);
        Shader sh = GLRenderer.getShader();
        int col = GLRenderer.getColor();
        then.now(true, 0);
        try {
            m.set(place);
            side.set(then);
            GLRenderer.setShader(by);
            GLRenderer.setColor1i(tint);
            TextureRegistry.worldAtlas.bind();
            slab.draw();
        } finally {
            slab.drawing = false;
            GLRenderer.setColor1i(col);
            GLRenderer.setShader(sh);
            then.set(side);
            m.set(back);
        }
    }
}
