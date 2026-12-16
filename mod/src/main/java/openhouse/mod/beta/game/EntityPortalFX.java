package openhouse.mod.beta.game;

import net.minecraft.core.world.World;

public class EntityPortalFX extends EntityFX {
    public float field_2149;
    public double field_2150, field_2151, field_2152;
    public EntityPortalFX(World w, double x, double y, double z, double vx, double vy, double vz) {
        super(w, x, y, z, vx, vy, vz);
        xd = vx; yd = vy; zd = vz;
        field_2150 = this.x = x; field_2151 = this.y = y; field_2152 = this.z = z;
        float f = random.nextFloat() * 0.6f + 0.4f;
        field_2149 = particleScale = random.nextFloat() * 0.2f + 0.5f;
        particleRed = 0.9f * f; particleGreen = 0.3f * f; particleBlue = f;
        particleMaxAge = (int) (Math.random() * 10) + 40;
        setNoPhysics(true);
        particleTextureIndex = (int) (Math.random() * 8);
    }
    @Override public void renderParticle(Tessellator t, float pt, float rx, float rxz, float rz, float ryz, float rxy) {
        float f = 1f - (particleAge + pt) / particleMaxAge;
        particleScale = field_2149 * (1f - f * f);
        super.renderParticle(t, pt, rx, rxz, rz, ryz, rxy);
    }
    @Override public float getEntityBrightness(float pt) {
        float f = (float) particleAge / particleMaxAge;
        f *= f;
        return glow(super.getEntityBrightness(pt), f * f);
    }
    @Override public void onUpdate() {
        float f = (float) particleAge / particleMaxAge, g = 1f - (-f + f * f * 2f);
        age();
        x = field_2150 + xd * g; y = field_2151 + yd * g + (1f - f); z = field_2152 + zd * g;
    }
    @Override String kind() { return "portal"; }
}
