package openhouse.mod.beta.game;

public class GuiMainMenu extends GuiScreen {
    public static final java.util.Random rand = new java.util.Random();
    public float updateCounter = 0.0F;
    public String splashText = "missingno";
    public GuiButton multiplayerButton;

    @Override public void updateScreen() { updateCounter++; }
    @Override public void keyTyped(char c, int key) { }
    @Override public void initGui() {
        StringTranslate t = StringTranslate.getInstance();
        int y = height / 4 + 48;
        controlList.add(new GuiButton(1, width / 2 - 100, y, t.translateKey("menu.singleplayer")));
        controlList.add(multiplayerButton = new GuiButton(2, width / 2 - 100, y + 24, t.translateKey("menu.multiplayer")));
        controlList.add(new GuiButton(3, width / 2 - 100, y + 48, "Texture Packs"));
        controlList.add(new GuiButton(0, width / 2 - 100, y + 84, 98, 20, t.translateKey("menu.options")));
        controlList.add(new GuiButton(4, width / 2 + 2, y + 84, 98, 20, t.translateKey("menu.quit")));
    }
    @Override public void actionPerformed(GuiButton b) {
        if (b.id == 0) mc.method_2112(new GuiOptions(this, mc.field_2824));
        if (b.id == 1) mc.method_2112(new GuiSelectWorld(this));
        if (b.id == 2) mc.method_2112(new GuiMultiplayer(this));
        if (b.id == 3) mc.method_2112(new GuiTexturePacks(this));
        if (b.id == 4) mc.method_2132();
    }
    @Override public void drawScreen(int x, int y, float pt) {
        drawDefaultBackground();
        mc.field_2814.bindTexture(mc.field_2814.getTexture("/title/mclogo.png"));
        int l = width / 2 - 137;
        drawTexturedModalRect(l, 30, 0, 0, 155, 44);
        drawTexturedModalRect(l + 155, 30, 0, 45, 155, 44);
        drawString(fontRenderer, "Minecraft Beta 1.7.3", 2, 2, 5263440);
        super.drawScreen(x, y, pt);
    }
}
