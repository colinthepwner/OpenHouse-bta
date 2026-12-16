package openhouse.mod.beta.game;

import net.minecraft.core.entity.player.Player;
import openhouse.mod.beta.Pen;
import openhouse.mod.beta.client.GL11;

public class GuiInventory extends GuiContainer {
    public float xSize_lo;
    public float ySize_lo;

    public GuiInventory(Player p) { super(p.inventoryMenu); field_155 = true; }
    @Override public void initGui() { controlList.clear(); }
    @Override public void drawGuiContainerForegroundLayer() { fontRenderer.drawString("Crafting", 86, 16, 4210752); }
    @Override public void drawScreen(int x, int y, float pt) {
        super.drawScreen(x, y, pt);
        xSize_lo = x;
        ySize_lo = y;
    }
    @Override public void drawGuiContainerBackgroundLayer(float pt) {
        int tex = mc.field_2814.getTexture("/gui/inventory.png"), l = (width - xSize) / 2, t = (height - ySize) / 2;
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        mc.field_2814.bindTexture(tex);
        drawTexturedModalRect(l, t, 0, 0, xSize, ySize);
        Pen.P.me(l + 51, t + 75, 30, l + 51 - xSize_lo, t + 25 - ySize_lo);
    }
    @Override public void actionPerformed(GuiButton b) {
        if (b.id == 0) mc.method_2112(new GuiAchievements());
        if (b.id == 1) mc.method_2112(new GuiStats());
    }
}
