package openhouse.mod.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.data.registry.recipe.RecipeRegistry;
import net.minecraft.core.data.registry.recipe.entry.RecipeEntryCrafting;
import net.minecraft.core.player.inventory.container.ContainerCrafting;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = RecipeRegistry.class, remap = false)
public abstract class RecipeMatchGuardMixin {
    @Unique private static final java.util.Set<String> openhouse$told = java.util.concurrent.ConcurrentHashMap.newKeySet();

    @WrapOperation(method = {"findMatchingCraftingRecipe", "findMatchingRecipe"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/core/data/registry/recipe/entry/RecipeEntryCrafting;matches(Lnet/minecraft/core/player/inventory/container/ContainerCrafting;)Z"), require = 0)
    private boolean openhouse$match(RecipeEntryCrafting<?, ?> r, ContainerCrafting c, Operation<Boolean> op) {
        try { return op.call(r, c); }
        catch (RuntimeException e) {
            String k = r.getClass().getName() + " " + e;
            if (openhouse$told.add(k)) System.out.println("[openhouse] a crafting recipe threw and was passed over: " + k);
            return false;
        }
    }
}
