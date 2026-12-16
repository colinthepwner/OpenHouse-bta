package openhouse.mod.beta.game;

import net.minecraft.core.item.ItemStack;
import net.minecraft.core.player.inventory.container.ContainerCrafting;

public interface IRecipe {
    boolean matches(ContainerCrafting grid);
    ItemStack getCraftingResult(ContainerCrafting grid);
    int getRecipeSize();
    ItemStack getRecipeOutput();
}
