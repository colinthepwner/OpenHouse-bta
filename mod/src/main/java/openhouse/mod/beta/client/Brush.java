package openhouse.mod.beta.client;

import net.minecraft.client.render.block.model.BlockModel;
import net.minecraft.client.render.block.model.BlockModelDispatcher;
import net.minecraft.client.render.item.model.ItemModel;
import net.minecraft.client.render.EntityRendererDispatcher;
import net.minecraft.client.render.Lighting;
import net.minecraft.client.render.entity.EntityRendererItem;
import net.minecraft.client.render.item.model.ItemModelDispatcher;
import net.minecraft.client.render.item.model.ItemModelStandard;
import net.minecraft.client.render.renderer.DrawMode;
import net.minecraft.client.render.renderer.GLRenderer;
import net.minecraft.client.render.renderer.Shaders;
import net.minecraft.client.render.shader.Shader;
import net.minecraft.client.render.tessellator.TessellatorGeneral;
import net.minecraft.client.render.tessellator.TessellatorShader;
import net.minecraft.client.render.texture.stitcher.IconCoordinate;
import net.minecraft.client.render.texture.stitcher.TextureRegistry;
import net.minecraft.core.block.Blocks;
import net.minecraft.core.entity.EntityItem;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.world.pos.TilePos;
import openhouse.mod.beta.Light;
import openhouse.mod.beta.game.Block;
import openhouse.mod.beta.game.RenderBlocks;
import openhouse.mod.beta.game.Tessellator;
import org.lwjgl.opengl.GL41;

public final class Brush {
    private Brush() { }

    static final int NOW = 0, CHUNK = 1, ITEM = 2;
    static int mode = NOW;
    static TessellatorGeneral out;
    static int item_light;
    static final int UP = 127 << 8;

    static TessellatorShader own;
    static TessellatorShader own() { return own != null ? own : (own = new TessellatorShader("openhouse beta", 1 << 20)); }

    public static boolean chunk() { return mode == CHUNK; }

    public static boolean on_terrain() {
        Tessellator t = Tessellator.instance;
        return (Pages.bound == 0 || Pages.bound == home || Pages.bound == Pages.sheet(Pages.TERRAIN, 0).tex) && t.xOffset == 0 && t.yOffset == 0 && t.zOffset == 0;
    }
    public static boolean box(RenderBlocks rb, Block b, int x, int y, int z, float r, float g, float bl) { return BetaModels.Model.box(out, rb, b, x, y, z, r, g, bl); }

    public static boolean vanilla(RenderBlocks rb, Block b, int x, int y, int z) {
        if (b.getRenderType() == 0 && !(b.minX == 0 && b.minY == 0 && b.minZ == 0 && b.maxX == 1 && b.maxY == 1 && b.maxZ == 1)) return rb.renderStandardBlock(b, x, y, z);
        BlockModel<?> m = BlockModelDispatcher.getInstance().getDispatch(b.block);
        TilePos p = new TilePos(x, y, z);
        if (rb.overrideBlockTexture >= 0) return m.renderWithOverrideTexture(out, rb.blockAccess, p, BetaModels.icon(rb.overrideBlockTexture));
        return rb.renderAllFaces ? m.renderNoCulling(out, rb.blockAccess, p) : m.render(out, rb.blockAccess, p);
    }

    static int home;
    static void home(Object b) {
        String f = ModSheets.file(b);
        if (f != null) Pages.bound = home = Pages.texture(f);
    }

    static Object[] open(int m, TessellatorGeneral t, int light) {
        if (Pack.sides) Pack.flush();
        Object[] was = { mode, out, item_light, Pages.bound, GL11.normal, home };
        home = 0;
        mode = m; out = t; item_light = light;
        if (m != NOW) Pages.bound = Pages.sheet(Pages.TERRAIN, 0).tex;
        GL11.normal = UP;
        Light.enter();
        return was;
    }
    static void close(Object[] was) {
        if (Pack.sides) Pack.flush();
        Light.exit();
        Tessellator t = Tessellator.instance;
        if (t.isDrawing) t.reset();
        t.setTranslationD(0, 0, 0);
        mode = (Integer) was[0]; out = (TessellatorGeneral) was[1]; item_light = (Integer) was[2]; Pages.bound = (Integer) was[3]; GL11.normal = (Integer) was[4]; home = (Integer) was[5];
    }

