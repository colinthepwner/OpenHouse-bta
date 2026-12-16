package openhouse.mod.beta.game;

import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.world.World;
import openhouse.mod.beta.SItem;

public class ItemFishingRod extends Item {
    public ItemFishingRod(int id) { super(id); setMaxDamage(64); }
    @Override public ItemStack onItemRightClick(ItemStack s, World w, Player p) { return SItem.onItemRightClick(SItem.item(346), s, w, p); }
    @Override public boolean isFull3D() { return true; }
    @Override public boolean shouldRotateAroundWhenRendering() { return true; }
}
