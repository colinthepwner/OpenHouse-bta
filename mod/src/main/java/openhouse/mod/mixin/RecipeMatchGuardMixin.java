package openhouse.mod.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.core.data.registry.recipe.RecipeRegistry;
import net.minecraft.core.data.registry.recipe.entry.RecipeEntryCrafting;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.player.inventory.container.ContainerCrafting;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

import java.util.List;

@Mixin(value = RecipeRegistry.class, remap = false)
public abstract class RecipeMatchGuardMixin {
    @Unique private static final java.util.Set<String> openhouse$told = java.util.concurrent.ConcurrentHashMap.newKeySet();

    @WrapMethod(method = "findMatchingCraftingRecipe", require = 0)
    private RecipeEntryCrafting<?, ?> openhouse$find(ContainerCrafting c, Operation<RecipeEntryCrafting<?, ?>> op) {
        try { return op.call(c); }
        catch (RuntimeException e) { return openhouse$slow(c); }
    }

    @WrapMethod(method = "findMatchingRecipe", require = 0)
    private ItemStack openhouse$find_out(ContainerCrafting c, Operation<ItemStack> op) {
        try { return op.call(c); }
        catch (RuntimeException e) {
            RecipeEntryCrafting<?, ?> r = openhouse$slow(c);
            try { return r == null ? null : r.getCraftingResult(c); } catch (RuntimeException e2) { openhouse$say(r, e2); return null; }
        }
    }

    @WrapMethod(method = "onCraftResult", require = 0)
    private ItemStack[] openhouse$find_left(ContainerCrafting c, Operation<ItemStack[]> op) {
        try { return op.call(c); }
        catch (RuntimeException e) {
            RecipeEntryCrafting<?, ?> r = openhouse$slow(c);
            try { return r == null ? null : r.onCraftResult(c); } catch (RuntimeException e2) { openhouse$say(r, e2); return null; }
        }
    }

    @Unique
    private RecipeEntryCrafting<?, ?> openhouse$slow(ContainerCrafting c) {
        List<RecipeEntryCrafting<?, ?>> all = ((RecipeRegistry) (Object) this).getAllCraftingRecipes();
        for (int i = 0; i < all.size(); i++) {
            RecipeEntryCrafting<?, ?> r = all.get(i);
            try { if (r.matches(c)) return r; }
            catch (RuntimeException e) { openhouse$say(r, e); }
        }
        return null;
    }

    @Unique
    private static void openhouse$say(RecipeEntryCrafting<?, ?> r, RuntimeException e) {
        String k = (r == null ? "?" : r.getClass().getName()) + " " + e;
        if (openhouse$told.add(k)) System.out.println("[openhouse] a crafting recipe threw and was passed over: " + k);
    }
}