    public interface Job { void run() throws Throwable; }

    public static void guard(String who, Job j) {
        int tex = deep > 0 ? Pages.on() : Pages.ask();
        try { draw(who, null, j); } finally { GL41.glBindTexture(GL41.GL_TEXTURE_2D, tex); Pages.on = tex; }
    }
    static int deep;

    public static void renderer(String what, Object r, Job j) {
        if (deep > 0) { guard(what + r.getClass().getName(), j); return; }

        if (openhouse.mod.beta.game.Minecraft.theMinecraft.field_2806 != net.minecraft.client.Minecraft.getMinecraft().thePlayer) ClientGuis.fields();
        Pages.on = -1;
        draw(what, r, j);
    }
    private static void draw(String what, Object r, Job j) {
        deep++;
        GLRenderer.pushFrame();
        boolean lit = GLRenderer.globalGetLightEnabled(), tex_was = GL11.tex_on;
        int n = GL11.deep();
        Object[] was = open(NOW, null, 0);
        net.minecraft.client.render.FogManager.FogState fog = GL11.fog_was;
        GL11.fog_was = null;
        openhouse.mod.beta.game.RenderManager.instance.look();
        openhouse.mod.beta.game.TileEntityRenderer.instance.look();
        try { j.run(); }
        catch (Throwable e) { openhouse.mod.beta.Beta.log_once(what + (r == null ? "" : r.getClass().getName()) + ": " + e + BetaModels.at(e)); }
        finally {
            try { Pack.flush(); } catch (Throwable e) { openhouse.mod.beta.Beta.log_once(what + (r == null ? "" : r.getClass().getName()) + " pack: " + e + BetaModels.at(e)); }
            close(was);
            GL11.back_to(n);
            GL11.tex_on = tex_was;
            GL11.fog_was = fog;
            GLRenderer.globalSetLightEnabled(lit);
            GLRenderer.popFrame();
            deep--;
        }
    }

    public static void remesh() { net.minecraft.client.Minecraft.getMinecraft().renderGlobal.allChanged(); }
    public static openhouse.mod.beta.game.EffectRenderer effects() { return openhouse.mod.beta.game.Minecraft.theMinecraft.field_2808; }
    public static boolean sparks() { return openhouse.mod.beta.game.EffectRenderer.used && effects().any(); }
    public static void particles(net.minecraft.client.render.camera.ICamera c, float pt, boolean self) {
        double x = c.getX(pt), y = c.getY(pt), z = c.getZ(pt);
        guard("particles", () -> {
            GLRenderer.globalSetLightEnabled(false);
            if (self) effects().self_from(x, y, z, pt); else effects().flat_from(x, y, z, (float) c.getYRot(pt), (float) c.getXRot(pt), pt);
        });
    }

    static net.minecraft.core.block.Block<?> block(ItemStack s) { return s.itemID > 0 && s.itemID < Blocks.blocksList.length ? Blocks.blocksList[s.itemID] : null; }

    public static boolean cube(ItemStack s) {
        ItemModel m = ItemModelDispatcher.getInstance().getDispatch(s.getItem());
        if (m instanceof BetaItemModels.Model) return ((BetaItemModels.Model) m).cube();
        net.minecraft.core.block.Block<?> b = block(s);
        return b != null && BlockModelDispatcher.getInstance().getDispatch(b).shouldItemRender3d();
    }

