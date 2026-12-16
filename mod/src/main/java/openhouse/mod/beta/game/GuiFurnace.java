package openhouse.mod.beta.game;

import net.minecraft.core.block.entity.TileEntityFurnace;
import net.minecraft.core.player.inventory.container.ContainerInventory;
import openhouse.mod.beta.client.GL11;

public class GuiFurnace extends GuiContainer {
    public TileEntityFurnace furnaceInventory;

    public GuiFurnace(ContainerInventory p, TileEntityFurnace te) { super(new ContainerFurnace(p, te)); furnaceInventory = te; }
    @Override public void drawGuiContainerForegroundLayer() {
        fontRenderer.drawString("Furnace", 60, 6, 4210752);
        fontRenderer.drawString("Inventory", 8, ySize - 96 + 2, 4210752);
    }
    @Override public void drawGuiContainerBackgroundLayer(float pt) {
        int tex = mc.field_2814.getTexture("/gui/furnace.png"), l = (width - xSize) / 2, t = (height - ySize) / 2;
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        mc.field_2814.bindTexture(tex);
        drawTexturedModalRect(l, t, 0, 0, xSize, ySize);
        if (furnaceInventory.isBurning()) {
            int n = furnaceInventory.getBurnTimeRemainingScaled(12);
            drawTexturedModalRect(l + 56, t + 36 + 12 - n, 176, 12 - n, 14, n + 2);
        }
        drawTexturedModalRect(l + 79, t + 34, 176, 14, furnaceInventory.getCookProgressScaled(24) + 1, 16);
    }
}
