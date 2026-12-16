package openhouse.mod.beta.game;

import net.minecraft.core.entity.Entity;
import net.minecraft.core.entity.EntityPrimedTNT;
import openhouse.mod.beta.client.GL11;

public class RenderTNTPrimed extends Render {
    public RenderBlocks blockRenderer = new RenderBlocks();
    public RenderTNTPrimed() { shadowSize = 0.5f; }
    public void method_1740(EntityPrimedTNT e, double x, double y, double z, float yaw, float pt) {
        GL11.glPushMatrix();
        GL11.glTranslatef((float) x, (float) y, (float) z);
        float left = e.fuse - pt + 1f;
        if (left < 10f) {
            float f = Math.max(0f, Math.min(1f, 1f - left / 10f));
            f *= f; f *= f;
            GL11.glScalef(1f + f * 0.3f, 1f + f * 0.3f, 1f + f * 0.3f);
        }
        loadTexture("/terrain.png");
        blockRenderer.renderBlockOnInventory(Block.tnt, 0, openhouse.mod.beta.SEntity.getEntityBrightness(e, pt));
        if (e.fuse / 5 % 2 == 0) {
            GL11.glDisable(3553);
            GL11.glDisable(2896);
            GL11.glEnable(3042);
            GL11.glBlendFunc(770, 772);
            GL11.glColor4f(1f, 1f, 1f, (1f - left / 100f) * 0.8f);
            blockRenderer.renderBlockOnInventory(Block.tnt, 0, 1f);
            GL11.glColor4f(1f, 1f, 1f, 1f);
            GL11.glDisable(3042);
            GL11.glEnable(2896);
            GL11.glEnable(3553);
        }
        GL11.glPopMatrix();
    }
    @Override public void doRender(Entity e, double x, double y, double z, float yaw, float pt) { if (e instanceof EntityPrimedTNT) method_1740((EntityPrimedTNT) e, x, y, z, yaw, pt); }
}
