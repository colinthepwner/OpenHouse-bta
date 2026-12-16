package openhouse.mod.beta.game;

public class GuiControls extends GuiScreen {
    public GuiScreen parentScreen;
    public GameSettings options;
    public GuiControls(GuiScreen g, GameSettings gs) { parentScreen = g; options = gs; }
}
