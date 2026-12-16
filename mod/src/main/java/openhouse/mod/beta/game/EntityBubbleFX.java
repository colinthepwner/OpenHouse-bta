package openhouse.mod.beta.game;

import net.minecraft.core.world.World;

public class EntityBubbleFX extends EntityFX {
    public EntityBubbleFX(World w, double x, double y, double z, double vx, double vy, double vz) {
        super(w, x, y, z, vx, vy, vz);
        particleTextureIndex = 32;
        setSize(0.02f, 0.02f);
        particleScale *= random.nextFloat() * 0.6f + 0.2f;
        xd = vx * 0.2f + kick(0.02f); yd = vy * 0.2f + kick(0.02f); zd = vz * 0.2f + kick(0.02f);
        particleMaxAge = (int) (8 / (Math.random() * 0.8 + 0.2));
    }
    @Override public void onUpdate() {
        xo = x; yo = y; zo = z;
        yd += 0.002;
        moveEntity(xd, yd, zd);
        xd *= 0.85f; yd *= 0.85f; zd *= 0.85f;
        if (openhouse.mod.beta.SWorld.getBlockMaterial(world, MathHelper.floor_double(x), MathHelper.floor_double(y), MathHelper.floor_double(z)) != Material.water) setEntityDead();
        if (particleMaxAge-- <= 0) setEntityDead();
    }
    @Override String kind() { return "bubble"; }
}
