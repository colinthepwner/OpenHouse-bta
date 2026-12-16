package openhouse.mod.beta.game;

import net.minecraft.core.data.registry.Registries;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.player.inventory.container.ContainerCrafting;
import openhouse.mod.beta.Recipes;

import java.util.List;

public class CraftingManager {
    public static final CraftingManager it = new CraftingManager();
    public List<?> recipes = new Live();
    public static CraftingManager getInstance() { return it; }
    public void addRecipe(ItemStack out, Object... in) { Recipes.shaped(out, in); }
    public void addShapelessRecipe(ItemStack out, Object... in) { Recipes.shapeless(out, in); }
    public ItemStack findMatchingRecipe(ContainerCrafting c) { return Registries.RECIPES == null ? null : Registries.RECIPES.findMatchingRecipe(c); }
    public List<?> getRecipeList() { return Recipes.book(); }

    private static final class Live extends java.util.AbstractList<Object> {
        @Override public Object get(int i) { return Recipes.book().get(i); }
        @Override public int size() { return Recipes.book().size(); }
        @Override public void add(int i, Object o) { Recipes.book().add(o); }
        @Override public Object remove(int i) { return Recipes.book().remove(i); }
        @Override public java.util.Iterator<Object> iterator() {
            java.util.Iterator<Object> i = new java.util.ArrayList<>(Recipes.book()).iterator();
            return new java.util.Iterator<Object>() {
                Object at;
                @Override public boolean hasNext() { return i.hasNext(); }
                @Override public Object next() { return at = i.next(); }
                @Override public void remove() { Recipes.book().remove(at); }
            };
        }
    }
}
