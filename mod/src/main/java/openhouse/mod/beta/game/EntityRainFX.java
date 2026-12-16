package openhouse.mod.beta.game;

import net.minecraft.core.world.World;

public class EntityRainFX extends EntityFX {
    public EntityRainFX(World w, double x, double y, double z) {
        super(w, x, y, z, 0, 0, 0);
        xd *= 0.3f; yd = (float) Math.random() * 0.2f + 0.1f; zd *= 0.3f;
        particleTextureIndex = 19 + random.nextInt(4);
        setSize(0.01f, 0.01f);
        particleGravity = 0.06f;
        particleMaxAge = (int) (8 / (Math.random() * 0.8 + 0.2));
    }
    @Override public void onUpdate() {
        xo = x; yo = y; zo = z;
        yd -= particleGravity;
        moveEntity(xd, yd, zd);
        xd *= 0.98f; yd *= 0.98f; zd *= 0.98f;
        if (particleMaxAge-- <= 0) setEntityDead();
        if (onGround) {
            if (Math.random() < 0.5) setEntityDead();
            xd *= 0.7f; zd *= 0.7f;
        }
        int bx = MathHelper.floor_double(x), by = MathHelper.floor_double(y), bz = MathHelper.floor_double(z);
        Material m = openhouse.mod.beta.SWorld.getBlockMaterial(world, bx, by, bz);
        if (m == null || !m.getIsLiquid() && !m.isSolid()) return;
        int d = openhouse.mod.beta.SWorld.getBlockMetadata(world, bx, by, bz);

        if (y < by + 1 - ((d >= 8 ? 0 : d) + 1) / 9f) setEntityDead();
    }
    @Override String kind() { return "splash"; }
}
