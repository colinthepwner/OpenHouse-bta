package openhouse.mod.beta.game;

import net.minecraft.core.player.inventory.menu.MenuAbstract;
import net.minecraft.core.player.inventory.slot.Slot;
import openhouse.mod.beta.Pen;
import openhouse.mod.beta.client.GL11;

public abstract class GuiContainer extends GuiScreen {
    public static RenderItem itemRenderer = new RenderItem();
    public int xSize = 176;
    public int ySize = 166;
    public MenuAbstract inventorySlots;

    public GuiContainer(MenuAbstract m) { net.minecraft.client.Minecraft g = net.minecraft.client.Minecraft.getMinecraft(); inventorySlots = openhouse.mod.beta.SMenu.real(g == null ? null : g.thePlayer, m); }

    @Override public void initGui() {
        super.initGui();

        if (mc.field_2806 != null && (host != null || bta != null)) mc.field_2806.containerMenu = inventorySlots;
    }
    @Override public void drawScreen(int x, int y, float pt) {
        drawDefaultBackground();
        int l = (width - xSize) / 2, t = (height - ySize) / 2;
        GL11.glColor4f(1F, 1F, 1F, 1F);
        drawGuiContainerBackgroundLayer(pt);
        if (host != null) host.draw_slots(x, y, pt);
        Pen.P.flat();
        GL11.glPushMatrix();
        GL11.glTranslatef(l, t, 0.0F);
        drawGuiContainerForegroundLayer();
        GL11.glPopMatrix();
        super.drawScreen(x, y, pt);
        if (host != null) host.draw_held(x, y, pt);
        Pen.P.deep();
    }
    public void drawGuiContainerForegroundLayer() { }
    public abstract void drawGuiContainerBackgroundLayer(float pt);
    public void drawSlotInventory(Slot s) { Pen.P.slot(s); }
    public Slot getSlotAtPosition(int x, int y) {
        for (Slot s : inventorySlots.slots) if (getIsMouseOverSlot(s, x, y)) return s;
        return null;
    }
    public boolean getIsMouseOverSlot(Slot s, int x, int y) {
        x -= (width - xSize) / 2; y -= (height - ySize) / 2;
        return x >= s.x - 1 && x < s.x + 17 && y >= s.y - 1 && y < s.y + 17;
    }
    @Override public void mouseClicked(int x, int y, int btn) {
        super.mouseClicked(x, y, btn);
        if (host != null) host.slot_click(x, y, btn);
    }
    @Override public void mouseMovedOrUp(int x, int y, int btn) {
        super.mouseMovedOrUp(x, y, btn);
        if (host != null) host.slot_release(x, y, btn);
    }
    @Override public void keyTyped(char c, int key) {
        if (host != null) host.slot_key(c, key);
    }
    @Override public void onGuiClosed() { if (mc.field_2806 != null) mc.field_2801.method_1709(inventorySlots.containerId, mc.field_2806); }
    @Override public boolean doesGuiPauseGame() { return false; }
    @Override public void updateScreen() {
        super.updateScreen();
        if (!mc.field_2806.isAlive() || mc.field_2806.removed) mc.method_2112(null);
    }
}
