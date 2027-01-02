package openhouse.mod.beta.game;

import openhouse.mod.beta.GuiHost;
import openhouse.mod.beta.Keys;
import openhouse.mod.beta.Mice;
import openhouse.mod.beta.Pen;

import java.util.ArrayList;
import java.util.List;

public class GuiScreen extends Gui {
    public Minecraft mc;
    public int width;
    public int height;
    public List<GuiButton> controlList = new ArrayList<>();
    public boolean field_155 = false;
    public FontRenderer fontRenderer;
    public GuiParticle field_157;
    public GuiButton selectedButton = null;
    public GuiHost host;

    public Object bta;
    public GuiScreen() { }
    public void drawScreen(int x, int y, float pt) { for (int i = 0; i < controlList.size(); i++) controlList.get(i).drawButton(mc, x, y); }
    public void keyTyped(char c, int key) {
        if (key != 1) return;
        mc.method_2112(null);
        mc.method_2133();
    }
    public static String getClipboardString() { return Keys.clipboard(); }
    public void mouseClicked(int x, int y, int btn) {
        if (btn != 0) return;
        for (int i = 0; i < controlList.size(); i++) {
            GuiButton b = controlList.get(i);
            if (!b.mousePressed(mc, x, y)) continue;
            selectedButton = b;
            mc.field_2766.playSoundFX("random.click", 1.0F, 1.0F);
            actionPerformed(b);
        }
    }
    public void mouseMovedOrUp(int x, int y, int btn) {
        if (selectedButton == null || btn != 0) return;
        selectedButton.mouseReleased(x, y);
        selectedButton = null;
    }
    public void actionPerformed(GuiButton b) { }
    public void setWorldAndResolution(Minecraft m, int w, int h) {
        field_157 = new GuiParticle(m);
        mc = m;
        fontRenderer = m.field_2815;
        width = w;
        height = h;
        controlList.clear();
        initGui();
    }
    public void initGui() { }
    public void handleInput() {
        while (Mice.next()) handleMouseInput();
        while (Keys.next()) handleKeyboardInput();
    }
    public void handleMouseInput() {
        int x = Mice.getEventX() * width / mc.field_2802, y = height - Mice.getEventY() * height / mc.field_2803 - 1;
        if (Mice.getEventButtonState()) mouseClicked(x, y, Mice.getEventButton());
        else mouseMovedOrUp(x, y, Mice.getEventButton());
    }
    public void handleKeyboardInput() {
        if (!Keys.getEventKeyState()) return;
        if (Keys.getEventKey() == 87) { mc.method_2136(); return; }
        keyTyped(Keys.getEventCharacter(), Keys.getEventKey());
    }
    public void updateScreen() { }
    public void onGuiClosed() { }
    public void drawDefaultBackground() { if (host == null || !host.has_back()) drawWorldBackground(0); }
    public void drawWorldBackground(int scroll) {
        if (mc.field_2804 != null) drawGradientRect(0, 0, width, height, 0xC0101010, 0xD0101010);
        else drawBackground(scroll);
    }
    public void drawBackground(int scroll) { Pen.P.dirt(0, 0, width, height, scroll * 32, 0x404040); }
    public boolean doesGuiPauseGame() { return true; }
    public void deleteWorld(boolean yes, int i) { }
    public void selectNextField() { }
}
