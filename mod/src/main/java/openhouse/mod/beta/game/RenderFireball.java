package openhouse.mod.beta.game;

import net.minecraft.core.entity.Entity;
import net.minecraft.core.entity.projectile.ProjectileFireball;
import openhouse.mod.beta.client.GL11;

public class RenderFireball extends Render {
    public void method_1207(ProjectileFireball f, double x, double y, double z, float yaw, float pt) {
        GL11.glPushMatrix();
        GL11.glTranslatef((float) x, (float) y, (float) z);
        GL11.glScalef(2f, 2f, 2f);
        loadTexture("/gui/items.png");
        facing(46, 0.25f);
        GL11.glPopMatrix();
    }
    @Override public void doRender(Entity e, double x, double y, double z, float yaw, float pt) { if (e instanceof ProjectileFireball) method_1207((ProjectileFireball) e, x, y, z, yaw, pt); }
}
