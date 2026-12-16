package openhouse.mod.beta.game;

import net.minecraft.core.item.ItemStack;
import openhouse.mod.beta.SItemStack;

public class ItemCoal extends Item {
    public ItemCoal(int id) { super(id); setHasSubtypes(true); setMaxDamage(0); }
    @Override public String getItemNameIS(ItemStack s) { return SItemStack.get_itemDamage(s) == 1 ? "item.charcoal" : "item.coal"; }
}
