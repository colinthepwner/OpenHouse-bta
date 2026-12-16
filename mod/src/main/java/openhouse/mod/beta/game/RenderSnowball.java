package openhouse.mod.beta.game;

import net.minecraft.core.entity.Entity;
import openhouse.mod.beta.client.GL11;

public class RenderSnowball extends Render {
    public int itemIconIndex;
    public RenderSnowball(int icon) { itemIconIndex = icon; }
    @Override public void doRender(Entity e, double x, double y, double z, float yaw, float pt) {
        GL11.glPushMatrix();
        GL11.glTranslatef((float) x, (float) y, (float) z);
        GL11.glScalef(0.5f, 0.5f, 0.5f);
        loadTexture("/gui/items.png");
        facing(itemIconIndex, 0.25f);
        GL11.glPopMatrix();
    }
}
