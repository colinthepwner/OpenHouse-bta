package openhouse.mod.beta.game;

import openhouse.mod.beta.client.GL11;

public class GuiButton extends Gui {
    public int width = 200;
    public int height = 20;
    public int xPosition;
    public int yPosition;
    public String displayString;
    public int id;
    public boolean enabled = true;
    public boolean enabled2 = true;

    public GuiButton(int id, int x, int y, String s) { this(id, x, y, 200, 20, s); }
    public GuiButton(int id, int x, int y, int w, int h, String s) { this.id = id; xPosition = x; yPosition = y; width = w; height = h; displayString = s; }

    public int getHoverState(boolean over) { return !enabled ? 0 : over ? 2 : 1; }
    public void drawButton(Minecraft mc, int x, int y) {
        if (!enabled2) return;
        FontRenderer f = mc.field_2815;
        mc.field_2814.bindTexture(mc.field_2814.getTexture("/gui/gui.png"));
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        boolean over = x >= xPosition && y >= yPosition && x < xPosition + width && y < yPosition + height;
        int st = getHoverState(over);
        drawTexturedModalRect(xPosition, yPosition, 0, 46 + st * 20, width / 2, height);
        drawTexturedModalRect(xPosition + width / 2, yPosition, 200 - width / 2, 46 + st * 20, width / 2, height);
        mouseDragged(mc, x, y);
        drawCenteredString(f, displayString, xPosition + width / 2, yPosition + (height - 8) / 2, !enabled ? 0xFFA0A0A0 : over ? 0xFFFFA0 : 0xE0E0E0);
    }
    public void mouseDragged(Minecraft mc, int x, int y) { }
    public void mouseReleased(int x, int y) { }
    public boolean mousePressed(Minecraft mc, int x, int y) { return enabled && x >= xPosition && y >= yPosition && x < xPosition + width && y < yPosition + height; }
}
