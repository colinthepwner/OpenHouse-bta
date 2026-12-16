package openhouse.mod.beta.game;

import net.minecraft.client.render.EntityRendererDispatcher;
import net.minecraft.client.render.entity.EntityRendererLightningBolt;
import net.minecraft.client.render.renderer.GLRenderer;
import net.minecraft.core.entity.Entity;
import net.minecraft.core.entity.EntityLightning;

public class RenderLightningBolt extends Render {
    public EntityRendererLightningBolt bta;
    public void method_1793(EntityLightning e, double x, double y, double z, float yaw, float pt) {
        if (bta == null) { bta = new EntityRendererLightningBolt(); bta.init(EntityLightning.class, EntityRendererDispatcher.instance); }
        bta.render(GLRenderer.getTessellator(), e, x, y, z, yaw, pt);
    }
    @Override public void doRender(Entity e, double x, double y, double z, float yaw, float pt) { if (e instanceof EntityLightning) method_1793((EntityLightning) e, x, y, z, yaw, pt); }
}
