package openhouse.mod.beta.game;

import net.minecraft.client.render.EntityRendererDispatcher;
import net.minecraft.client.render.entity.EntityRendererFishingBobber;
import net.minecraft.client.render.renderer.GLRenderer;
import net.minecraft.core.entity.Entity;
import net.minecraft.core.entity.EntityFishingBobber;

public class RenderFish extends Render {
    public EntityRendererFishingBobber bta;
    public void method_1800(EntityFishingBobber e, double x, double y, double z, float yaw, float pt) {
        if (bta == null) { bta = new EntityRendererFishingBobber(); bta.init(EntityFishingBobber.class, EntityRendererDispatcher.instance); }
        bta.render(GLRenderer.getTessellator(), e, x, y, z, yaw, pt);
    }
    @Override public void doRender(Entity e, double x, double y, double z, float yaw, float pt) { if (e instanceof EntityFishingBobber) method_1800((EntityFishingBobber) e, x, y, z, yaw, pt); }
}
