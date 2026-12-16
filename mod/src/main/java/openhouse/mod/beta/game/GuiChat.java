package openhouse.mod.beta.game;

import openhouse.mod.beta.Keys;

public class GuiChat extends GuiScreen {
    public String message = "";
    public int updateCounter = 0;

    @Override public void initGui() { Keys.enableRepeatEvents(true); }
    @Override public void onGuiClosed() { Keys.enableRepeatEvents(false); }
    @Override public void updateScreen() { updateCounter++; }
    @Override public void keyTyped(char c, int key) {
        if (key == 1) { mc.method_2112(null); return; }
        if (key == 28) {
            String s = message.trim();
            if (!s.isEmpty() && !mc.method_2124(s)) openhouse.mod.beta.client.ClientGuis.say_chat(s);
            mc.method_2112(null);
            return;
        }
        if (key == 14 && message.length() > 0) message = message.substring(0, message.length() - 1);
        if (ChatAllowedCharacters.allowedCharacters.indexOf(c) >= 0 && message.length() < 100) message += c;
    }
    @Override public void drawScreen(int x, int y, float pt) {
        drawRect(2, height - 14, width - 2, height - 2, Integer.MIN_VALUE);
        drawString(fontRenderer, "> " + message + (updateCounter / 6 % 2 == 0 ? "_" : ""), 4, height - 12, 14737632);
        super.drawScreen(x, y, pt);
    }
}
