package openhouse.mod.beta.game;

import net.minecraft.core.entity.Entity;
import net.minecraft.core.entity.Mob;
import net.minecraft.core.entity.animal.MobSquid;
import openhouse.mod.beta.client.GL11;

public class RenderSquid extends RenderLiving {
    public RenderSquid(ModelBase m, float shadow) { super(m, shadow); }
    public void method_529(MobSquid s, double x, double y, double z, float yaw, float pt) { super.doRenderLiving(s, x, y, z, yaw, pt); }
    public void method_531(MobSquid s, float age, float body, float pt) {
        GL11.glTranslatef(0f, 0.5f, 0f);
        GL11.glRotatef(180f - body, 0f, 1f, 0f);
        GL11.glRotatef(lerp(s.xBodyRotO, s.xBodyRot, pt), 1f, 0f, 0f);
        GL11.glRotatef(lerp(s.zBodyRotO, s.zBodyRot, pt), 0f, 1f, 0f);
        GL11.glTranslatef(0f, -1.2f, 0f);
    }
    public void method_530(MobSquid s, float pt) { }
    public float method_532(MobSquid s, float pt) { return lerp(s.oldTentacleAngle, s.tentacleAngle, pt); }
    @Override public void preRenderCallback(Mob e, float pt) { if (e instanceof MobSquid) method_530((MobSquid) e, pt); }
    @Override public float method_828(Mob e, float pt) { return e instanceof MobSquid ? method_532((MobSquid) e, pt) : super.method_828(e, pt); }
    @Override public void rotateCorpse(Mob e, float age, float body, float pt) { if (e instanceof MobSquid) method_531((MobSquid) e, age, body, pt); else super.rotateCorpse(e, age, body, pt); }
    @Override public void doRenderLiving(Mob e, double x, double y, double z, float yaw, float pt) {
        if (e instanceof MobSquid) method_529((MobSquid) e, x, y, z, yaw, pt); else super.doRenderLiving(e, x, y, z, yaw, pt);
    }
    @Override public void doRender(Entity e, double x, double y, double z, float yaw, float pt) { if (e instanceof Mob) doRenderLiving((Mob) e, x, y, z, yaw, pt); }
}
