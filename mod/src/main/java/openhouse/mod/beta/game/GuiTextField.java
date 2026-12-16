package openhouse.mod.beta.game;

public class GuiTextField extends Gui {
    public final FontRenderer fontRenderer;
    public final int xPos;
    public final int yPos;
    public final int width;
    public final int height;
    public String text;
    public int maxStringLength;
    public int cursorCounter;
    public boolean isFocused = false;
    public boolean isEnabled = true;
    public GuiScreen parentGuiScreen;

    public GuiTextField(GuiScreen g, FontRenderer f, int x, int y, int w, int h, String s) {
        parentGuiScreen = g; fontRenderer = f; xPos = x; yPos = y; width = w; height = h;
        setText(s);
    }
    public void setText(String s) { text = s; }
    public String getText() { return text; }
    public void updateCursorCounter() { cursorCounter++; }
    public void textboxKeyTyped(char c, int key) {
        if (!isEnabled || !isFocused) return;
        if (c == '\t') parentGuiScreen.selectNextField();
        if (c == 22) {
            String s = GuiScreen.getClipboardString();
            int n = Math.min(32 - text.length(), s == null ? 0 : s.length());
            if (n > 0) text += s.substring(0, n);
        }
        if (key == 14 && text.length() > 0) text = text.substring(0, text.length() - 1);
        if (ChatAllowedCharacters.allowedCharacters.indexOf(c) >= 0 && (text.length() < maxStringLength || maxStringLength == 0)) text += c;
    }
    public void mouseClicked(int x, int y, int btn) { setFocused(isEnabled && x >= xPos && x < xPos + width && y >= yPos && y < yPos + height); }
    public void setFocused(boolean on) {
        if (on && !isFocused) cursorCounter = 0;
        isFocused = on;
    }
    public void drawTextBox() {
        drawRect(xPos - 1, yPos - 1, xPos + width + 1, yPos + height + 1, 0xFFA0A0A0);
        drawRect(xPos, yPos, xPos + width, yPos + height, 0xFF000000);
        drawString(fontRenderer, text + (isEnabled && isFocused && cursorCounter / 6 % 2 == 0 ? "_" : ""), xPos + 4, yPos + (height - 8) / 2, isEnabled ? 0xE0E0E0 : 0x707070);
    }
    public void setMaxStringLength(int n) { maxStringLength = n; }
}
