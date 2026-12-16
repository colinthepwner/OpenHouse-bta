package openhouse.mod.beta.game;

import net.minecraft.core.block.entity.TileEntitySign;

public class GuiEditSign extends GuiScreen {
    public String screenTitle = "Edit sign message:";
    public TileEntitySign entitySign;
    public GuiEditSign(TileEntitySign te) { entitySign = te; }
}
