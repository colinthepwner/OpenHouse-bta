package openhouse.mod.beta.game;

import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.util.phys.AABB;
import net.minecraft.core.world.World;
import openhouse.mod.beta.Beta;
import openhouse.mod.beta.SAABB;
import openhouse.mod.beta.SWorld;
import openhouse.mod.beta.client.Eye;
import openhouse.mod.beta.client.GL11;

public class RenderGlobal {
    public RenderEngine renderEngine;
    public World worldObj;
    public void world(World w) { worldObj = w; }

    public float damagePartialTime;
    static World w() { return Minecraft.theMinecraft.field_2804; }
    public void markBlockAndNeighborsNeedsUpdate(int x, int y, int z) { markBlockRangeNeedsUpdate(x, y, z, x, y, z); }
    public void markBlockRangeNeedsUpdate(int x0, int y0, int z0, int x1, int y1, int z1) { if (w() != null) SWorld.markBlocksDirty(w(), x0, y0, z0, x1, y1, z1); }
    public void method_1543(int x0, int y0, int z0, int x1, int y1, int z1) { markBlockRangeNeedsUpdate(x0, y0, z0, x1, y1, z1); }
    public void spawnParticle(String n, double x, double y, double z, double vx, double vy, double vz) { if (w() != null) SWorld.spawnParticle(w(), n, x, y, z, vx, vy, vz); }
    public void playSound(String n, double x, double y, double z, float vol, float pitch) { if (w() != null) SWorld.playSoundEffect(w(), x, y, z, n, vol, pitch); }
    public void loadRenderers() { if (!openhouse.mod.beta.Beta.server()) openhouse.mod.beta.client.Brush.remesh(); }
    public void updateAllRenderers() { loadRenderers(); }
    public void updateClouds() { }

    public void drawBlockBreaking(Player p, MovingObjectPosition hit, int i, ItemStack s, float pt) { if (i == 0 && hit != null && damagePartialTime > 0f && !Beta.server()) Eye.cracks(hit, damagePartialTime, pt); }
    public void drawSelectionBox(Player p, MovingObjectPosition hit, int i, ItemStack s, float pt) {
        if (i != 0 || hit == null || hit.typeOfHit != EnumMovingObjectType.TILE || w() == null || Beta.server()) return;
        GL11.glEnable(3042);
        GL11.glBlendFunc(770, 771);
        GL11.glColor4f(0f, 0f, 0f, 0.4f);
        GL11.glLineWidth(2f);
        GL11.glDisable(3553);
        GL11.glDepthMask(false);
        AABB b = Eye.box(w(), hit.blockX, hit.blockY, hit.blockZ);
        if (b != null) drawOutlinedBoundingBox(SAABB.getOffsetBoundingBox(SAABB.expand(b, 0.002, 0.002, 0.002), -RenderManager.renderPosX, -RenderManager.renderPosY, -RenderManager.renderPosZ));
        GL11.glDepthMask(true);
        GL11.glEnable(3553);
        GL11.glDisable(3042);
    }
    private void drawOutlinedBoundingBox(AABB b) {
        Tessellator t = Tessellator.instance;
        double[] x = { b.minX, b.maxX, b.maxX, b.minX, b.minX }, z = { b.minZ, b.minZ, b.maxZ, b.maxZ, b.minZ };
        for (double y : new double[]{ b.minY, b.maxY }) { t.startDrawing(3); for (int k = 0; k < 5; k++) t.addVertex(x[k], y, z[k]); t.draw(); }
        t.startDrawing(1);
        for (int k = 0; k < 4; k++) { t.addVertex(x[k], b.minY, z[k]); t.addVertex(x[k], b.maxY, z[k]); }
        t.draw();
    }
}
