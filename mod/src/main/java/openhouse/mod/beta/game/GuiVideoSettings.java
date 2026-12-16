package openhouse.mod.beta.game;

public class GuiVideoSettings extends GuiScreen {
    public GuiScreen parentScreen;
    public GameSettings options;
    public GuiVideoSettings(GuiScreen g, GameSettings gs) { parentScreen = g; options = gs; }
}