    public static void item(ItemStack s) {
        TextureRegistry.worldAtlas.bind();
        Pages.bound = TextureRegistry.worldAtlas.colorTexture.id();
        ItemModel im = ItemModelDispatcher.getInstance().getDispatch(s.getItem());
        if (cube(s)) {
            Shader was = GLRenderer.getShader();
            GLRenderer.setShader(Shaders.ITEM);
            byte l = (byte) GLRenderer.getLightIndex();
            if (im instanceof BetaItemModels.Model) ((BetaItemModels.Model) im).solid(GLRenderer.getTessellator(), s, l);
            else BlockModelDispatcher.getInstance().getDispatch(block(s)).renderStandalone(GLRenderer.getTessellator(), s.getMetadata(), l);
            GLRenderer.setShader(was);
            return;
        }
        IconCoordinate c = im.getIcon(null, s);
        GL11.glTranslatef(0f, -0.3f, 0f);
        GL11.glScalef(1.5f, 1.5f, 1.5f);
        GL11.glRotatef(50f, 0f, 1f, 0f);
        GL11.glRotatef(335f, 0f, 0f, 1f);
        GL11.glTranslatef(-0.9375f, -0.0625f, 0f);
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        t.setNormal(0f, 0f, 1f);
        at(t, c, 0, 0, 0, 1, 1); at(t, c, 1, 0, 0, 0, 1); at(t, c, 1, 1, 0, 0, 0); at(t, c, 0, 1, 0, 1, 0);
        double d = -0.0625;
        t.setNormal(0f, 0f, -1f);
        at(t, c, 0, 1, d, 1, 0); at(t, c, 1, 1, d, 0, 0); at(t, c, 1, 0, d, 0, 1); at(t, c, 0, 0, d, 1, 1);
        for (int i = 0; i < 16; i++) {
            double a = i / 16.0, b = a + 0.0625, u = 1 - a - 0.03125;
            t.setNormal(-1f, 0f, 0f);
            at(t, c, a, 0, d, u, 1); at(t, c, a, 0, 0, u, 1); at(t, c, a, 1, 0, u, 0); at(t, c, a, 1, d, u, 0);
            t.setNormal(1f, 0f, 0f);
            at(t, c, b, 1, d, u, 0); at(t, c, b, 1, 0, u, 0); at(t, c, b, 0, 0, u, 1); at(t, c, b, 0, d, u, 1);
            t.setNormal(0f, 1f, 0f);
            at(t, c, 0, b, 0, 1, u); at(t, c, 1, b, 0, 0, u); at(t, c, 1, b, d, 0, u); at(t, c, 0, b, d, 1, u);
            t.setNormal(0f, -1f, 0f);
            at(t, c, 1, a, 0, 0, u); at(t, c, 0, a, 0, 1, u); at(t, c, 0, a, d, 1, u); at(t, c, 1, a, d, 0, u);
        }
        t.draw();
    }

    public static boolean tool(ItemStack s) {
        if (s.getItem() instanceof openhouse.mod.beta.game.Item) return ((openhouse.mod.beta.game.Item) s.getItem()).isFull3D();
        ItemModel m = ItemModelDispatcher.getInstance().getDispatch(s.getItem());
        return m instanceof ItemModelStandard && (openhouse.gate.Gate.v7() ? Pose7.like_tool((ItemModelStandard) m) : Pose.like_tool((ItemModelStandard) m));
    }
    public static int tint(ItemStack s) {
        ItemModel m = ItemModelDispatcher.getInstance().getDispatch(s.getItem());
        return m instanceof ItemModelStandard ? ((ItemModelStandard) m).getColor(s) : 0xFFFFFF;
    }
    static EntityRendererItem ground;
    public static void dropped(EntityItem e, double x, double y, double z, float pt) {
        if (ground == null) { ground = new EntityRendererItem(); ground.init(EntityItem.class, EntityRendererDispatcher.instance); }
        ground.render(GLRenderer.getTessellator(), e, x, y, z, 0f, pt);
    }
    public static void gui(ItemStack s, int x, int y) {
        GLRenderer.pushFrame();
        Lighting.enableInventoryLight();
        ItemModelDispatcher.getInstance().getDispatch(s.getItem()).renderGui(GLRenderer.getTessellator(), null, s, x, y, (byte) Light.FULL, 1f);
        Lighting.disable();
        GLRenderer.popFrame();
    }
    public static void gui_over(ItemStack s, int x, int y) {
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getMinecraft();
        GLRenderer.pushFrame();
        ItemModelDispatcher.getInstance().getDispatch(s.getItem()).renderItemOverlayIntoGUI(GLRenderer.getTessellator(), mc.font, mc.textureManager, s, x, y, null, 1f);
        GLRenderer.popFrame();
    }
    static void at(Tessellator t, IconCoordinate c, double x, double y, double z, double u, double v) { t.addVertexWithUV(x, y, z, c.getSubIconU(u), c.getSubIconV(v)); }

