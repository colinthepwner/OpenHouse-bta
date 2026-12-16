package openhouse.mod.beta.game;

import net.minecraft.core.world.World;

public class EntityHeartFX extends EntityFX {
    public float field_1357;
    public EntityHeartFX(World w, double x, double y, double z, double vx, double vy, double vz) { this(w, x, y, z, vx, vy, vz, 2f); }
    public EntityHeartFX(World w, double x, double y, double z, double vx, double vy, double vz, float size) {
        super(w, x, y, z, 0, 0, 0);
        xd *= 0.01f; yd = yd * 0.01f + 0.1; zd *= 0.01f;
        field_1357 = particleScale *= 0.75f * size;
        particleMaxAge = 16;
        particleTextureIndex = 80;
    }
    @Override public void renderParticle(Tessellator t, float pt, float rx, float rxz, float rz, float ryz, float rxy) {
        particleScale = field_1357 * ramp((particleAge + pt) / particleMaxAge * 32f);
        super.renderParticle(t, pt, rx, rxz, rz, ryz, rxy);
    }
    @Override public void onUpdate() { age(); go(0.86f, true); }
    @Override String kind() { return "heart"; }
}
