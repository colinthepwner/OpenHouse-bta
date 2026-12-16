package openhouse.mod.beta.game;

import net.minecraft.core.item.ItemStack;
import openhouse.mod.beta.Recipes;

import java.util.Map;

public class FurnaceRecipes {
    public static final FurnaceRecipes it = new FurnaceRecipes();
    public static FurnaceRecipes smelting() { return it; }
    public final Map<Object, Object> smeltingList = Recipes.smelts();
    public void addSmelting(int id, ItemStack out) { Recipes.smelt(id, out); }
    public ItemStack getSmeltingResult(int id) { return Recipes.smelted(id); }

    public ItemStack getSmeltingResult(ItemStack s) { return s == null ? null : Recipes.smelted(openhouse.mod.beta.SItemStack.get_itemID(s)); }
    public Map<?, ?> getSmeltingList() { return Recipes.smelting(); }
}