    public static void flush(Tessellator t) {
        if (GL11.list != null) {
            Tessellator c = t.copy();
            GL11.list.add(() -> put(c));
            if (!GL11.list_runs) return;
        }
        put(t);
    }
    static void put(Tessellator t) {
        if (t.hasTexture && t.drawMode == 7) paged(t);
        if (mode == NOW) now(t);
        else if (mode == ITEM && Pack.ON) Pack.item(t);
        else if (mode == ITEM) { out.startDrawingQuads(); try { mesh(t, true); } finally { TextureRegistry.worldAtlas.bind(); out.draw(); } }
        else if (Loose.takes(t)) Loose.add(t);
        else mesh(t, true);
    }

    static void paged(Tessellator t) {
        if (Pages.of(Pages.bound) == null) return;
        for (int i = 0; i + 3 < t.vertexCount; i += 4) {
            double v = Math.min(Math.min(t.pos[i * 5 + 4], t.pos[i * 5 + 9]), Math.min(t.pos[i * 5 + 14], t.pos[i * 5 + 19]));
            int n = (int) Math.floor(v + 1e-4);
            if (n > 0) for (int k = i; k < i + 4; k++) { t.pos[k * 5 + 4] -= n; t.dat[k * 4 + 3] += n; }
        }
    }

    static int flat = -1;
    static void now(Tessellator t) {
        own();
        Shader was = GLRenderer.getShader();
        boolean gui = was == Shaders.INTERFACE || was == Shaders.COLOR || was == Shaders.FONT;
        boolean tex = t.hasTexture && GL11.tex_on;
        boolean line = !tex && t.drawMode >= 1 && t.drawMode <= 3;
        boolean pack = !gui && Pack.takes(t);
        if (pack && !tex) { Pack.add(t, false, 0, -1); return; }
        if (!pack) Pack.flush();
        int col = GLRenderer.getColor();
        GLRenderer.setShader(line ? Shaders.LINES : gui ? tex ? Shaders.INTERFACE : Shaders.COLOR : tex ? Shaders.WORLD : Shaders.COLOR_WORLD);
        if (t.hasColor && !pack) GLRenderer.setColor1i(-1); else if (!t.hasColor && openhouse.gate.Gate.v7()) flat = col;
        int old = 0;
        boolean back = false;
        try {
            Pages.Sheet s = tex ? Pages.of(Pages.on()) : null;
            if (s != null) Pages.fresh(s);

            int pages = 1;
            if (s != null) for (int i = 0; i < t.vertexCount; i++) pages = Math.max(pages, t.dat[i * 4 + 3] + 1);
            if (pack) {
                if (pages == 1) Pack.add(t, true, Pages.on(), -1);
                else for (int p = 0; p < pages; p++) Pack.add(t, true, Pages.sheet(s.kind, p).tex, p);
                return;
            }
            if (pages == 1) { send(t, tex, -1); return; }
            old = s.tex; back = true;
            for (int p = 0; p < pages; p++) {
                GL41.glBindTexture(GL41.GL_TEXTURE_2D, Pages.sheet(s.kind, p).tex);
                send(t, true, p);
            }
        } finally {
            if (back) GL41.glBindTexture(GL41.GL_TEXTURE_2D, old);
            flat = -1;
            GLRenderer.setColor1i(col);
            GLRenderer.setShader(was);
        }
    }

    static final DrawMode[] MODES = { DrawMode.POINTS, DrawMode.LINES, DrawMode.LINE_LOOP, DrawMode.LINE_STRIP, DrawMode.TRIANGLES, DrawMode.TRIANGLE_STRIP, DrawMode.TRIANGLE_FAN, DrawMode.QUADS, DrawMode.QUADS, DrawMode.TRIANGLE_FAN };
    static void send(Tessellator t, boolean tex, int page) {
        int m = t.drawMode < 0 || t.drawMode >= MODES.length ? 7 : t.drawMode;
        own.startDrawing(MODES[m]);
        int gl = GLRenderer.getLightIndex() & 255, any = 0;
        if (m == 8) {
            for (int i = 0; i + 3 < t.vertexCount; i += 2) { vertex(t, i, tex, gl); vertex(t, i + 1, tex, gl); vertex(t, i + 3, tex, gl); vertex(t, i + 2, tex, gl); any++; }
        } else if (page >= 0) {
            for (int i = 0; i + 3 < t.vertexCount; i += 4) if (t.dat[i * 4 + 3] == page) { for (int k = 0; k < 4; k++) vertex(t, i + k, tex, gl); any++; }
        } else {
            int n = m == 7 ? t.vertexCount & ~3 : t.vertexCount;
            for (int i = 0; i < n; i++) vertex(t, i, tex, gl);
            any = n;
        }
        if (any > 0) own.draw(); else own.drawing = false;
    }
    static void vertex(Tessellator t, int i, boolean tex, int gl) {
        int d = i * 4, p = i * 5, n = t.hasNormals ? t.dat[d + 1] : GL11.normal, l = t.dat[d + 2];
        own.setColor1i(flat != -1 ? flat : t.dat[d]);
        if (tex) own.setTextureUV(t.pos[p + 3], t.pos[p + 4]);
        own.setLightmapCoord1i(l < 0 ? gl : l);
        own.setNormal((byte) n / 127f, (byte) (n >> 8) / 127f, (byte) (n >> 16) / 127f);
        own.addVertex(t.pos[p], t.pos[p + 1], t.pos[p + 2]);
    }

