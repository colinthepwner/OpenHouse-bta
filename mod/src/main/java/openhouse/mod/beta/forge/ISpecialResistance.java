package openhouse.mod.beta.forge;

import net.minecraft.core.entity.Entity;
import net.minecraft.core.world.World;

public interface ISpecialResistance {
    float getSpecialExplosionResistance(World w, int x, int y, int z, double ex, double ey, double ez, Entity by);
}
