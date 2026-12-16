package openhouse.mod.beta.ml;

import net.minecraft.core.entity.player.Player;
import net.minecraft.core.world.World;

public interface IInterceptHarvest {
    boolean canIntercept(World w, Player p, Loc at, int id, int meta);
    void intercept(World w, Player p, Loc at, int id, int meta);
}
