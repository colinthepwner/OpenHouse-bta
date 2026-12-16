package openhouse.mod.beta.ml;

import net.minecraft.core.world.World;

public interface IInterceptBlockSet {
    boolean canIntercept(World w, Loc at, int id);
    int intercept(World w, Loc at, int id);
}
