package openhouse.mod.beta.game;

import net.minecraft.core.entity.Entity;
import net.minecraft.core.entity.EntityItem;
import net.minecraft.core.item.ItemStack;
import openhouse.mod.beta.SItemStack;
import openhouse.mod.beta.client.Brush;
import openhouse.mod.beta.client.GL11;

import java.util.Random;

public class RenderItem extends Render {
    public RenderBlocks renderBlocks = new RenderBlocks();
    public Random random = new Random();

    public boolean field_1707 = true;

    public RenderItem() { shadowSize = 0.15f; field_2679 = 0.75f; }

    public void doRenderItem(EntityItem e, double x, double y, double z, float yaw, float pt) { if (e.item != null) Brush.dropped(e, x, y, z, pt); }
    @Override public void doRender(Entity e, double x, double y, double z, float yaw, float pt) { if (e instanceof EntityItem) doRenderItem((EntityItem) e, x, y, z, yaw, pt); }

    public void renderItemIntoGUI(FontRenderer f, RenderEngine re, ItemStack s, int x, int y) { if (s != null && s.getItem() != null) pic(s, x, y); }

    private void pic(ItemStack s, int x, int y) { if (field_1707) GL11.glColor4f(1f, 1f, 1f, 1f); Brush.gui(s, x, y); }
    public void renderItemOverlayIntoGUI(FontRenderer f, RenderEngine re, ItemStack s, int x, int y) { if (s != null && s.getItem() != null) Brush.gui_over(s, x, y); }

    public void drawItemIntoGui(FontRenderer f, RenderEngine re, int id, int dmg, int icon, int x, int y) {
        ItemStack s = SItemStack.make(id, 1, dmg);
        if (s == null || s.getItem() == null) return;
        if (Brush.cube(s)) { pic(s, x, y); return; }
        if (icon < 0) return;
        Object o = id < 256 ? Block.blocksList[id] : s.getItem();
        re.bindTexture(re.getTexture(o instanceof openhouse.mod.beta.forge.ITextureProvider ? ((openhouse.mod.beta.forge.ITextureProvider) o).getTextureFile() : id < 256 ? "/terrain.png" : "/gui/items.png"));
        GL11.glDisable(2896);
        int c = Brush.tint(s);
        if (field_1707) GL11.glColor4f((c >> 16 & 255) / 255f, (c >> 8 & 255) / 255f, (c & 255) / 255f, 1f);
        renderTexturedQuad(x, y, icon % 16 * 16, icon / 16 * 16, 16, 16);
        GL11.glEnable(2896);
        GL11.glEnable(2884);
    }
    private void renderQuad(Tessellator t, int x, int y, int w, int h, int c) {
        t.startDrawingQuads();
        t.setColorOpaque_I(c);
        t.addVertex(x, y, 0); t.addVertex(x, y + h, 0); t.addVertex(x + w, y + h, 0); t.addVertex(x + w, y, 0);
        t.draw();
    }
    public void renderTexturedQuad(int x, int y, int u, int v, int w, int h) {
        float f = 0.00390625f;
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        t.addVertexWithUV(x, y + h, 0, u * f, (v + h) * f);
        t.addVertexWithUV(x + w, y + h, 0, (u + w) * f, (v + h) * f);
        t.addVertexWithUV(x + w, y, 0, (u + w) * f, v * f);
        t.addVertexWithUV(x, y, 0, u * f, v * f);
        t.draw();
    }
}
