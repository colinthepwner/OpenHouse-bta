package openhouse.mod.beta.game;

import net.minecraft.core.item.ItemStack;
import net.minecraft.core.player.inventory.container.ContainerCrafting;
import openhouse.mod.beta.SItemStack;

public class ShapedRecipes implements IRecipe {
    public int recipeWidth, recipeHeight;
    public ItemStack[] recipeItems;
    public ItemStack recipeOutput;
    public final int recipeOutputItemID;
    public ShapedRecipes(int w, int h, ItemStack[] in, ItemStack out) { recipeWidth = w; recipeHeight = h; recipeItems = in; recipeOutput = out; recipeOutputItemID = SItemStack.get_itemID(out); }
    @Override public ItemStack getRecipeOutput() { return recipeOutput; }
    @Override public int getRecipeSize() { return recipeWidth * recipeHeight; }
    @Override public ItemStack getCraftingResult(ContainerCrafting c) { return recipeOutput.copy(); }
    @Override public boolean matches(ContainerCrafting c) {
        for (int x = 0; x <= 3 - recipeWidth; x++) for (int y = 0; y <= 3 - recipeHeight; y++) if (fits(c, x, y, true) || fits(c, x, y, false)) return true;
        return false;
    }
    private boolean fits(ContainerCrafting c, int dx, int dy, boolean flip) {
        for (int x = 0; x < 3; x++) for (int y = 0; y < 3; y++) {
            int a = x - dx, b = y - dy;
            ItemStack want = a < 0 || b < 0 || a >= recipeWidth || b >= recipeHeight ? null : recipeItems[(flip ? recipeWidth - a - 1 : a) + b * recipeWidth];
            if (!same(want, c.getItemStackAt(x, y))) return false;
        }
        return true;
    }

    static boolean same(ItemStack want, ItemStack got) {
        if (want == null || got == null) return want == got;
        return SItemStack.get_itemID(want) == SItemStack.get_itemID(got) && (want.getMetadata() == -1 || SItemStack.get_itemDamage(want) == SItemStack.get_itemDamage(got));
    }
}
