package openhouse.mod.beta.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ButtonElement;
import net.minecraft.client.gui.container.ScreenInventoryCreative;
import net.minecraft.client.render.renderer.GLRenderer;
import net.minecraft.core.player.inventory.menu.MenuInventoryCreative;
import openhouse.mod.beta.GuiHost;
import openhouse.mod.beta.game.GuiContainer;
import openhouse.mod.beta.game.GuiScreen;

public class BetaCreativeScreen extends ScreenInventoryCreative implements Beta_, GuiHost {
    static final int PANEL = 176, TALL = 166;
    public final GuiContainer gui;
    final int panel_w = xSize;
    int mx, my;
    BetaCreativeScreen(GuiContainer g) {
        super(Minecraft.getMinecraft().thePlayer);
        gui = g;
        g.host = this;
    }

    static boolean is(GuiContainer g) {
        Minecraft mc = Minecraft.getMinecraft();
        return mc.thePlayer != null && g.inventorySlots instanceof MenuInventoryCreative && g.inventorySlots == mc.thePlayer.inventoryMenu;
    }
    static boolean fits(GuiContainer g) { return g.host instanceof BetaCreativeScreen || g.xSize == PANEL && g.ySize == TALL; }
    @Override public GuiScreen beta_gui() { return gui; }

    @Override public void init() {
        super.init();
        checkForArmor();
        gui.xSize = panel_w;
        Beta_.run(this, "init", () -> gui.setWorldAndResolution(openhouse.mod.beta.game.Minecraft.theMinecraft, width, height));
        gui.xSize = panel_w;
        ClientGuis.sized(gui);
    }

    @Override protected void checkForArmor() {
        super.checkForArmor();
        for (ButtonElement b : buttons) if (b.id == 100) b.enabled = false;
    }
    @Override public void render(int x, int y, float pt) { mx = x; my = y; super.render(x, y, pt); }
    void clip(int from, int to) {
        int w = mc.resolution.getWidthScreenCoords(), h = mc.resolution.getHeightScreenCoords(), l = from * w / width;
        GL11.glEnable(org.lwjgl.opengl.GL11.GL_SCISSOR_TEST);
        GL11.glScissor(l, 0, to * w / width - l, h);
    }
    @Override protected void drawGuiContainerBackgroundLayer(float pt) {
        int l = (width - xSize) / 2;
        clip(l + PANEL, width);
        super.drawGuiContainerBackgroundLayer(pt);
        GLRenderer.pushFrame();
        GLRenderer.modelM4f().translate(l, (height - ySize) / 2, 0F);
        super.drawGuiContainerForegroundLayer();
        GLRenderer.popFrame();
        clip(0, l + PANEL);
        Beta_.run(this, "draw", () -> gui.drawScreen(mx, my, pt));
        GL11.glDisable(org.lwjgl.opengl.GL11.GL_SCISSOR_TEST);
        Draw.done();
    }

    @Override protected void drawGuiContainerForegroundLayer() { }
    @Override public void tick() { if (mc.thePlayer.inventoryMenu != gui.inventorySlots) { mc.displayScreen(null); return; } super.tick(); Beta_.run(this, "tick", gui::updateScreen); }
    @Override public void removed() { Beta_.run(this, "close", gui::onGuiClosed); ClientGuis.gone(gui); super.removed(); }

    @Override public void mouseClicked(int x, int y, int b) {
        if (x >= (width - xSize) / 2 + PANEL) { super.mouseClicked(x, y, b); return; }
        ClientGuis.mouse_at(gui, x, y, b, true); Beta_.run(this, "input", () -> gui.mouseClicked(x, y, b));
    }
    @Override public void mouseReleased(int x, int y, int b) { ClientGuis.mouse_at(gui, x, y, b, false); Beta_.run(this, "input", () -> gui.mouseMovedOrUp(x, y, b)); }

    @Override public void keyPressed(char c, int k, int x, int y) {
        if (searchField.isFocused) { super.keyPressed(c, k, x, y); return; }
        kx = x; ky = y;
        ClientGuis.key_at(c, k);
        Beta_.run(this, "input", () -> gui.keyTyped(c, k));
    }
    int kx, ky;

    @Override public void slot_click(int x, int y, int b) { if (b >= 0) super.mouseClicked(x, y, b); }
    @Override public void slot_release(int x, int y, int b) { super.mouseReleased(x, y, b); }
    @Override public void slot_key(char c, int k) { super.keyPressed(c, k, kx, ky); }
    @Override public void draw_slots(int x, int y, float pt) { }
    @Override public void draw_held(int x, int y, float pt) { }
    @Override public boolean has_back() { return true; }
}
