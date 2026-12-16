package openhouse.mod.beta.game;

import openhouse.mod.beta.Pen;

public class Gui {
    public float zLevel = 0.0F;

    public Gui() { }
    public void method_1931(int x0, int x1, int y, int c) { drawRect(Math.min(x0, x1), y, Math.max(x0, x1) + 1, y + 1, c); }
    public void method_1935(int x, int y0, int y1, int c) { drawRect(x, Math.min(y0, y1) + 1, x + 1, Math.max(y0, y1), c); }
    public void drawRect(int x0, int y0, int x1, int y1, int c) { Pen.P.rect(x0, y0, x1, y1, c, c); }
    public void drawGradientRect(int x0, int y0, int x1, int y1, int c0, int c1) { Pen.P.rect(x0, y0, x1, y1, c0, c1); }
    public void drawCenteredString(FontRenderer f, String s, int x, int y, int c) { f.drawStringWithShadow(s, x - f.getStringWidth(s) / 2, y, c); }
    public void drawString(FontRenderer f, String s, int x, int y, int c) { f.drawStringWithShadow(s, x, y, c); }
    public void drawTexturedModalRect(int x, int y, int u, int v, int w, int h) { Pen.P.modal(x, y, zLevel, u, v, w, h); }
}
