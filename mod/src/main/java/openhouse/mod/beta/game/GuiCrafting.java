package openhouse.mod.beta.game;

import net.minecraft.core.player.inventory.container.ContainerInventory;
import net.minecraft.core.world.World;
import openhouse.mod.beta.client.GL11;

public class GuiCrafting extends GuiContainer {
    public GuiCrafting(ContainerInventory p, World w, int x, int y, int z) { super(new ContainerWorkbench(p, w, x, y, z)); }
    @Override public void onGuiClosed() {
        super.onGuiClosed();
        if (mc.field_2804 == null || !mc.field_2804.isClientSide) inventorySlots.onCraftGuiClosed(mc.field_2806);
    }
    @Override public void drawGuiContainerForegroundLayer() {
        fontRenderer.drawString("Crafting", 28, 6, 4210752);
        fontRenderer.drawString("Inventory", 8, ySize - 96 + 2, 4210752);
    }
    @Override public void drawGuiContainerBackgroundLayer(float pt) {
        int tex = mc.field_2814.getTexture("/gui/crafting.png"), l = (width - xSize) / 2, t = (height - ySize) / 2;
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        mc.field_2814.bindTexture(tex);
        drawTexturedModalRect(l, t, 0, 0, xSize, ySize);
    }
}
