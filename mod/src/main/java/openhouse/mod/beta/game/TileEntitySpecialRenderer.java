package openhouse.mod.beta.game;

import net.minecraft.core.block.entity.TileEntity;
import net.minecraft.core.world.World;

public abstract class TileEntitySpecialRenderer {
    public TileEntityRenderer tileEntityRenderer = TileEntityRenderer.instance;
    public abstract void renderTileEntityAt(TileEntity t, double x, double y, double z, float pt);
    public void bindTextureByName(String path) { RenderEngine re = tileEntityRenderer.renderEngine; re.bindTexture(re.getTexture(path)); }
    public void setTileEntityRenderer(TileEntityRenderer r) { tileEntityRenderer = r; }
    public void method_1062(World w) { }
    public FontRenderer getFontRenderer() { return tileEntityRenderer.getFontRenderer(); }
}
