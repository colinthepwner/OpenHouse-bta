package openhouse.mod.mixin;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import net.minecraft.core.data.DataLoader;
import net.minecraft.core.data.registry.recipe.RecipeEntryBase;
import net.minecraft.core.data.registry.recipe.RecipeRegistry;
import openhouse.mod.RecipeSkip;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(value = DataLoader.class, remap = false)
public abstract class RecipeParseMixin {
    @Redirect(method = { "loadRecipeFromServer", "loadRecipesFromString" },
            at = @At(value = "INVOKE", target = "Lcom/google/gson/Gson;fromJson(Lcom/google/gson/JsonElement;Ljava/lang/Class;)Ljava/lang/Object;"),
            require = 0)
    private static Object openhouse$parse(Gson gson, JsonElement json, Class<?> type) {
        try {
            return gson.fromJson(json, type);
        } catch (RuntimeException e) {
            RecipeSkip.unreadable(json, e);
            return null;
        }
    }

    @Redirect(method = "loadRecipesFromString",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/core/data/registry/recipe/RecipeRegistry;addCustomRecipe(Ljava/lang/String;Lnet/minecraft/core/data/registry/recipe/RecipeEntryBase;)V"),
            require = 0)
    private static void openhouse$add(RecipeRegistry registry, String key, RecipeEntryBase<?, ?, ?> recipe) {
        if (recipe != null) registry.addCustomRecipe(key, recipe);
    }
}