    static void mesh(Tessellator t, boolean tex) {
        if (!tex || !t.hasTexture) {
            if (mode == ITEM) openhouse.mod.beta.Beta.gap("untextured shapes in an item"); else plain(t);
            return;
        }
        int m = t.drawMode, n = t.vertexCount;
        if (m == 7) for (int i = 0; i + 3 < n; i += 4) quad(t, i, i + 1, i + 2, i + 3);
        else if (m == 8) for (int i = 0; i + 3 < n; i += 2) quad(t, i, i + 1, i + 3, i + 2);
        else if (m == 4) for (int i = 0; i + 2 < n; i += 3) quad(t, i, i + 1, i + 2, i + 2);
        else if (m == 5) for (int i = 0; i + 2 < n; i++) { if ((i & 1) == 0) quad(t, i, i + 1, i + 2, i + 2); else quad(t, i + 1, i, i + 2, i + 2); }
        else if (m == 6 || m == 9) for (int i = 1; i + 1 < n; i++) quad(t, 0, i, i + 1, i + 1);
        else openhouse.mod.beta.Beta.gap("lines in a chunk");
    }

    static void plain(Tessellator t) {
        int m = t.drawMode, n = t.vertexCount;
        if (m == 7) for (int i = 0; i < (n & ~3); i++) vertex(t, i, false, Light.FULL);
        else if (m == 8) for (int i = 0; i + 3 < n; i += 2) for (int k : new int[] { i, i + 1, i + 3, i + 2 }) vertex(t, k, false, Light.FULL);
        else if (m == 4) for (int i = 0; i < n; i++) { vertex(t, i, false, Light.FULL); if (i % 3 == 2) vertex(t, i, false, Light.FULL); }
        else if (m == 6 || m == 9) for (int i = 1; i + 1 < n; i++) for (int k : new int[] { 0, i, i + 1, i + 1 }) vertex(t, k, false, Light.FULL);
    }
    static final int[] four = new int[4];

