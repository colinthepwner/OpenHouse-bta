package openhouse.mod.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.data.DataLoader;
import net.minecraft.core.data.registry.recipe.RecipeEntryBase;
import net.minecraft.core.data.registry.recipe.RecipeRegistry;
import openhouse.mod.ServerRecipes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = DataLoader.class, remap = false)
public abstract class DataLoaderMixin {
    @WrapOperation(method = "loadRecipeFromServer",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/core/data/registry/recipe/RecipeRegistry;addCustomRecipe(Ljava/lang/String;Lnet/minecraft/core/data/registry/recipe/RecipeEntryBase;)V"),
            require = 0)
    private static void openhouse$serverRecipe(RecipeRegistry registry, String key, RecipeEntryBase<?, ?, ?> recipe, Operation<Void> op) {
        ServerRecipes.add(registry, key, recipe, (k, x) -> op.call(registry, k, x));
    }
}
