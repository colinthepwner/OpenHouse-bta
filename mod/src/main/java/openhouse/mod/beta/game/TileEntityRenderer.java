package openhouse.mod.beta.game;

import net.minecraft.client.render.TileEntityRenderDispatcher;
import net.minecraft.client.render.renderer.GLRenderer;
import net.minecraft.core.block.entity.TileEntity;
import net.minecraft.core.entity.Mob;
import net.minecraft.core.world.World;
import openhouse.mod.beta.client.BetaTileRenderer;

import java.util.HashMap;
import java.util.Map;

@SuppressWarnings({"rawtypes", "unchecked"})
public class TileEntityRenderer {
    public static TileEntityRenderer instance = new TileEntityRenderer();
    public Map specialRendererMap = new HashMap();
    public FontRenderer fontRenderer;
    public static double staticPlayerX, staticPlayerY, staticPlayerZ;
    public RenderEngine renderEngine = new RenderEngine();
    public World worldObj;
    public Mob entityLivingPlayer;
    public float playerYaw, playerPitch;
    public double playerX, playerY, playerZ;

    public void look() {
        TileEntityRenderDispatcher d = TileEntityRenderDispatcher.instance;
        Minecraft mc = Minecraft.theMinecraft;
        worldObj = mc.field_2804; entityLivingPlayer = mc.field_2806; renderEngine = mc.field_2814; fontRenderer = mc.field_2815;
        playerYaw = d.viewLerpYaw; playerPitch = d.viewLerpPitch; playerX = d.viewLerpPosX; playerY = d.viewLerpPosY; playerZ = d.viewLerpPosZ;
        staticPlayerX = TileEntityRenderDispatcher.renderPosX; staticPlayerY = TileEntityRenderDispatcher.renderPosY; staticPlayerZ = TileEntityRenderDispatcher.renderPosZ;
    }

    public TileEntitySpecialRenderer getSpecialRendererForClass(Class c) { return BetaTileRenderer.wrap(TileEntityRenderDispatcher.instance.getRenderer(c)); }
    public boolean hasSpecialRenderer(TileEntity t) { return t != null && TileEntityRenderDispatcher.instance.hasRenderer(t); }
    public TileEntitySpecialRenderer getSpecialRendererForEntity(TileEntity t) { return t == null ? null : getSpecialRendererForClass(t.getClass()); }
    public void renderTileEntity(TileEntity t, float pt) {
        if (t.worldObj != null) GLRenderer.setLightmapCoord1i(t.worldObj.getLightmapCoord(t.tilePos.x, t.tilePos.y, t.tilePos.z, 0));
        GLRenderer.setColor3f(1f, 1f, 1f);
        renderTileEntityAt(t, t.tilePos.x - staticPlayerX, t.tilePos.y - staticPlayerY, t.tilePos.z - staticPlayerZ, pt);
    }
    public void renderTileEntityAt(TileEntity t, double x, double y, double z, float pt) {
        TileEntitySpecialRenderer r = getSpecialRendererForEntity(t);
        if (r != null) r.renderTileEntityAt(t, x, y, z, pt);
    }
    public void method_1273(World w) { worldObj = w; }
    public FontRenderer getFontRenderer() { return fontRenderer != null ? fontRenderer : Minecraft.theMinecraft.field_2815; }
}
