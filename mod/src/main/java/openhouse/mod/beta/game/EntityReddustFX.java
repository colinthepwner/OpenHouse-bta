package openhouse.mod.beta.game;

import net.minecraft.core.world.World;

public class EntityReddustFX extends EntityFX {
    public float field_1191;
    public final float r, g, b;
    public EntityReddustFX(World w, double x, double y, double z, float r, float g, float b) { this(w, x, y, z, 1f, r, g, b); }
    public EntityReddustFX(World w, double x, double y, double z, float size, float r, float g, float b) {
        super(w, x, y, z, 0, 0, 0);
        xd *= 0.1f; yd *= 0.1f; zd *= 0.1f;
        if (r == 0f) r = 1f;
        this.r = r; this.g = g; this.b = b;
        float f = (float) Math.random() * 0.4f + 0.6f;
        particleRed = ((float) Math.random() * 0.2f + 0.8f) * r * f;
        particleGreen = ((float) Math.random() * 0.2f + 0.8f) * g * f;
        particleBlue = ((float) Math.random() * 0.2f + 0.8f) * b * f;
        field_1191 = particleScale *= 0.75f * size;
        particleMaxAge = (int) ((int) (8 / (Math.random() * 0.8 + 0.2)) * size);
    }
    @Override public void renderParticle(Tessellator t, float pt, float rx, float rxz, float rz, float ryz, float rxy) {
        particleScale = field_1191 * ramp((particleAge + pt) / particleMaxAge * 32f);
        super.renderParticle(t, pt, rx, rxz, rz, ryz, rxy);
    }
    @Override public void onUpdate() { age(); puff(); go(0.96f, true); }
    @Override String kind() { return "puffrgb"; }
    @Override int kind_data() { return -1; }
    float[] rgb() { return new float[]{ r, g, b }; }
}
