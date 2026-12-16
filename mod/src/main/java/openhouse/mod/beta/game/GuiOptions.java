package openhouse.mod.beta.game;

public class GuiOptions extends GuiScreen {
    public GuiScreen parentScreen;
    public GameSettings options;
    public GuiOptions(GuiScreen g, GameSettings gs) { parentScreen = g; options = gs; }
}
