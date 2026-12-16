package openhouse.mod.beta.game;

import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.world.World;
import openhouse.mod.beta.SItem;

public class ItemBoat extends Item {
    public ItemBoat(int id) { super(id); setMaxStackSize(1); }
    @Override public ItemStack onItemRightClick(ItemStack s, World w, Player p) { return SItem.onItemRightClick(SItem.item(333), s, w, p); }
}
