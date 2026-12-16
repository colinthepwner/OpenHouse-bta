package openhouse.mod.beta.game;

import net.minecraft.core.world.World;

public class EntitySplashFX extends EntityRainFX {
    public EntitySplashFX(World w, double x, double y, double z, double vx, double vy, double vz) {
        super(w, x, y, z);
        particleGravity = 0.04f;
        particleTextureIndex++;
        if (vy == 0 && (vx != 0 || vz != 0)) { xd = vx; yd = vy + 0.1; zd = vz; }
    }
}
