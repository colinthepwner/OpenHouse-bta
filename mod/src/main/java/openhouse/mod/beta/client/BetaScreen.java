package openhouse.mod.beta.client;

import net.minecraft.client.gui.Screen;
import openhouse.mod.beta.game.GuiScreen;
import openhouse.mod.beta.game.Minecraft;
import org.lwjgl.input.Keyboard;

public class BetaScreen extends Screen implements Beta_ {
    public final GuiScreen gui;
    public BetaScreen(GuiScreen g) { gui = g; }
    @Override public GuiScreen beta_gui() { return gui; }

    @Override public void init() { Beta_.run(this, "init", () -> gui.setWorldAndResolution(Minecraft.theMinecraft, width, height)); ClientGuis.sized(gui); }
    @Override public void render(int x, int y, float pt) { Beta_.run(this, "draw", () -> gui.drawScreen(x, y, pt)); }
    @Override public void updateEvents() { Beta_.run(this, "input", gui::handleInput); }
    @Override public void tick() { Beta_.run(this, "tick", gui::updateScreen); }
    @Override public void removed() { Keyboard.enableRepeatEvents(false); Beta_.run(this, "close", gui::onGuiClosed); ClientGuis.gone(gui); }
    @Override public boolean isPauseScreen() { return gui.doesGuiPauseGame(); }

    @Override public void mouseClicked(int x, int y, int b) { ClientGuis.mouse_at(gui, x, y, b, true); Beta_.run(this, "input", () -> gui.mouseClicked(x, y, b)); }
    @Override public void mouseReleased(int x, int y, int b) { ClientGuis.mouse_at(gui, x, y, b, false); Beta_.run(this, "input", () -> gui.mouseMovedOrUp(x, y, b)); }
    @Override public void keyPressed(char c, int k, int x, int y) { ClientGuis.key_at(c, k); Beta_.run(this, "input", () -> gui.keyTyped(c, k == Keyboard.KEY_BACK ? 1 : k)); }
    @Override public void selectNextField() { Beta_.run(this, "input", gui::selectNextField); }
}
