package openhouse.mod.beta.game;

import net.minecraft.core.world.World;

public class EntitySnowShovelFX extends EntityFX {
    public float field_1769;
    public EntitySnowShovelFX(World w, double x, double y, double z, double vx, double vy, double vz) { this(w, x, y, z, vx, vy, vz, 1f); }
    public EntitySnowShovelFX(World w, double x, double y, double z, double vx, double vy, double vz, float size) {
        super(w, x, y, z, vx, vy, vz);
        xd = xd * 0.1f + vx; yd = yd * 0.1f + vy; zd = zd * 0.1f + vz;
        particleRed = particleGreen = particleBlue = 1f - (float) (Math.random() * 0.3f);
        field_1769 = particleScale *= 0.75f * size;
        particleMaxAge = (int) ((int) (8 / (Math.random() * 0.8 + 0.2)) * size);
    }
    @Override public void renderParticle(Tessellator t, float pt, float rx, float rxz, float rz, float ryz, float rxy) {
        particleScale = field_1769 * ramp((particleAge + pt) / particleMaxAge * 32f);
        super.renderParticle(t, pt, rx, rxz, rz, ryz, rxy);
    }
    @Override public void onUpdate() { age(); puff(); yd -= 0.03; go(0.99f, false); }
    @Override String kind() { return "snowshovel"; }
}
