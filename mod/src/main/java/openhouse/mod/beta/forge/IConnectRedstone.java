package openhouse.mod.beta.forge;

import net.minecraft.core.world.WorldSource;

public interface IConnectRedstone {
    boolean canConnectRedstone(WorldSource w, int x, int y, int z, int dir);
}
