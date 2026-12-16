package openhouse.mod.beta.game;

import net.minecraft.core.item.ItemStack;
import net.minecraft.core.player.inventory.container.ContainerCrafting;

import java.util.ArrayList;
import java.util.List;

public class ShapelessRecipes implements IRecipe {
    public final ItemStack recipeOutput;
    public final List<?> recipeItems;
    public ShapelessRecipes(ItemStack out, List<?> in) { recipeOutput = out; recipeItems = in; }
    @Override public ItemStack getRecipeOutput() { return recipeOutput; }
    @Override public int getRecipeSize() { return recipeItems.size(); }
    @Override public ItemStack getCraftingResult(ContainerCrafting c) { return recipeOutput.copy(); }
    @Override public boolean matches(ContainerCrafting c) {
        List<Object> left = new ArrayList<>(recipeItems);
        for (int i = 0; i < c.getContainerSize(); i++) {
            ItemStack s = c.getItem(i);
            if (s != null && !take(left, s)) return false;
        }
        return left.isEmpty();
    }
    private static boolean take(List<Object> left, ItemStack s) {
        for (Object o : left) if (ShapedRecipes.same((ItemStack) o, s)) return left.remove(o);
        return false;
    }
}
