package openhouse.mod.beta.game;

import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.world.World;
import openhouse.mod.beta.SItem;
import openhouse.mod.beta.SItemStack;

public class ItemSoup extends ItemFood {
    public ItemSoup(int id, int heal) { super(id, heal, false); }
    @Override public ItemStack onItemRightClick(ItemStack s, World w, Player p) {
        super.onItemRightClick(s, w, p);
        return SItemStack.make(SItem.item(281));
    }
}
