package openhouse.mod.beta.game;

import net.minecraft.core.item.ItemStack;
import openhouse.mod.beta.SItemStack;

public class ItemCloth extends ItemBlock {
    public ItemCloth(int id) { super(id); setMaxDamage(0); setHasSubtypes(true); }
    @Override public int getIconFromDamage(int d) { return Block.cloth.getBlockTextureFromSideAndMetadata(2, BlockCloth.method_1(d)); }
    @Override public int getPlacedBlockMetadata(int d) { return d; }
    @Override public String getItemNameIS(ItemStack s) { return getItemName() + "." + ItemDye.dyeColors[BlockCloth.method_1(SItemStack.get_itemDamage(s)) & 15]; }
}