    static final float[] GLOW = new float[16];
    static { for (int i = 0; i < 16; i++) { float f = 1f - i / 15f; GLOW[i] = (1f - f) / (f * 3f + 1f) * 0.95f + 0.05f; } }
    static void shine(Tessellator t, int[] q) {
        double[] p = t.pos;
        int a = q[0] * 5, b = q[1] * 5, c = q[2] * 5;
        double x0 = p[b] - p[a], y0 = p[b + 1] - p[a + 1], z0 = p[b + 2] - p[a + 2], x1 = p[c] - p[a], y1 = p[c + 1] - p[a + 1], z1 = p[c + 2] - p[a + 2];
        double nx = y0 * z1 - z0 * y1, ny = z0 * x1 - x0 * z1, nz = x0 * y1 - y0 * x1, n = Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (n > 0) { nx *= 0.01 / n; ny *= 0.01 / n; nz *= 0.01 / n; }
        double mx = 0, my = 0, mz = 0;
        for (int i : q) { mx += p[i * 5] / 4; my += p[i * 5 + 1] / 4; mz += p[i * 5 + 2] / 4; }
        int flat = Light.near((int) Math.floor(mx + nx), (int) Math.floor(my + ny), (int) Math.floor(mz + nz));
        if (flat < 0) flat = Light.idx < 0 ? Light.FULL : Light.idx;
        int ax = Math.abs(nx) > 0.0099 ? 0 : Math.abs(ny) > 0.0099 ? 1 : Math.abs(nz) > 0.0099 ? 2 : -1;
        for (int i : q) {
            int d = i * 4, l = flat;
            if (t.dat[d + 2] != Light.MANY) continue;
            if (ax >= 0) {
                float sum = 0;
                int sky = 0, blk = 0, k = 0;
                for (; k < 4; k++) {
                    double u = (k & 1) == 0 ? -0.01 : 0.01, v = (k & 2) == 0 ? -0.01 : 0.01;
                    int g = Light.near((int) Math.floor(p[i * 5] + (ax == 0 ? nx : u)), (int) Math.floor(p[i * 5 + 1] + (ax == 1 ? ny : ax == 0 ? u : v)), (int) Math.floor(p[i * 5 + 2] + (ax == 2 ? nz : v)));
                    if (g < 0) break;
                    sky = Math.max(sky, g >> 4); blk = Math.max(blk, g & 15);
                    sum += GLOW[Math.max(g >> 4, g & 15)];
                }
                if (k == 4) {
                    l = sky << 4 | blk;
                    float f = sum / 4 / GLOW[Math.max(sky, blk)];
                    int h = t.dat[d];
                    t.dat[d] = h & 0xFF000000 | (int) ((h >> 16 & 255) * f) << 16 | (int) ((h >> 8 & 255) * f) << 8 | (int) ((h & 255) * f);
                }
            }
            t.dat[d + 2] = l;
        }
    }
    static void quad(Tessellator t, int a, int b, int c, int d) {
        int[] q = four;
        q[0] = a; q[1] = b; q[2] = c; q[3] = d;
        if (t.dat[a * 4 + 2] == Light.MANY) shine(t, q);
        Pages.Sheet s = Pages.of(Pages.bound);
        IconCoordinate ic;
        float col = 0, row = 0, size = 1;
        double mu = 0, mv = 0;
        for (int i : q) { mu += t.pos[i * 5 + 3]; mv += t.pos[i * 5 + 4]; }
        int cu = Math.min(15, Math.max(0, (int) (mu * 4))), cv = Math.min(15, Math.max(0, (int) (mv * 4))), slot = cv * 16 + cu;
        if (s != null) {
            int pg = t.dat[a * 4 + 3];
            ic = Pages.icon(s.kind, pg * 256 + slot);
            col = cu; row = cv; size = 16;
            if (pg == 0 && Pages.flows(slot, ic)) { col = 14; row = cv & ~1; size = 8; }
            if (ic == null) {

                if (pg == 0) return;
                ic = Pages.icon_or_pink(s.kind, -1);
            }
        } else if ((ic = Pages.cell(Pages.bound, slot)) != null) {
            col = cu; row = cv; size = 16;
        } else {
            ic = Pages.whole(Pages.bound);
            if (ic == null) ic = Pages.icon_or_pink(Pages.TERRAIN, -1);
        }
        IconCoordinate over = BetaModels.Model.over();
        if (over != null) ic = over;
        else if (size == 16) for (int i : q) {
            double u = t.pos[i * 5 + 3] * 16 - col, v = t.pos[i * 5 + 4] * 16 - row;
            if (u < -0.07 || v < -0.07 || u > 1.07 || v > 1.07) { split(t, s, a, b, c, d); return; }
        }
        for (int i : q) {
            double u = t.pos[i * 5 + 3], v = t.pos[i * 5 + 4];
            if (size > 1) { u = size == 8 ? (u * 16 - col) / 2 : u * 16 - col; v = size == 8 ? (v * 16 - row) / 2 : v * 16 - row; }
            u = u < 0 ? 0 : Math.min(u, 1); v = v < 0 ? 0 : Math.min(v, 1);
            int dt = i * 4, l = t.dat[dt + 2];
            out.setColor1i(t.dat[dt]);
            out.setTextureUV(ic.getSubIconU(u), ic.getSubIconV(v));
            if (mode == CHUNK) { out.setLightmapCoord1i(l < 0 ? Light.FULL : l); out.setNormal(0f, 1f, 0f); }
            else {
                int n = t.hasNormals ? t.dat[dt + 1] : GL11.normal;
                out.setLightmapCoord1i(item_light);
                out.setNormal((byte) n / 127f, (byte) (n >> 8) / 127f, (byte) (n >> 16) / 127f);
            }
            out.setShade1i(255);
            out.addVertex(t.pos[i * 5], t.pos[i * 5 + 1], t.pos[i * 5 + 2]);
        }
    }

