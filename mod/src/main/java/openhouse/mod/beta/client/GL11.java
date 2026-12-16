package openhouse.mod.beta.client;

import net.minecraft.client.render.renderer.BlendFactor;
import net.minecraft.client.render.renderer.CompareFunc;
import net.minecraft.client.render.renderer.CullFace;
import net.minecraft.client.render.renderer.FrontFace;
import net.minecraft.client.render.renderer.GLRenderer;
import net.minecraft.client.render.renderer.State;
import openhouse.mod.beta.Beta;
import openhouse.mod.beta.Light;
import openhouse.mod.beta.game.Tessellator;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL41;

import java.nio.ByteBuffer;
import java.nio.DoubleBuffer;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class GL11 {
    private GL11() { }

    static final int MODEL = 0x1700, PROJECTION = 0x1701, TEXTURE = 0x1702;
    static int matrix = MODEL;
    static final Map<Integer, ArrayDeque<Matrix4f>> stacks = new HashMap<>();
    static final ArrayDeque<Matrix4f> models = new ArrayDeque<>(), spare = new ArrayDeque<>();
    static { stacks.put(MODEL, models); }
    static ArrayDeque<Matrix4f> stack() { return matrix == MODEL ? models : stacks.computeIfAbsent(matrix, k -> new ArrayDeque<>()); }
    static Matrix4f m() { if (matrix == PROJECTION) Pack.flush(); return matrix == PROJECTION ? GLRenderer.projectionM4f() : matrix == TEXTURE ? GLRenderer.textureM4f() : GLRenderer.modelM4f(); }
    static boolean tex_on = true;
    static int normal = 127 << 8;

    static List<Runnable> list;
    static int list_id, next_list = 1 << 20;
    static boolean list_runs;
    static final Map<Integer, List<Runnable>> lists = new HashMap<>();

    static final boolean SRV = Beta.server();

    static boolean rec(Runnable r) {
        if (SRV) return true;
        if (list == null) return false;
        list.add(r);
        return !list_runs;
    }
    public static void glNewList(int id, int how) { if (SRV) return; list = new ArrayList<>(); list_id = id; list_runs = how == org.lwjgl.opengl.GL11.GL_COMPILE_AND_EXECUTE; }
    public static void glEndList() { if (list != null) lists.put(list_id, list); list = null; }
    public static void glCallList(int id) {
        if (rec(() -> glCallList(id))) return;
        List<Runnable> l = lists.get(id);
        if (l == null) return;
        List<Runnable> was = list;
        list = null;
        try { for (Runnable r : l) r.run(); } finally { list = was; }
    }
    public static void glCallLists(IntBuffer b) { for (int i = b.position(); i < b.limit(); i++) glCallList(b.get(i)); }
    public static int glGenLists(int n) { int id = next_list; next_list += Math.max(n, 1); return id; }

    public static int list(Runnable r) { int id = glGenLists(1); lists.put(id, java.util.Collections.singletonList(r)); return id; }
    public static void glDeleteLists(int id, int n) { for (int i = 0; i < n; i++) lists.remove(id + i); }
    public static boolean glIsList(int id) { return lists.containsKey(id); }

    public static void glPushMatrix() { if (!rec(GL11::glPushMatrix)) { Matrix4f s = spare.poll(); stack().push((s == null ? new Matrix4f() : s).set(m())); } }
    public static void glPopMatrix() {
        if (rec(GL11::glPopMatrix) || stack().isEmpty()) return;
        Matrix4f s = stack().pop();
        m().set(s);
        spare.push(s);
    }

    static int deep() { return models.size(); }
    static void back_to(int n) { matrix = MODEL; while (models.size() > n) spare.push(models.pop()); tex_on = true; list = null; }

    public static void glTranslatef(float x, float y, float z) { if (!rec(() -> glTranslatef(x, y, z))) m().translate(x, y, z); }
    public static void glTranslated(double x, double y, double z) { glTranslatef((float) x, (float) y, (float) z); }
    public static void glRotatef(float a, float x, float y, float z) {
        if (a == 0 || (x == 0 && y == 0 && z == 0) || rec(() -> glRotatef(a, x, y, z))) return;
        float l = (float) Math.sqrt(x * x + y * y + z * z);
        m().rotate((float) Math.toRadians(a), x / l, y / l, z / l);
    }
    public static void glRotated(double a, double x, double y, double z) { glRotatef((float) a, (float) x, (float) y, (float) z); }
    public static void glScalef(float x, float y, float z) { if (!rec(() -> glScalef(x, y, z))) m().scale(x, y, z); }
    public static void glScaled(double x, double y, double z) { glScalef((float) x, (float) y, (float) z); }

    static Matrix4f fresh() { return matrix == MODEL ? GLRenderer.viewM4f().invert(m()) : m().identity(); }
    public static void glLoadIdentity() { if (!rec(GL11::glLoadIdentity)) fresh(); }
    public static void glMatrixMode(int mode) { if (!rec(() -> glMatrixMode(mode))) matrix = mode; }
    public static void glOrtho(double l, double r, double b, double t, double n, double f) { m().ortho((float) l, (float) r, (float) b, (float) t, (float) n, (float) f); }
    public static void glFrustum(double l, double r, double b, double t, double n, double f) { m().frustum((float) l, (float) r, (float) b, (float) t, (float) n, (float) f); }
    static Matrix4f of(FloatBuffer b) { return new Matrix4f().set(b.position(), b); }
    public static void glMultMatrix(FloatBuffer b) { m().mul(of(b)); }
    public static void glLoadMatrix(FloatBuffer b) { fresh().mul(of(b)); }
    public static void glMultMatrixf(FloatBuffer b) { glMultMatrix(b); }
    public static void glLoadMatrixf(FloatBuffer b) { glLoadMatrix(b); }

    public static void glColor4f(float r, float g, float b, float a) {
        if (rec(() -> glColor4f(r, g, b, a))) return;
        GLRenderer.setColor4f(r, g, b, a);
        if (Light.on()) GLRenderer.setLightmapCoord1i(Light.of(r, g, b));
    }
    public static void glColor3f(float r, float g, float b) { glColor4f(r, g, b, 1f); }
    public static void glColor3d(double r, double g, double b) { glColor4f((float) r, (float) g, (float) b, 1f); }
    public static void glColor4d(double r, double g, double b, double a) { glColor4f((float) r, (float) g, (float) b, (float) a); }
    public static void glColor3ub(byte r, byte g, byte b) { glColor4f((r & 255) / 255f, (g & 255) / 255f, (b & 255) / 255f, 1f); }
    public static void glColor4ub(byte r, byte g, byte b, byte a) { glColor4f((r & 255) / 255f, (g & 255) / 255f, (b & 255) / 255f, (a & 255) / 255f); }
    public static void glColor3b(byte r, byte g, byte b) { glColor4f(r / 127f, g / 127f, b / 127f, 1f); }
    static State state(int cap) {
        if (SRV) return null;
        switch (cap) {
            case org.lwjgl.opengl.GL11.GL_BLEND: return State.BLEND;
            case org.lwjgl.opengl.GL11.GL_CULL_FACE: return State.CULL_FACE;
            case org.lwjgl.opengl.GL11.GL_DEPTH_TEST: return State.DEPTH_TEST;
            case org.lwjgl.opengl.GL11.GL_SCISSOR_TEST: return State.SCISSOR_TEST;
            case org.lwjgl.opengl.GL11.GL_LINE_SMOOTH: return State.LINE_SMOOTH;
            case org.lwjgl.opengl.GL11.GL_POLYGON_OFFSET_FILL: return State.POLYGON_OFFSET_FILL;
            default: return null;
        }
    }
    static void set(int cap, boolean on) {
        if (Brush.chunk()) { Loose.state(cap, on); return; }
        State s = state(cap);
        if (s != null) { if (on) GLRenderer.enableState(s); else GLRenderer.disableState(s); }
        else if (cap == org.lwjgl.opengl.GL11.GL_ALPHA_TEST) GLRenderer.setAlphaTest(on ? 0.1f : 0f);
        else if (cap == org.lwjgl.opengl.GL11.GL_TEXTURE_2D) tex_on = on;
        else if (cap == org.lwjgl.opengl.GL11.GL_LIGHTING) GLRenderer.globalSetLightEnabled(on);
        else if (cap == org.lwjgl.opengl.GL11.GL_FOG) fog(on);
    }

    static net.minecraft.client.render.FogManager.FogState fog_was;
    static void fog(boolean on) {
        if (on == (fog_was == null)) return;
        Pack.flush();
        if (on) { fog_was.copy(GLRenderer.getFogState()); fog_was = null; }
        else { GLRenderer.getFogState().copy(fog_was = new net.minecraft.client.render.FogManager.FogState()); GLRenderer.getFogState().disable(); }
    }
    public static void glEnable(int cap) { if (!rec(() -> glEnable(cap))) set(cap, true); }
    public static void glDisable(int cap) { if (!rec(() -> glDisable(cap))) set(cap, false); }
    public static boolean glIsEnabled(int cap) {
        State s = state(cap);
        if (s != null) return GLRenderer.isStateEnabled(s);
        if (cap == org.lwjgl.opengl.GL11.GL_FOG) return fog_was == null;
        if (cap == org.lwjgl.opengl.GL11.GL_TEXTURE_2D) return tex_on;
        if (cap == org.lwjgl.opengl.GL11.GL_LIGHTING) return GLRenderer.globalGetLightEnabled();
        return cap == org.lwjgl.opengl.GL11.GL_ALPHA_TEST && GLRenderer.getAlphaTest() > 0f;
    }
    static BlendFactor factor(int f) {
        switch (f) {
            case org.lwjgl.opengl.GL11.GL_ZERO: return BlendFactor.ZERO;
            case org.lwjgl.opengl.GL11.GL_ONE: return BlendFactor.ONE;
            case org.lwjgl.opengl.GL11.GL_SRC_COLOR: return BlendFactor.SRC_COLOR;
            case org.lwjgl.opengl.GL11.GL_ONE_MINUS_SRC_COLOR: return BlendFactor.ONE_MINUS_SRC_COLOR;
            case org.lwjgl.opengl.GL11.GL_DST_COLOR: return BlendFactor.DST_COLOR;
            case org.lwjgl.opengl.GL11.GL_ONE_MINUS_DST_COLOR: return BlendFactor.ONE_MINUS_DST_COLOR;
            case org.lwjgl.opengl.GL11.GL_SRC_ALPHA: return BlendFactor.SRC_ALPHA;
            case org.lwjgl.opengl.GL11.GL_ONE_MINUS_SRC_ALPHA: return BlendFactor.ONE_MINUS_SRC_ALPHA;
            case org.lwjgl.opengl.GL11.GL_DST_ALPHA: return BlendFactor.DST_ALPHA;
            case org.lwjgl.opengl.GL11.GL_ONE_MINUS_DST_ALPHA: return BlendFactor.ONE_MINUS_DST_ALPHA;
            default: return BlendFactor.SRC_ALPHA_SATURATE;
        }
    }
    public static void glBlendFunc(int s, int d) {
        if (rec(() -> glBlendFunc(s, d))) return;
        if (Brush.chunk()) { Loose.src = s; Loose.dst = d; } else GLRenderer.setBlendFunc(factor(s), factor(d));
    }
    public static void glDepthMask(boolean on) {
        if (rec(() -> glDepthMask(on))) return;
        if (Brush.chunk()) Loose.depth = on; else GLRenderer.setDepthMask(on);
    }
    public static void glDepthFunc(int f) { if (!rec(() -> glDepthFunc(f))) for (CompareFunc c : CompareFunc.values()) if (c.cap == f) GLRenderer.setDepthFunc(c); }
    public static void glCullFace(int f) { if (rec(() -> glCullFace(f))) return; Pack.flush(); for (CullFace c : CullFace.values()) if (c.cap == f) GLRenderer.setCullFace(c); }
    public static void glFrontFace(int f) { if (!rec(() -> glFrontFace(f))) for (FrontFace c : FrontFace.values()) if (c.cap == f) GLRenderer.setFrontFace(c); }
    public static void glLineWidth(float w) { if (!rec(() -> glLineWidth(w))) GLRenderer.setLineWidth(w); }
    public static void glColorMask(boolean r, boolean g, boolean b, boolean a) { if (!rec(() -> glColorMask(r, g, b, a))) GLRenderer.setColorMask(r, g, b, a); }
    public static void glAlphaFunc(int f, float ref) { if (!rec(() -> glAlphaFunc(f, ref))) GLRenderer.setAlphaTest(ref); }
    public static void glPolygonOffset(float f, float u) { if (!rec(() -> glPolygonOffset(f, u))) GLRenderer.setPolygonOffset(f, u); }
    public static void glNormal3f(float x, float y, float z) {
        if (!rec(() -> glNormal3f(x, y, z))) normal = ((byte) (int) (x * 127f) & 255) | ((byte) (int) (y * 127f) & 255) << 8 | ((byte) (int) (z * 127f) & 255) << 16;
    }
    public static void glNormal3d(double x, double y, double z) { glNormal3f((float) x, (float) y, (float) z); }
    public static void glNormal3b(byte x, byte y, byte z) { glNormal3f(x / 127f, y / 127f, z / 127f); }

    static final class Attr {
        final int col = GLRenderer.getColor(), n = normal, light = GLRenderer.getLightIndex() & 255;
        final State[] st = { State.BLEND, State.CULL_FACE, State.DEPTH_TEST, State.SCISSOR_TEST, State.POLYGON_OFFSET_FILL, State.LINE_SMOOTH };
        final boolean[] on = new boolean[st.length];
        final BlendFactor s = GLRenderer.getBlendSFactor(), d = GLRenderer.getBlendDFactor();
        final float alpha = GLRenderer.getAlphaTest(), width = GLRenderer.getLineWidth();
        final CompareFunc depth = GLRenderer.getDepthFunc();
        final boolean mask = GLRenderer.getDepthMask(), tex = tex_on, lit = GLRenderer.globalGetLightEnabled();
        Attr() { for (int i = 0; i < st.length; i++) on[i] = GLRenderer.isStateEnabled(st[i]); }
        void back() {
            GLRenderer.setColor1i(col); normal = n; GLRenderer.setLightmapCoord1i(light);
            for (int i = 0; i < st.length; i++) if (on[i]) GLRenderer.enableState(st[i]); else GLRenderer.disableState(st[i]);
            GLRenderer.setBlendFunc(s, d); GLRenderer.setAlphaTest(alpha); GLRenderer.setLineWidth(width);
            GLRenderer.setDepthFunc(depth); GLRenderer.setDepthMask(mask); tex_on = tex; GLRenderer.globalSetLightEnabled(lit);
        }
    }
    static final ArrayDeque<Attr> attrs = new ArrayDeque<>();
    public static void glPushAttrib(int mask) { if (!rec(() -> glPushAttrib(mask))) attrs.push(new Attr()); }
    public static void glPopAttrib() { if (!rec(GL11::glPopAttrib) && !attrs.isEmpty()) attrs.pop().back(); }
    public static void glPushClientAttrib(int mask) { }
    public static void glPopClientAttrib() { }

    public static void glShadeModel(int m) { }
    public static void glColorMaterial(int a, int b) { }
    public static void glHint(int a, int b) { }
    public static void glLight(int a, int b, FloatBuffer f) { }
    public static void glLightModel(int a, FloatBuffer f) { }
    public static void glLightModeli(int a, int b) { }
    public static void glMaterial(int a, int b, FloatBuffer f) { }
    public static void glTexEnvi(int a, int b, int c) { }
    public static void glTexEnvf(int a, int b, float c) { }
    public static void glTexEnv(int a, int b, java.nio.FloatBuffer c) { }
    public static void glTexGeni(int a, int b, int c) { }
    public static void glEnableClientState(int a) { }
    public static void glDisableClientState(int a) { }

    public static void glFogi(int a, int b) { }
    public static void glFogf(int a, float b) { }
    public static void glFog(int a, FloatBuffer b) { }
    public static void glVertexPointer(int n, int stride, FloatBuffer b) { Beta.gap("glVertexPointer"); }
    public static void glVertexPointer(int n, int type, int stride, long at) { Beta.gap("glVertexPointer"); }
    public static void glTexCoordPointer(int n, int stride, FloatBuffer b) { }
    public static void glTexCoordPointer(int n, int type, int stride, long at) { }
    public static void glColorPointer(int n, boolean unsigned, int stride, ByteBuffer b) { }
    public static void glColorPointer(int n, int type, int stride, long at) { }
    public static void glNormalPointer(int stride, ByteBuffer b) { }
    public static void glNormalPointer(int type, int stride, long at) { }
    public static void glDrawArrays(int mode, int at, int n) { }

    public static void glClear(int mask) { if (rec(() -> glClear(mask))) return; Pack.flush(); GL41.glClear(mask); }
    public static void glScissor(int x, int y, int w, int h) { if (rec(() -> glScissor(x, y, w, h))) return; Pack.flush(); GL41.glScissor(x, y, w, h); }
    public static void glViewport(int x, int y, int w, int h) { if (rec(() -> glViewport(x, y, w, h))) return; Pack.flush(); GL41.glViewport(x, y, w, h); }
    public static void glReadPixels(int x, int y, int w, int h, int f, int type, ByteBuffer b) { if (SRV) return; Pack.flush(); GL41.glReadPixels(x, y, w, h, f, type, b); }
    public static void glReadPixels(int x, int y, int w, int h, int f, int type, FloatBuffer b) { if (SRV) return; Pack.flush(); GL41.glReadPixels(x, y, w, h, f, type, b); }
    public static void glCopyTexSubImage2D(int t, int l, int tx, int ty, int x, int y, int w, int h) { if (rec(() -> glCopyTexSubImage2D(t, l, tx, ty, x, y, w, h))) return; Pack.flush(); GL41.glCopyTexSubImage2D(t, l, tx, ty, x, y, w, h); }

    public static void glBindTexture(int target, int id) {
        if (rec(() -> glBindTexture(target, id))) return;
        if (target == GL41.GL_TEXTURE_2D) Pages.bind(id); else GL41.glBindTexture(target, id);
    }
    public static void glDeleteTextures(IntBuffer b) { Pack.flush(); GL41.glDeleteTextures(b); Pages.on = -1; }
    public static void glDeleteTextures(int id) { Pack.flush(); GL41.glDeleteTextures(id); Pages.on = -1; }

    static int kind(int f) {
        switch (f) {
            case 0x1906: case 0x803C: return 0x1906;
            case 0x1909: case 0x8040: return 0x1909;
            case 0x190A: case 0x8045: return 0x190A;
            default: return 0;
        }
    }
    static int fmt(int f) { int k = kind(f); return k == 0 ? f : k == 0x190A ? GL41.GL_RG : GL41.GL_RED; }
    public static void glTexImage2D(int target, int level, int inner, int w, int h, int border, int f, int type, ByteBuffer b) {
        Pack.flush();
        int k = kind(inner);
        GL41.glTexImage2D(target, level, k == 0 ? inner : k == 0x190A ? GL41.GL_RG8 : GL41.GL_R8, w, h, border, fmt(f), type, b);
        if (k == 0) return;
        int c = k == 0x1906 ? GL41.GL_ONE : GL41.GL_RED;
        GL41.glTexParameteriv(target, GL41.GL_TEXTURE_SWIZZLE_RGBA, new int[]{ c, c, c, k == 0x1906 ? GL41.GL_RED : k == 0x190A ? GL41.GL_GREEN : GL41.GL_ONE });
    }
    public static void glTexSubImage2D(int target, int level, int x, int y, int w, int h, int f, int type, ByteBuffer b) { Pack.flush(); GL41.glTexSubImage2D(target, level, x, y, w, h, fmt(f), type, b); }

    public static void glGetTexLevelParameter(int target, int level, int what, IntBuffer b) { GL41.glGetTexLevelParameteriv(target, level, what, b); }
    public static int glGetInteger(int what) { return what == 0x0BA0 ? matrix : what == 0x0B00 ? GLRenderer.getColor() : GL41.glGetInteger(what); }
    public static void glGetInteger(int what, IntBuffer b) { if (what == org.lwjgl.opengl.GL11.GL_VIEWPORT && b.remaining() < 16) { int[] v = new int[4]; GL41.glGetIntegerv(what, v); for (int i = 0; i < 4; i++) b.put(b.position() + i, v[i]); } else GL41.glGetIntegerv(what, b); }
    public static float glGetFloat(int what) { return GL41.glGetFloat(what); }
    public static void glGetFloat(int what, FloatBuffer b) {
        if (what == 0x0BA6) new Matrix4f(GLRenderer.viewM4f()).mul(GLRenderer.modelM4f()).get(b.position(), b);
        else if (what == 0x0BA7) GLRenderer.projectionM4f().get(b.position(), b);
        else if (what == 0x0BA8) GLRenderer.textureM4f().get(b.position(), b);
        else if (what == 0x0B00) { int c = GLRenderer.getColor(), p = b.position(); b.put(p, (c >> 16 & 255) / 255f).put(p + 1, (c >> 8 & 255) / 255f).put(p + 2, (c & 255) / 255f).put(p + 3, (c >>> 24) / 255f); }
        else GL41.glGetFloatv(what, b);
    }
    public static void glGetDouble(int what, DoubleBuffer b) { GL41.glGetDoublev(what, b); }

    static final Tessellator im = new Tessellator(0);
    static double tu, tv;
    static boolean tuv;
    public static void glBegin(int mode) { im.reset(); im.startDrawing(mode); tuv = false; }
    public static void glEnd() { if (im.isDrawing) im.draw(); }
    public static void glTexCoord2f(float u, float v) { tu = u; tv = v; tuv = true; }
    public static void glTexCoord2d(double u, double v) { tu = u; tv = v; tuv = true; }

    public static String glGetInfoLogARB(int id, int max) { return GL41.glIsProgram(id) ? GL41.glGetProgramInfoLog(id, max) : GL41.glGetShaderInfoLog(id, max); }
    public static void glGetObjectParameterARB(int id, int what, IntBuffer b) { if (GL41.glIsProgram(id)) GL41.glGetProgramiv(id, what, b); else GL41.glGetShaderiv(id, what, b); }

    public static void glMultiTexCoord2f(int unit, float u, float v) { if (unit == GL41.GL_TEXTURE0) glTexCoord2f(u, v); }
    public static void glMultiTexCoord2d(int unit, double u, double v) { if (unit == GL41.GL_TEXTURE0) glTexCoord2d(u, v); }
    public static void glVertex3d(double x, double y, double z) {
        if (SRV) return;
        int c = GLRenderer.getColor();
        im.setColorRGBA(c >> 16 & 255, c >> 8 & 255, c & 255, c >>> 24);
        im.light = GLRenderer.getLightIndex() & 255;
        im.hasNormals = true; im.normal = normal;
        if (tuv) im.setTextureUV(tu, tv);
        im.addVertex(x, y, z);
    }
    public static void glVertex3f(float x, float y, float z) { glVertex3d(x, y, z); }
    public static void glVertex3i(int x, int y, int z) { glVertex3d(x, y, z); }
    public static void glVertex2f(float x, float y) { glVertex3d(x, y, 0); }
    public static void glVertex2d(double x, double y) { glVertex3d(x, y, 0); }
    public static void glVertex2i(int x, int y) { glVertex3d(x, y, 0); }
    public static void glRecti(int x0, int y0, int x1, int y1) { glBegin(7); glVertex3d(x0, y0, 0); glVertex3d(x1, y0, 0); glVertex3d(x1, y1, 0); glVertex3d(x0, y1, 0); glEnd(); }
}
