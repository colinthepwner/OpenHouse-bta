package openhouse.mod.beta.game;

import net.minecraft.core.world.World;

public class EntityNoteFX extends EntityFX {
    public float field_106;
    public EntityNoteFX(World w, double x, double y, double z, double vx, double vy, double vz) { this(w, x, y, z, vx, vy, vz, 2f); }
    public EntityNoteFX(World w, double x, double y, double z, double vx, double vy, double vz, float size) {
        super(w, x, y, z, vx, 0, 0);
        xd *= 0.01f; yd = yd * 0.01f + 0.2; zd *= 0.01f;
        particleRed = hue(vx, 0f); particleGreen = hue(vx, 0.33333334f); particleBlue = hue(vx, 0.6666667f);
        field_106 = particleScale *= 0.75f * size;
        particleMaxAge = 6;
        particleTextureIndex = 64;
    }
    static float hue(double n, float at) { return MathHelper.sin(((float) n + at) * (float) Math.PI * 2f) * 0.65f + 0.35f; }
    @Override public void renderParticle(Tessellator t, float pt, float rx, float rxz, float rz, float ryz, float rxy) {
        particleScale = field_106 * ramp((particleAge + pt) / particleMaxAge * 32f);
        super.renderParticle(t, pt, rx, rxz, rz, ryz, rxy);
    }
    @Override public void onUpdate() { age(); go(0.66f, true); }
    @Override String kind() { return "note"; }
    @Override int kind_data() { return (int) Math.round(vx * 24); }
}
