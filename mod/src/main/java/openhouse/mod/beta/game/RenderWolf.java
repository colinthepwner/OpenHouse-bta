package openhouse.mod.beta.game;

import net.minecraft.core.entity.Entity;
import net.minecraft.core.entity.Mob;
import net.minecraft.core.entity.animal.MobWolf;

public class RenderWolf extends RenderLiving {
    public RenderWolf(ModelBase m, float shadow) { super(m, shadow); }
    public void renderWolf(MobWolf w, double x, double y, double z, float yaw, float pt) { super.doRenderLiving(w, x, y, z, yaw, pt); }
    public float method_1981(MobWolf w, float pt) { return openhouse.mod.beta.SEntity.getTailRotation(w); }
    public void method_1982(MobWolf w, float pt) { }
    @Override public void preRenderCallback(Mob e, float pt) { if (e instanceof MobWolf) method_1982((MobWolf) e, pt); }
    @Override public float method_828(Mob e, float pt) { return e instanceof MobWolf ? method_1981((MobWolf) e, pt) : super.method_828(e, pt); }
    @Override public void doRenderLiving(Mob e, double x, double y, double z, float yaw, float pt) {
        if (e instanceof MobWolf) renderWolf((MobWolf) e, x, y, z, yaw, pt); else super.doRenderLiving(e, x, y, z, yaw, pt);
    }
    @Override public void doRender(Entity e, double x, double y, double z, float yaw, float pt) {
        if (e instanceof MobWolf) renderWolf((MobWolf) e, x, y, z, yaw, pt); else super.doRender(e, x, y, z, yaw, pt);
    }
}
