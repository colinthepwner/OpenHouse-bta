package openhouse.mod.beta.game;

import net.minecraft.client.render.EntityRendererDispatcher;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.tessellator.TessellatorGeneral;
import net.minecraft.core.entity.Entity;
import net.minecraft.core.util.phys.AABB;
import openhouse.mod.beta.client.Brush;

public abstract class Render extends EntityRenderer<Entity> {
    public RenderManager renderManager = RenderManager.instance;
    public float shadowSize, field_2679 = 1f;
    public ModelBase modelBase;
    public RenderBlocks renderBlocks = new RenderBlocks();

    public Render() { super(); }

    public abstract void doRender(Entity e, double x, double y, double z, float yaw, float pt);

    @Override public void render(TessellatorGeneral t, Entity e, double x, double y, double z, float yaw, float pt) {
        Brush.renderer("render ", this, () -> doRender(e, x, y, z, yaw, pt));
    }
    @Override public float getShadowSize(Entity e) { return shadowSize; }

    public void loadTexture(String path) { if (path != null) renderManager.renderEngine.bindTexture(renderManager.renderEngine.getTexture(path)); }
    public boolean loadDownloadableImageTexture(String url, String path) {
        int id = renderManager.renderEngine.getTextureForDownloadableImage(url, path);
        if (id < 0) return false;
        renderManager.renderEngine.bindTexture(id);
        return true;
    }
    public void doRenderShadowAndFire(Entity e, double x, double y, double z, float yaw, float pt) { postRender(net.minecraft.client.render.renderer.GLRenderer.getTessellator(), e, x, y, z, yaw, pt); }
    public net.minecraft.core.world.World getWorldFromRenderManager() { return net.minecraft.client.Minecraft.getMinecraft().currentWorld; }
    public FontRenderer getFontRendererFromRenderManager() { return renderManager.getFontRenderer(); }
    public void setRenderManager(RenderManager m) { renderManager = m; }
    public EntityRendererDispatcher dispatcher() { return renderDispatcher; }

    public static final int[][] BOX = { { 0, 3, 0, 1, 3, 0, 1, 2, 0, 0, 2, 0 }, { 0, 2, 1, 1, 2, 1, 1, 3, 1, 0, 3, 1 }, { 0, 2, 0, 1, 2, 0, 1, 2, 1, 0, 2, 1 },
        { 0, 3, 1, 1, 3, 1, 1, 3, 0, 0, 3, 0 }, { 0, 2, 1, 0, 3, 1, 0, 3, 0, 0, 2, 0 }, { 1, 2, 0, 1, 3, 0, 1, 3, 1, 1, 2, 1 } };
    public static final float[][] SIDE = { { 0, 0, -1 }, { 0, 0, 1 }, { 0, -1, 0 }, { 0, 1, 0 }, { -1, 0, 0 }, { 1, 0, 0 } };
    public static void renderOffsetAABB(AABB b, double x, double y, double z) {
        openhouse.mod.beta.client.GL11.glDisable(3553);
        openhouse.mod.beta.client.GL11.glColor4f(1f, 1f, 1f, 1f);
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        t.setTranslationD(x, y, z);
        box(t, b);
        t.setTranslationD(0, 0, 0);
        t.draw();
        openhouse.mod.beta.client.GL11.glEnable(3553);
    }
    public static void renderAABB(AABB b) { Tessellator.instance.startDrawingQuads(); box(Tessellator.instance, b); Tessellator.instance.draw(); }
    static void box(Tessellator t, AABB b) {
        double[] xs = { b.minX, b.maxX }, ys = { 0, 0, b.minY, b.maxY }, zs = { b.minZ, b.maxZ };
        for (int i = 0; i < 6; i++) {
            t.setNormal(SIDE[i][0], SIDE[i][1], SIDE[i][2]);
            for (int k = 0; k < 12; k += 3) t.addVertex(xs[BOX[i][k]], ys[BOX[i][k + 1]], zs[BOX[i][k + 2]]);
        }
    }

    void facing(int slot, float y) {
        openhouse.mod.beta.client.GL11.glRotatef(180f - renderManager.playerViewY, 0f, 1f, 0f);
        openhouse.mod.beta.client.GL11.glRotatef(-renderManager.playerViewX, 1f, 0f, 0f);
        double u = (slot & 15) / 16.0, v = slot / 16 / 16.0, s = 0.0625;
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        t.setNormal(0f, 1f, 0f);
        t.addVertexWithUV(-0.5, -y, 0, u, v + s);
        t.addVertexWithUV(0.5, -y, 0, u + s, v + s);
        t.addVertexWithUV(0.5, 1 - y, 0, u + s, v);
        t.addVertexWithUV(-0.5, 1 - y, 0, u, v);
        t.draw();
    }
}
