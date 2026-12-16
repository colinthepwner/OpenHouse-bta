package openhouse.mod.beta.forge;

import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.ItemStack;
import openhouse.mod.beta.game.MovingObjectPosition;
import openhouse.mod.beta.game.RenderGlobal;

public interface IHighlightHandler {
    boolean onBlockHighlight(RenderGlobal rg, Player p, MovingObjectPosition hit, int i, ItemStack s, float f);
}
