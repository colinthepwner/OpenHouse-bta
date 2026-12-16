package openhouse.mod.beta.forge;

import net.minecraft.core.entity.player.Player;

public interface ISpecialArmor {
    ArmorProperties getProperties(Player p, int dmg_start, int dmg_now);
}
