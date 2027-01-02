package openhouse.mod.beta.client;

import net.minecraft.client.gui.container.ScreenContainerAbstract;
import net.minecraft.client.option.GameSettings;
import net.minecraft.client.render.renderer.GLRenderer;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.player.inventory.slot.Slot;
import net.minecraft.core.player.inventory.slot.SlotCreative;
import openhouse.mod.beta.GuiHost;
import openhouse.mod.beta.game.GuiContainer;
import openhouse.mod.beta.game.GuiScreen;
import openhouse.mod.beta.game.Minecraft;
import org.lwjgl.input.Keyboard;

public class BetaContainerScreen extends ScreenContainerAbstract implements Beta_, GuiHost {
    public final GuiContainer gui;
    public BetaContainerScreen(GuiContainer g) {
        super(g.inventorySlots);
        gui = g;
        g.host = this;
    }
    @Override public GuiScreen beta_gui() { return gui; }
    void size() { xSize = gui.xSize; ySize = gui.ySize; inventorySlots = gui.inventorySlots; }

    @Override public void init() {
        size();
        bag |= mc.thePlayer != null && mc.thePlayer.inventoryMenu == gui.inventorySlots;
        super.init();
        Beta_.run(this, "init", () -> gui.setWorldAndResolution(Minecraft.theMinecraft, width, height));
        ClientGuis.sized(gui);
        size();
    }
    @Override protected void drawGuiContainerBackgroundLayer(float pt) { }
    @Override public void render(int x, int y, float pt) { size(); Beta_.run(this, "draw", () -> gui.drawScreen(x, y, pt)); }
    @Override public void updateEvents() { Beta_.run(this, "input", gui::handleInput); }

    @Override public boolean getIsMouseOverSlot(Slot s, int x, int y) { return !(s instanceof SlotCreative) && super.getIsMouseOverSlot(s, x, y); }

    boolean bag;
    @Override public void tick() { if (bag && mc.thePlayer != null && mc.thePlayer.inventoryMenu != gui.inventorySlots) { mc.displayScreen(null); return; } Beta_.run(this, "tick", gui::updateScreen); }
    @Override public void removed() { Keyboard.enableRepeatEvents(false); Beta_.run(this, "close", gui::onGuiClosed); ClientGuis.gone(gui); super.removed(); }
    @Override public void mouseClicked(int x, int y, int b) { ClientGuis.mouse_at(gui, x, y, b, true); Beta_.run(this, "input", () -> gui.mouseClicked(x, y, b)); }
    @Override public void mouseReleased(int x, int y, int b) { ClientGuis.mouse_at(gui, x, y, b, false); Beta_.run(this, "input", () -> gui.mouseMovedOrUp(x, y, b)); }
    @Override public void keyPressed(char c, int k, int x, int y) { ClientGuis.key_at(c, k); Beta_.run(this, "input", () -> gui.keyTyped(c, k == Keyboard.KEY_BACK ? 1 : k)); }

    Slot over;
    @Override public void slot_click(int x, int y, int b) { if (b >= 0) super.mouseClicked(x, y, b); }
    @Override public void slot_release(int x, int y, int b) { super.mouseReleased(x, y, b); }
    @Override public void slot_key(char c, int k) {
        int mx = org.lwjgl.input.Mouse.getX() * width / mc.resolution.getWidthScreenCoords(), my = height - org.lwjgl.input.Mouse.getY() * height / mc.resolution.getHeightScreenCoords() - 1;
        super.keyPressed(c, k, mx, my);
    }
    @Override public void draw_slots(int mx, int my, float pt) {
        size();
        over = null;
        GLRenderer.pushFrame();
        GLRenderer.modelM4f().translate((width - xSize) / 2, (height - ySize) / 2, 0F);
        for (Slot s : inventorySlots.slots) {
            if (s instanceof SlotCreative) continue;
            boolean on = getIsMouseOverSlot(s, mx, my);
            if (!itemDragHandler.isSlotDragged(s)) itemElement.render(s.getItemStack(), s.x, s.y, on, s);
            if (on) over = s;
        }
        if (GameSettings.ENABLE_ITEM_DRAGGING.value) itemDragHandler.drawScreen(mx, my, pt);
        GLRenderer.popFrame();
    }
    @Override public void draw_held(int mx, int my, float pt) {
        Draw.done();
        ItemStack held = mc.thePlayer.inventory.getHeldItemStack(), as = GameSettings.ENABLE_ITEM_DRAGGING.value ? itemDragHandler.getHeldItemRenderOverride() : null;
        GLRenderer.pushFrame();
        GLRenderer.modelM4f().translate(0F, 0F, 100F);
        if (as != null || held != null) itemElement.render(as != null ? as : held, mx - 8, my - 8);
        GLRenderer.popFrame();
        Draw.done();
        if (held != null || over == null || !over.hasItem()) return;
        String s = tooltipElement.getTooltipText(over.getItemStack(), net.minecraft.client.option.enums.DescriptionPromptEnum.showDescription(), over);
        if (!s.isEmpty()) tooltipElement.render(s, mx, my, 12, -12);
    }
}
