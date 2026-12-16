package openhouse.mod.beta.game;

public class GuiYesNo extends GuiScreen {
    public GuiScreen parentScreen;
    public String message1;
    public String message2;
    public String field_2397;
    public String field_2398;
    public int worldNumber;

    public GuiYesNo(GuiScreen g, String a, String b, String yes, String no, int n) { parentScreen = g; message1 = a; message2 = b; field_2397 = yes; field_2398 = no; worldNumber = n; }
    @Override public void initGui() {
        controlList.add(new GuiSmallButton(0, width / 2 - 155, height / 6 + 96, field_2397));
        controlList.add(new GuiSmallButton(1, width / 2 + 5, height / 6 + 96, field_2398));
    }
    @Override public void actionPerformed(GuiButton b) { parentScreen.deleteWorld(b.id == 0, worldNumber); }
    @Override public void drawScreen(int x, int y, float pt) {
        drawDefaultBackground();
        drawCenteredString(fontRenderer, message1, width / 2, 70, 16777215);
        drawCenteredString(fontRenderer, message2, width / 2, 90, 16777215);
        super.drawScreen(x, y, pt);
    }
}
