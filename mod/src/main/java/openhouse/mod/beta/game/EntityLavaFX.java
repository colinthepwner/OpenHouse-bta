package openhouse.mod.beta.game;

import net.minecraft.core.world.World;

public class EntityLavaFX extends EntityFX {
    public float field_618;
    public EntityLavaFX(World w, double x, double y, double z) {
        super(w, x, y, z, 0, 0, 0);
        xd *= 0.8f; yd = random.nextFloat() * 0.4f + 0.05f; zd *= 0.8f;
        field_618 = particleScale *= random.nextFloat() * 2f + 0.2f;
        particleMaxAge = (int) (16 / (Math.random() * 0.8 + 0.2));
        particleTextureIndex = 49;
    }
    @Override public float getEntityBrightness(float pt) { return 1f; }
    @Override public void renderParticle(Tessellator t, float pt, float rx, float rxz, float rz, float ryz, float rxy) {
        float f = (particleAge + pt) / particleMaxAge;
        particleScale = field_618 * (1f - f * f);
        super.renderParticle(t, pt, rx, rxz, rz, ryz, rxy);
    }
    @Override public void onUpdate() {
        age();
        if (random.nextFloat() > (float) particleAge / particleMaxAge) openhouse.mod.beta.SWorld.spawnParticle(world, "smoke", x, y, z, xd, yd, zd);
        yd -= 0.03;
        go(0.999f, false);
    }
    @Override String kind() { return "lava"; }
}
