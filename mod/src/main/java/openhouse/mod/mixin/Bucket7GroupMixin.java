package openhouse.mod.mixin;

import java.util.List;
import net.minecraft.core.data.registry.Registries;
import net.minecraft.core.item.ItemBucket;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.util.collection.NamespaceID;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = Registries.class, remap = false)
public abstract class Bucket7GroupMixin {
    @Inject(method = "init", at = @At(value = "FIELD", target = "Lnet/minecraft/core/data/registry/Registries;RECIPES:Lnet/minecraft/core/data/registry/recipe/RecipeRegistry;", ordinal = 0), require = 0)
    private void openhouse$not_theirs(CallbackInfo ci) {
        for (NamespaceID st : ItemBucket.getRegisteredStateIds()) {
            List<ItemStack> l = Registries.ITEM_GROUPS.getItem(st.namespace() + ":" + st.value() + "_buckets");
            if (l != null) l.removeIf(s -> openhouse.mod.Bucket7Hook.theirs(s.getItem()));
        }
    }
}
