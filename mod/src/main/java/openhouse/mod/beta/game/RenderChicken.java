package openhouse.mod.beta.game;

import net.minecraft.core.entity.Entity;
import net.minecraft.core.entity.Mob;
import net.minecraft.core.entity.animal.MobChicken;

public class RenderChicken extends RenderLiving {
    public RenderChicken(ModelBase m, float shadow) { super(m, shadow); }
    public void renderChicken(MobChicken c, double x, double y, double z, float yaw, float pt) { super.doRenderLiving(c, x, y, z, yaw, pt); }
    public float getWingRotation(MobChicken c, float pt) { return (MathHelper.sin(lerp(c.oFlap, c.flap, pt)) + 1f) * lerp(c.oFlapSpeed, c.flapSpeed, pt); }
    @Override public float method_828(Mob e, float pt) { return e instanceof MobChicken ? getWingRotation((MobChicken) e, pt) : super.method_828(e, pt); }
    @Override public void doRenderLiving(Mob e, double x, double y, double z, float yaw, float pt) {
        if (e instanceof MobChicken) renderChicken((MobChicken) e, x, y, z, yaw, pt); else super.doRenderLiving(e, x, y, z, yaw, pt);
    }
    @Override public void doRender(Entity e, double x, double y, double z, float yaw, float pt) { if (e instanceof Mob) doRenderLiving((Mob) e, x, y, z, yaw, pt); }
}
