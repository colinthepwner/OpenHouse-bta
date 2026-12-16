package openhouse.mod.beta.game;

public class GuiIngameMenu extends GuiScreen {
    public int updateCounter2 = 0;
    public int updateCounter = 0;

    @Override public void initGui() {
        controlList.clear();
        int y = height / 4 - 16;
        controlList.add(new GuiButton(1, width / 2 - 100, y + 120, mc.method_2138() ? "Disconnect" : "Save and quit to title"));
        controlList.add(new GuiButton(4, width / 2 - 100, y + 24, "Back to game"));
        controlList.add(new GuiButton(0, width / 2 - 100, y + 96, "Options..."));
        controlList.add(new GuiButton(5, width / 2 - 100, y + 48, 98, 20, "Achievements"));
        controlList.add(new GuiButton(6, width / 2 + 2, y + 48, 98, 20, "Statistics"));
    }
    @Override public void actionPerformed(GuiButton b) {
        if (b.id == 0) mc.method_2112(new GuiOptions(this, mc.field_2824));
        if (b.id == 1) { mc.method_2113(null); mc.method_2112(new GuiMainMenu()); }
        if (b.id == 4) { mc.method_2112(null); mc.method_2133(); }
        if (b.id == 5) mc.method_2112(new GuiAchievements());
        if (b.id == 6) mc.method_2112(new GuiStats());
    }
    @Override public void updateScreen() { updateCounter++; }
    @Override public void drawScreen(int x, int y, float pt) {
        drawDefaultBackground();
        drawCenteredString(fontRenderer, "Game menu", width / 2, 40, 16777215);
        super.drawScreen(x, y, pt);
    }
}
