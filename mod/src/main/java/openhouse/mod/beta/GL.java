package openhouse.mod.beta;

import openhouse.mod.beta.client.GL11;
import openhouse.mod.beta.client.GLU;

import java.nio.ByteBuffer;
import java.nio.DoubleBuffer;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;

public final class GL {
    private GL() { }

    public static void glNewList(int id, int how) { if (!Beta.server()) GL11.glNewList(id, how); }
    public static void glEndList() { if (!Beta.server()) GL11.glEndList(); }
    public static void glCallList(int id) { if (!Beta.server()) GL11.glCallList(id); }
    public static void glCallLists(IntBuffer b) { if (!Beta.server()) GL11.glCallLists(b); }
    public static int glGenLists(int n) { return Beta.server() ? 0 : GL11.glGenLists(n); }
    public static void glDeleteLists(int id, int n) { if (!Beta.server()) GL11.glDeleteLists(id, n); }
    public static boolean glIsList(int id) { return Beta.server() ? false : GL11.glIsList(id); }
    public static void glPushMatrix() { if (!Beta.server()) GL11.glPushMatrix(); }
    public static void glPopMatrix() { if (!Beta.server()) GL11.glPopMatrix(); }
    public static void glTranslatef(float x, float y, float z) { if (!Beta.server()) GL11.glTranslatef(x, y, z); }
    public static void glTranslated(double x, double y, double z) { if (!Beta.server()) GL11.glTranslated(x, y, z); }
    public static void glRotatef(float a, float x, float y, float z) { if (!Beta.server()) GL11.glRotatef(a, x, y, z); }
    public static void glRotated(double a, double x, double y, double z) { if (!Beta.server()) GL11.glRotated(a, x, y, z); }
    public static void glScalef(float x, float y, float z) { if (!Beta.server()) GL11.glScalef(x, y, z); }
    public static void glScaled(double x, double y, double z) { if (!Beta.server()) GL11.glScaled(x, y, z); }
    public static void glLoadIdentity() { if (!Beta.server()) GL11.glLoadIdentity(); }
    public static void glMatrixMode(int mode) { if (!Beta.server()) GL11.glMatrixMode(mode); }
    public static void glOrtho(double l, double r, double b, double t, double n, double f) { if (!Beta.server()) GL11.glOrtho(l, r, b, t, n, f); }
    public static void glFrustum(double l, double r, double b, double t, double n, double f) { if (!Beta.server()) GL11.glFrustum(l, r, b, t, n, f); }
    public static void glMultMatrix(FloatBuffer b) { if (!Beta.server()) GL11.glMultMatrix(b); }
    public static void glLoadMatrix(FloatBuffer b) { if (!Beta.server()) GL11.glLoadMatrix(b); }
    public static void glMultMatrixf(FloatBuffer b) { if (!Beta.server()) GL11.glMultMatrixf(b); }
    public static void glLoadMatrixf(FloatBuffer b) { if (!Beta.server()) GL11.glLoadMatrixf(b); }
    public static void glColor4f(float r, float g, float b, float a) { if (!Beta.server()) GL11.glColor4f(r, g, b, a); }
    public static void glColor3f(float r, float g, float b) { if (!Beta.server()) GL11.glColor3f(r, g, b); }
    public static void glColor3d(double r, double g, double b) { if (!Beta.server()) GL11.glColor3d(r, g, b); }
    public static void glColor4d(double r, double g, double b, double a) { if (!Beta.server()) GL11.glColor4d(r, g, b, a); }
    public static void glColor3ub(byte r, byte g, byte b) { if (!Beta.server()) GL11.glColor3ub(r, g, b); }
    public static void glColor4ub(byte r, byte g, byte b, byte a) { if (!Beta.server()) GL11.glColor4ub(r, g, b, a); }
    public static void glColor3b(byte r, byte g, byte b) { if (!Beta.server()) GL11.glColor3b(r, g, b); }
    public static void glEnable(int cap) { if (!Beta.server()) GL11.glEnable(cap); }
    public static void glDisable(int cap) { if (!Beta.server()) GL11.glDisable(cap); }
    public static boolean glIsEnabled(int cap) { return Beta.server() ? false : GL11.glIsEnabled(cap); }
    public static void glBlendFunc(int s, int d) { if (!Beta.server()) GL11.glBlendFunc(s, d); }
    public static void glDepthMask(boolean on) { if (!Beta.server()) GL11.glDepthMask(on); }
    public static void glDepthFunc(int f) { if (!Beta.server()) GL11.glDepthFunc(f); }
    public static void glCullFace(int f) { if (!Beta.server()) GL11.glCullFace(f); }
    public static void glFrontFace(int f) { if (!Beta.server()) GL11.glFrontFace(f); }
    public static void glLineWidth(float w) { if (!Beta.server()) GL11.glLineWidth(w); }
    public static void glColorMask(boolean r, boolean g, boolean b, boolean a) { if (!Beta.server()) GL11.glColorMask(r, g, b, a); }
    public static void glAlphaFunc(int f, float ref) { if (!Beta.server()) GL11.glAlphaFunc(f, ref); }
    public static void glPolygonOffset(float f, float u) { if (!Beta.server()) GL11.glPolygonOffset(f, u); }
    public static void glNormal3f(float x, float y, float z) { if (!Beta.server()) GL11.glNormal3f(x, y, z); }
    public static void glNormal3b(byte x, byte y, byte z) { if (!Beta.server()) GL11.glNormal3b(x, y, z); }
    public static void glPushAttrib(int mask) { if (!Beta.server()) GL11.glPushAttrib(mask); }
    public static void glPopAttrib() { if (!Beta.server()) GL11.glPopAttrib(); }
    public static void glPushClientAttrib(int mask) { if (!Beta.server()) GL11.glPushClientAttrib(mask); }
    public static void glPopClientAttrib() { if (!Beta.server()) GL11.glPopClientAttrib(); }
    public static void glShadeModel(int m) { if (!Beta.server()) GL11.glShadeModel(m); }
    public static void glColorMaterial(int a, int b) { if (!Beta.server()) GL11.glColorMaterial(a, b); }
    public static void glHint(int a, int b) { if (!Beta.server()) GL11.glHint(a, b); }
    public static void glLight(int a, int b, FloatBuffer f) { if (!Beta.server()) GL11.glLight(a, b, f); }
    public static void glLightModel(int a, FloatBuffer f) { if (!Beta.server()) GL11.glLightModel(a, f); }
    public static void glLightModeli(int a, int b) { if (!Beta.server()) GL11.glLightModeli(a, b); }
    public static void glMaterial(int a, int b, FloatBuffer f) { if (!Beta.server()) GL11.glMaterial(a, b, f); }
    public static void glTexEnvi(int a, int b, int c) { if (!Beta.server()) GL11.glTexEnvi(a, b, c); }
    public static void glTexEnvf(int a, int b, float c) { if (!Beta.server()) GL11.glTexEnvf(a, b, c); }
    public static void glTexGeni(int a, int b, int c) { if (!Beta.server()) GL11.glTexGeni(a, b, c); }
    public static void glEnableClientState(int a) { if (!Beta.server()) GL11.glEnableClientState(a); }
    public static void glDisableClientState(int a) { if (!Beta.server()) GL11.glDisableClientState(a); }
    public static void glFogi(int a, int b) { if (!Beta.server()) GL11.glFogi(a, b); }
    public static void glFogf(int a, float b) { if (!Beta.server()) GL11.glFogf(a, b); }
    public static void glFog(int a, FloatBuffer b) { if (!Beta.server()) GL11.glFog(a, b); }
    public static void glVertexPointer(int n, int stride, FloatBuffer b) { if (!Beta.server()) GL11.glVertexPointer(n, stride, b); }
    public static void glVertexPointer(int n, int type, int stride, long at) { if (!Beta.server()) GL11.glVertexPointer(n, type, stride, at); }
    public static void glTexCoordPointer(int n, int stride, FloatBuffer b) { if (!Beta.server()) GL11.glTexCoordPointer(n, stride, b); }
    public static void glTexCoordPointer(int n, int type, int stride, long at) { if (!Beta.server()) GL11.glTexCoordPointer(n, type, stride, at); }
    public static void glColorPointer(int n, boolean unsigned, int stride, ByteBuffer b) { if (!Beta.server()) GL11.glColorPointer(n, unsigned, stride, b); }
    public static void glColorPointer(int n, int type, int stride, long at) { if (!Beta.server()) GL11.glColorPointer(n, type, stride, at); }
    public static void glNormalPointer(int stride, ByteBuffer b) { if (!Beta.server()) GL11.glNormalPointer(stride, b); }
    public static void glNormalPointer(int type, int stride, long at) { if (!Beta.server()) GL11.glNormalPointer(type, stride, at); }
    public static void glDrawArrays(int mode, int at, int n) { if (!Beta.server()) GL11.glDrawArrays(mode, at, n); }
    public static void glBindTexture(int target, int id) { if (!Beta.server()) GL11.glBindTexture(target, id); }
    public static void glDeleteTextures(IntBuffer b) { if (!Beta.server()) GL11.glDeleteTextures(b); }
    public static void glDeleteTextures(int id) { if (!Beta.server()) GL11.glDeleteTextures(id); }
    public static void glTexImage2D(int target, int level, int inner, int w, int h, int border, int f, int type, ByteBuffer b) { if (!Beta.server()) GL11.glTexImage2D(target, level, inner, w, h, border, f, type, b); }
    public static void glTexSubImage2D(int target, int level, int x, int y, int w, int h, int f, int type, ByteBuffer b) { if (!Beta.server()) GL11.glTexSubImage2D(target, level, x, y, w, h, f, type, b); }
    public static void glGetTexLevelParameter(int target, int level, int what, IntBuffer b) { if (!Beta.server()) GL11.glGetTexLevelParameter(target, level, what, b); }
    public static int glGetInteger(int what) { return Beta.server() ? 0 : GL11.glGetInteger(what); }
    public static void glGetInteger(int what, IntBuffer b) { if (!Beta.server()) GL11.glGetInteger(what, b); }
    public static float glGetFloat(int what) { return Beta.server() ? 0 : GL11.glGetFloat(what); }
    public static void glGetFloat(int what, FloatBuffer b) { if (!Beta.server()) GL11.glGetFloat(what, b); }
    public static void glGetDouble(int what, DoubleBuffer b) { if (!Beta.server()) GL11.glGetDouble(what, b); }
    public static void glBegin(int mode) { if (!Beta.server()) GL11.glBegin(mode); }
    public static void glEnd() { if (!Beta.server()) GL11.glEnd(); }
    public static void glTexCoord2f(float u, float v) { if (!Beta.server()) GL11.glTexCoord2f(u, v); }
    public static void glTexCoord2d(double u, double v) { if (!Beta.server()) GL11.glTexCoord2d(u, v); }
    public static void glVertex3d(double x, double y, double z) { if (!Beta.server()) GL11.glVertex3d(x, y, z); }
    public static void glVertex3f(float x, float y, float z) { if (!Beta.server()) GL11.glVertex3f(x, y, z); }
    public static void glVertex3i(int x, int y, int z) { if (!Beta.server()) GL11.glVertex3i(x, y, z); }
    public static void glVertex2f(float x, float y) { if (!Beta.server()) GL11.glVertex2f(x, y); }
    public static void glVertex2d(double x, double y) { if (!Beta.server()) GL11.glVertex2d(x, y); }
    public static void glVertex2i(int x, int y) { if (!Beta.server()) GL11.glVertex2i(x, y); }
    public static void glRecti(int x0, int y0, int x1, int y1) { if (!Beta.server()) GL11.glRecti(x0, y0, x1, y1); }
    public static void gluPerspective(float fov, float aspect, float near, float far) { if (!Beta.server()) GLU.gluPerspective(fov, aspect, near, far); }
    public static void gluLookAt(float ex, float ey, float ez, float cx, float cy, float cz, float ux, float uy, float uz) { if (!Beta.server()) GLU.gluLookAt(ex, ey, ez, cx, cy, cz, ux, uy, uz); }
    public static void gluOrtho2D(float l, float r, float b, float t) { if (!Beta.server()) GLU.gluOrtho2D(l, r, b, t); }
    public static String gluErrorString(int e) { return Beta.server() ? "" : GLU.gluErrorString(e); }
}