    private static void split(Tessellator t, Pages.Sheet s, int a, int b, int c, int d) {
        int pg = s == null ? 0 : t.dat[a * 4 + 3];
        for (int h = 0; h < (c == d ? 1 : 2); h++) {
            double[][] tri = { corner(t, a), corner(t, h == 0 ? b : c), corner(t, h == 0 ? c : d) };
            double u0 = 16, v0 = 16, u1 = 0, v1 = 0;
            for (double[] p : tri) { u0 = Math.min(u0, p[3]); v0 = Math.min(v0, p[4]); u1 = Math.max(u1, p[3]); v1 = Math.max(v1, p[4]); }
            for (int cv = Math.max(0, (int) v0); cv < 16 && cv < v1; cv++) for (int cu = Math.max(0, (int) u0); cu < 16 && cu < u1; cu++) {
                double[][] p = cut(cut(cut(cut(tri, 3, cu, 1), 3, cu + 1, -1), 4, cv, 1), 4, cv + 1, -1);
                if (p.length < 3) continue;
                IconCoordinate ic = s != null ? Pages.icon(s.kind, pg * 256 + cv * 16 + cu) : Pages.cell(Pages.bound, cv * 16 + cu);
                if (ic == null) continue;
                for (int i = 1; i + 1 < p.length; i++) { put(p[0], ic, cu, cv); put(p[i], ic, cu, cv); put(p[i + 1], ic, cu, cv); put(p[i + 1], ic, cu, cv); }
            }
        }
    }
    private static double[] corner(Tessellator t, int i) {
        int p = i * 5, k = t.dat[i * 4], l = t.dat[i * 4 + 2];
        return new double[]{ t.pos[p], t.pos[p + 1], t.pos[p + 2], t.pos[p + 3] * 16, t.pos[p + 4] * 16, k & 255, k >> 8 & 255, k >> 16 & 255, k >>> 24,
            mode == CHUNK ? l < 0 ? Light.FULL : l : item_light, mode == CHUNK ? UP : t.hasNormals ? t.dat[i * 4 + 1] : GL11.normal };
    }

    private static double[][] cut(double[][] in, int ax, double at, int side) {
        java.util.List<double[]> o = new java.util.ArrayList<>();
        for (int i = 0; i < in.length; i++) {
            double[] p = in[i], q = in[(i + 1) % in.length];
            double f = (p[ax] - at) * side, g = (q[ax] - at) * side;
            if (f >= 0) o.add(p);
            if (f > 0 && g < 0 || f < 0 && g > 0) {
                double[] m = p.clone();
                for (int j = 0; j < 9; j++) m[j] += (q[j] - p[j]) * f / (f - g);
                o.add(m);
            }
        }
        return o.toArray(new double[0][]);
    }
    private static void put(double[] p, IconCoordinate ic, int cu, int cv) {
        out.setColor1i((int) p[5] | (int) p[6] << 8 | (int) p[7] << 16 | (int) p[8] << 24);
        out.setTextureUV(ic.getSubIconU(Math.min(1, Math.max(0, p[3] - cu))), ic.getSubIconV(Math.min(1, Math.max(0, p[4] - cv))));
        out.setLightmapCoord1i((int) p[9]);
        int n = (int) p[10];
        out.setNormal((byte) n / 127f, (byte) (n >> 8) / 127f, (byte) (n >> 16) / 127f);
        out.setShade1i(255);
        out.addVertex(p[0], p[1], p[2]);
    }

    public static void overlay() {
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getMinecraft();
        org.lwjgl.opengl.GL11.glClear(256);
        mc.getGuiProjectionMatrix(GLRenderer.projectionM4f());
        mc.getGuiViewMatrix(GLRenderer.viewM4f());
        GLRenderer.modelM4f().identity();
        GLRenderer.setShader(Shaders.INTERFACE);
        GL11.fog(false);
        GL11.glMatrixMode(5888);
    }
}
