package openhouse.mod.beta.game;

import net.minecraft.core.block.entity.TileEntityDispenser;
import net.minecraft.core.player.inventory.container.ContainerInventory;
import openhouse.mod.beta.STileEntity;
import openhouse.mod.beta.client.GL11;

public class GuiDispenser extends GuiContainer {
    public GuiDispenser(ContainerInventory p, TileEntityDispenser te) { super(new ContainerDispenser(STileEntity.as_inv(p), te)); }
    @Override public void drawGuiContainerForegroundLayer() {
        fontRenderer.drawString("Dispenser", 60, 6, 4210752);
        fontRenderer.drawString("Inventory", 8, ySize - 96 + 2, 4210752);
    }
    @Override public void drawGuiContainerBackgroundLayer(float pt) {
        int tex = mc.field_2814.getTexture("/gui/trap.png"), l = (width - xSize) / 2, t = (height - ySize) / 2;
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        mc.field_2814.bindTexture(tex);
        drawTexturedModalRect(l, t, 0, 0, xSize, ySize);
    }
}
