package openhouse.mod.beta.game;

import net.minecraft.core.world.World;

public class EntityExplodeFX extends EntityFX {
    public EntityExplodeFX(World w, double x, double y, double z, double vx, double vy, double vz) {
        super(w, x, y, z, vx, vy, vz);
        xd = vx + kick(0.05f); yd = vy + kick(0.05f); zd = vz + kick(0.05f);
        particleRed = particleGreen = particleBlue = random.nextFloat() * 0.3f + 0.7f;
        particleScale = random.nextFloat() * random.nextFloat() * 6f + 1f;
        particleMaxAge = (int) (16 / (random.nextFloat() * 0.8 + 0.2)) + 2;
    }
    @Override public void onUpdate() { age(); puff(); yd += 0.004; go(0.9f, false); }
    @Override String kind() { return "explode"; }
}
