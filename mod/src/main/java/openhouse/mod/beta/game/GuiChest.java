package openhouse.mod.beta.game;

import openhouse.mod.beta.client.GL11;

public class GuiChest extends GuiContainer {
    public IInventory upperChestInventory;
    public IInventory lowerChestInventory;
    public int inventoryRows = 0;

    public GuiChest(IInventory p, IInventory c) {
        super(new ContainerChest(p, c));
        upperChestInventory = p;
        lowerChestInventory = c;
        inventoryRows = c.getSizeInventory() / 9;
        ySize = 114 + inventoryRows * 18;
    }
    @Override public void drawGuiContainerForegroundLayer() {
        fontRenderer.drawString(lowerChestInventory.getInvName(), 8, 6, 4210752);
        fontRenderer.drawString(upperChestInventory.getInvName(), 8, ySize - 96 + 2, 4210752);
    }
    @Override public void drawGuiContainerBackgroundLayer(float pt) {
        int tex = mc.field_2814.getTexture("/gui/container.png"), l = (width - xSize) / 2, t = (height - ySize) / 2;
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        mc.field_2814.bindTexture(tex);
        drawTexturedModalRect(l, t, 0, 0, xSize, inventoryRows * 18 + 17);
        drawTexturedModalRect(l, t + inventoryRows * 18 + 17, 0, 126, xSize, 96);
    }
}
