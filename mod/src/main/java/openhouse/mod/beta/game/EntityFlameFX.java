package openhouse.mod.beta.game;

import net.minecraft.core.world.World;

public class EntityFlameFX extends EntityFX {
    public float field_2400;
    public EntityFlameFX(World w, double x, double y, double z, double vx, double vy, double vz) {
        super(w, x, y, z, vx, vy, vz);
        xd = xd * 0.01f + vx; yd = yd * 0.01f + vy; zd = zd * 0.01f + vz;
        field_2400 = particleScale;
        particleMaxAge = (int) (8 / (Math.random() * 0.8 + 0.2)) + 4;
        setNoPhysics(true);
        particleTextureIndex = 48;
    }
    @Override public void renderParticle(Tessellator t, float pt, float rx, float rxz, float rz, float ryz, float rxy) {
        float f = (particleAge + pt) / particleMaxAge;
        particleScale = field_2400 * (1f - f * f * 0.5f);
        super.renderParticle(t, pt, rx, rxz, rz, ryz, rxy);
    }
    @Override public float getEntityBrightness(float pt) { return glow(super.getEntityBrightness(pt), 1f - ramp((particleAge + pt) / particleMaxAge)); }
    @Override public void onUpdate() { age(); go(0.96f, false); }
    @Override String kind() { return "flame"; }
}
