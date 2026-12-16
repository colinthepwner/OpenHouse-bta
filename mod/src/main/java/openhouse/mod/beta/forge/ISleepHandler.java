package openhouse.mod.beta.forge;

import net.minecraft.core.entity.player.Player;
import openhouse.mod.beta.game.EnumStatus;

public interface ISleepHandler {
    EnumStatus sleepInBedAt(Player p, int x, int y, int z);
}
