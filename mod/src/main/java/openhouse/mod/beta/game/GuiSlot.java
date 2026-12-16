package openhouse.mod.beta.game;

import openhouse.mod.beta.Mice;
import openhouse.mod.beta.Pen;

import java.util.List;

public abstract class GuiSlot {
    public final Minecraft mc;
    public final int width;
    public final int height;
    public final int top;
    public final int bottom;
    public final int right;
    public final int left;
    public final int posZ;
    public int scrollUpButtonID;
    public int scrollDownButtonID;
    public float initialClickY = -2.0F;
    public float scrollMultiplier;
    public float amountScrolled;
    public int selectedElement = -1;
    public long lastClicked = 0L;
    public boolean field_1543 = true;
    public boolean field_1544;
    public int field_1545;

    public GuiSlot(Minecraft mc, int w, int h, int top, int bottom, int row) {
        this.mc = mc; width = w; height = h; this.top = top; this.bottom = bottom; posZ = row; left = 0; right = w;
    }
    public void method_1260(boolean on) { field_1543 = on; }
    public void method_1261(boolean on, int h) { field_1544 = on; field_1545 = on ? h : 0; }
    public abstract int getSize();
    public abstract void elementClicked(int i, boolean twice);
    public abstract boolean isSelected(int i);
    public int getContentHeight() { return getSize() * posZ + field_1545; }
    public abstract void drawBackground();
    public abstract void drawSlot(int i, int x, int y, int h, Tessellator t);
    public void method_1265(int x, int y, Tessellator t) { }
    public void method_1254(int x, int y) { }
    public void method_1255(int x, int y) { }
    private int at(int y) { return y - top - field_1545 + (int) amountScrolled - 4; }
    public int method_1262(int x, int y) {
        int dy = at(y), i = dy / posZ;
        return x >= width / 2 - 110 && x <= width / 2 + 110 && dy >= 0 && i < getSize() ? i : -1;
    }
    public void registerScrollButtons(List l, int up, int down) { scrollUpButtonID = up; scrollDownButtonID = down; }
    private int over() { return getContentHeight() - (bottom - top - 4); }
    private void bindAmountScrolled() { int max = over(); if (max < 0) max /= 2; amountScrolled = Math.min(Math.max(amountScrolled, 0F), (float) max); }
    public void actionPerformed(GuiButton b) {
        if (!b.enabled || b.id != scrollUpButtonID && b.id != scrollDownButtonID) return;
        amountScrolled += (b.id == scrollUpButtonID ? -1 : 1) * (posZ * 2 / 3);
        initialClickY = -2.0F;
        bindAmountScrolled();
    }
    private int knob() { return Math.min(Math.max((bottom - top) * (bottom - top) / Math.max(1, getContentHeight()), 32), bottom - top - 8); }

    public void drawScreen(int x, int y, float pt) {
        drawBackground();
        int n = getSize(), bar = width / 2 + 124, l = width / 2 - 110, r = width / 2 + 110;
        if (!Mice.isButtonDown(0)) initialClickY = -1.0F;
        else if (initialClickY == -1.0F) {
            initialClickY = -2.0F;
            if (y >= top && y <= bottom) {
                boolean drag = true;
                int dy = at(y), i = method_1262(x, y);
                if (i >= 0) {
                    elementClicked(i, i == selectedElement && System.currentTimeMillis() - lastClicked < 250L);
                    selectedElement = i;
                    lastClicked = System.currentTimeMillis();
                } else if (x >= l && x <= r && dy < 0) {
                    method_1254(x - l, y - top + (int) amountScrolled - 4);
                    drag = false;
                }
                scrollMultiplier = x >= bar && x <= bar + 6 ? -1.0F / ((float) (bottom - top - knob()) / Math.max(1, over())) : 1.0F;
                if (drag) initialClickY = y;
            }
        } else if (initialClickY >= 0.0F) {
            amountScrolled -= (y - initialClickY) * scrollMultiplier;
            initialClickY = y;
        }
        bindAmountScrolled();
        Pen.P.flat();
        Pen.P.dirt(left, top, right, bottom, (int) amountScrolled, 0x202020);
        Tessellator t = Tessellator.instance;
        int rx = width / 2 - 92 - 16, ry = top + 4 - (int) amountScrolled;
        if (field_1544) method_1265(rx, ry, t);
        for (int i = 0; i < n; i++) {
            int iy = ry + i * posZ + field_1545, ih = posZ - 4;
            if (iy > bottom || iy + ih < top) continue;
            if (field_1543 && isSelected(i)) {
                Pen.P.rect(l, iy - 2, r, iy + ih + 2, 0xFF808080, 0xFF808080);
                Pen.P.rect(l + 1, iy - 1, r - 1, iy + ih + 1, 0xFF000000, 0xFF000000);
            }
            drawSlot(i, rx, iy, ih, t);
        }
        Pen.P.flat();
        Pen.P.dirt(0, 0, width, top, 0, 0x404040);
        Pen.P.dirt(0, bottom, width, height, 0, 0x404040);
        Pen.P.rect(left, top, right, top + 4, 0xFF000000, 0);
        Pen.P.rect(left, bottom - 4, right, bottom, 0, 0xFF000000);
        int max = over();
        if (max > 0) {
            int k = knob(), ky = Math.max(top, (int) amountScrolled * (bottom - top - k) / max + top);
            Pen.P.rect(bar, top, bar + 6, bottom, 0xFF000000, 0xFF000000);
            Pen.P.rect(bar, ky, bar + 6, ky + k, 0xFF808080, 0xFF808080);
            Pen.P.rect(bar, ky, bar + 5, ky + k - 1, 0xFFC0C0C0, 0xFFC0C0C0);
        }
        method_1255(x, y);
        Pen.P.deep();
    }
}
