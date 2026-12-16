package openhouse.mod.beta.game;

public class GuiSmallButton extends GuiButton {
    public final EnumOptions enumOptions;

    public GuiSmallButton(int id, int x, int y, String s) { this(id, x, y, null, s); }
    public GuiSmallButton(int id, int x, int y, int w, int h, String s) { super(id, x, y, w, h, s); enumOptions = null; }
    public GuiSmallButton(int id, int x, int y, EnumOptions o, String s) { super(id, x, y, 150, 20, s); enumOptions = o; }
    public EnumOptions returnEnumOptions() { return enumOptions; }
}
