package openhouse.mod.beta.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.render.camera.ICamera;
import net.minecraft.client.render.renderer.DrawMode;
import net.minecraft.client.render.renderer.GLRenderer;
import net.minecraft.client.render.renderer.Shaders;
import net.minecraft.client.render.renderer.State;
import net.minecraft.client.render.tessellator.RenderBuffer;
import net.minecraft.client.render.tessellator.TessellatorTerrainImpl;
import net.minecraft.client.render.terrain.ChunkRenderer;
import net.minecraft.client.render.texture.stitcher.TextureRegistry;
import openhouse.mod.beta.game.Tessellator;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL41;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class Loose {
    private Loose() { }

    record Look(boolean tex, boolean blend, int src, int dst, boolean depth, boolean cull) { }
    record Bit(Tessellator t, int bound) { }
    record Part(Look look, RenderBuffer buf) { }
    static final class Sect { double x, y, z; final List<Part> parts = new ArrayList<>(); }

    static final int SRC = 770, DST = 771;
    static boolean see, tex, blend, depth, cull;
    static int src, dst;

    static void start(boolean see_through) { see = blend = see_through; tex = depth = true; cull = !see; src = SRC; dst = DST; }

    static void state(int cap, boolean on) {
        if (cap == org.lwjgl.opengl.GL11.GL_TEXTURE_2D) tex = on;
        else if (cap == org.lwjgl.opengl.GL11.GL_BLEND) blend = on;
        else if (cap == org.lwjgl.opengl.GL11.GL_CULL_FACE) cull = on;
    }
    static boolean takes(Tessellator t) { return !tex || !t.hasTexture || !depth || blend != see || blend && (src != SRC || dst != DST); }

    static final Map<ChunkRenderer, Sect> got = new IdentityHashMap<>();
    static final Map<Look, List<Bit>> bits = new LinkedHashMap<>();

    static void add(Tessellator t) {

        if (!(Brush.out instanceof TessellatorTerrainImpl) || t.drawMode < 4) return;
        bits.computeIfAbsent(new Look(tex && t.hasTexture, blend, src, dst, depth, cull), k -> new ArrayList<>()).add(new Bit(t.copy(), Pages.bound));
    }
    public static void drop(ChunkRenderer c) {
        bits.clear();
        Sect s = got.isEmpty() ? null : got.remove(c);
        if (s != null) for (Part p : s.parts) p.buf.delete();
    }
    public static void done(ChunkRenderer c) {
        if (bits.isEmpty()) return;
        Sect s = got.computeIfAbsent(c, k -> new Sect());
        if (s.parts.isEmpty()) { double[] p = bits.values().iterator().next().get(0).t.pos; s.x = Math.floor(p[0]); s.y = Math.floor(p[1]); s.z = Math.floor(p[2]); }
        for (Map.Entry<Look, List<Bit>> e : bits.entrySet()) {
            Brush.own().startDrawing(DrawMode.QUADS);
            Object[] was = Brush.open(Brush.CHUNK, Brush.own, 0);
            Brush.own.setTranslation(-s.x, -s.y, -s.z);
            try { for (Bit b : e.getValue()) { Pages.bound = b.bound; Brush.mesh(b.t, e.getKey().tex); } }
            finally { Brush.close(was); Brush.own.setTranslation(0, 0, 0); }
            if (Brush.own.vertexCount > 0) s.parts.add(new Part(e.getKey(), Brush.own.record(GL41.glGenVertexArrays(), GL41.glGenBuffers())));
            else Brush.own.drawing = false;
        }
        bits.clear();
    }

    public static void draw(float pt) {
        if (got.isEmpty()) return;
        ICamera c = Minecraft.getMinecraft().activeCamera;
        if (c == null) return;
        double x = c.getX(pt), y = c.getY(pt), z = c.getZ(pt);
        GLRenderer.pushFrame();
        TextureRegistry.worldAtlas.bind();
        Look at = null;
        Matrix4f m = GLRenderer.modelM4f(), base = new Matrix4f(m);
        for (Map.Entry<ChunkRenderer, Sect> e : got.entrySet()) {
            if (!e.getKey().visible) continue;
            Sect s = e.getValue();
            m.set(base).translate((float) (s.x - x), (float) (s.y - y), (float) (s.z - z));
            for (Part p : s.parts) {
                if (!p.look.equals(at)) set(at = p.look);
                GLRenderer.render(p.buf);
            }
        }
        m.set(base);
        GLRenderer.popFrame();
    }
    private static void set(Look l) {
        GLRenderer.setShader(l.tex ? Shaders.WORLD : Shaders.COLOR_WORLD);
        if (l.blend) GLRenderer.enableState(State.BLEND); else GLRenderer.disableState(State.BLEND);
        if (l.cull) GLRenderer.enableState(State.CULL_FACE); else GLRenderer.disableState(State.CULL_FACE);
        GLRenderer.setBlendFunc(GL11.factor(l.src), GL11.factor(l.dst));
        GLRenderer.setDepthMask(l.depth);
    }
}
