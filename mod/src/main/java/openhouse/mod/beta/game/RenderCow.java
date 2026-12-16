package openhouse.mod.beta.game;

import net.minecraft.core.entity.Entity;
import net.minecraft.core.entity.Mob;
import net.minecraft.core.entity.animal.MobCow;

public class RenderCow extends RenderLiving {
    public RenderCow(ModelBase m, float shadow) { super(m, shadow); }
    public void renderCow(MobCow c, double x, double y, double z, float yaw, float pt) { super.doRenderLiving(c, x, y, z, yaw, pt); }
    @Override public void doRenderLiving(Mob e, double x, double y, double z, float yaw, float pt) {
        if (e instanceof MobCow) renderCow((MobCow) e, x, y, z, yaw, pt); else super.doRenderLiving(e, x, y, z, yaw, pt);
    }
    @Override public void doRender(Entity e, double x, double y, double z, float yaw, float pt) { if (e instanceof Mob) doRenderLiving((Mob) e, x, y, z, yaw, pt); }
}
