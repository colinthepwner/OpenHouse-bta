package openhouse.mod.beta.game;

import net.minecraft.core.entity.Entity;
import net.minecraft.core.world.World;

public class EntityPickupFX extends EntityFX {
    public Entity field_537, field_538;
    public int field_539 = 0, field_540 = 3;
    public float field_541;
    public EntityPickupFX(World w, Entity what, Entity who, float up) {
        super(w, what.x, what.y, what.z, what.xd, what.yd, what.zd);
        field_537 = what; field_538 = who; field_541 = up;
    }
    @Override public void renderParticle(Tessellator t, float pt, float rx, float rxz, float rz, float ryz, float rxy) {
        float f = (field_539 + pt) / field_540;
        f *= f;
        Entity a = field_537, b = field_538;
        double px = a.x + (b.xo + (b.x - b.xo) * pt - a.x) * f, py = a.y + (b.yo + (b.y - b.yo) * pt + field_541 - a.y) * f, pz = a.z + (b.zo + (b.z - b.zo) * pt - a.z) * f;
        RenderManager.instance.renderEntityWithPosYaw(a, (float) (px - interpPosX), (float) (py - interpPosY), (float) (pz - interpPosZ), a.yRot, pt);
    }
    @Override public void onUpdate() { if (++field_539 == field_540) setEntityDead(); }
    @Override public int getFXLayer() { return 3; }
}
