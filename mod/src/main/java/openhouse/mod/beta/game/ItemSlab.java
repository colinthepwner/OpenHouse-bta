package openhouse.mod.beta.game;

import net.minecraft.core.item.ItemStack;
import openhouse.mod.beta.SItemStack;

public class ItemSlab extends ItemBlock {
    public ItemSlab(int id) { super(id); setMaxDamage(0); setHasSubtypes(true); }
    @Override public int getIconFromDamage(int d) { return Block.stairSingle.getBlockTextureFromSideAndMetadata(2, d); }
    @Override public int getPlacedBlockMetadata(int d) { return d; }
    @Override public String getItemNameIS(ItemStack s) { return getItemName() + "." + BlockStep.field_2323[SItemStack.get_itemDamage(s) & 3]; }
}
