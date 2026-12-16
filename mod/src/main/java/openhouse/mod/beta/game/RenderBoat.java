package openhouse.mod.beta.game;

import net.minecraft.core.entity.Entity;
import net.minecraft.core.entity.vehicle.EntityBoat;
import openhouse.mod.beta.client.GL11;

public class RenderBoat extends Render {
    public ModelBase modelBoat = new ModelBoat();
    public RenderBoat() { shadowSize = 0.5f; }
    public void method_595(EntityBoat b, double x, double y, double z, float yaw, float pt) {
        GL11.glPushMatrix();
        GL11.glTranslatef((float) x, (float) y, (float) z);
        GL11.glRotatef(180f - yaw, 0f, 1f, 0f);
        float t = b.boatTimeSinceHit - pt, d = Math.max(0f, b.boatCurrentDamage - pt);
        if (t > 0) GL11.glRotatef(MathHelper.sin(t) * t * d / 10f * b.boatRockDirection, 1f, 0f, 0f);
        loadTexture("/item/boat.png");
        GL11.glScalef(-1f, -1f, 1f);
        modelBoat.render(0f, 0f, -0.1f, 0f, 0f, 0.0625f);
        GL11.glPopMatrix();
    }
    @Override public void doRender(Entity e, double x, double y, double z, float yaw, float pt) { if (e instanceof EntityBoat) method_595((EntityBoat) e, x, y, z, yaw, pt); }
}
