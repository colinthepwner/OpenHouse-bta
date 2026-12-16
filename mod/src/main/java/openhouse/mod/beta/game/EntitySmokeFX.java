package openhouse.mod.beta.game;

import net.minecraft.core.world.World;

public class EntitySmokeFX extends EntityFX {
    public float field_2634;
    public final boolean big;
    public EntitySmokeFX(World w, double x, double y, double z, double vx, double vy, double vz) { this(w, x, y, z, vx, vy, vz, 1f); }
    public EntitySmokeFX(World w, double x, double y, double z, double vx, double vy, double vz, float size) {
        super(w, x, y, z, vx, vy, vz);
        big = size > 1.5f;

        float f = (float) (Math.random() + Math.random() + 1) * 0.15f * 0.4f * 0.1f;
        double a = Math.random() * 2 - 1, b = Math.random() * 2 - 1, c = Math.random() * 2 - 1, l = Math.max(1e-4, Math.sqrt(a * a + b * b + c * c));
        xd = a / l * f + vx; yd = b / l * f + 0.01f + vy; zd = c / l * f + vz;
        particleRed = particleGreen = particleBlue = (float) (Math.random() * 0.3f);
        field_2634 = particleScale *= 0.75f * size;
        particleMaxAge = (int) ((int) (8 / (Math.random() * 0.8 + 0.2)) * size);
    }
    @Override public void renderParticle(Tessellator t, float pt, float rx, float rxz, float rz, float ryz, float rxy) {
        particleScale = field_2634 * ramp((particleAge + pt) / particleMaxAge * 32f);
        super.renderParticle(t, pt, rx, rxz, rz, ryz, rxy);
    }
    @Override public void onUpdate() { age(); puff(); yd += 0.004; go(0.96f, true); }
    @Override String kind() { return big ? "largesmoke" : "smoke"; }
}
