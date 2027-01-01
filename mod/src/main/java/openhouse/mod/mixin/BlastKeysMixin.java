package openhouse.mod.mixin;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.core.data.registry.recipe.adapter.RecipeBlastFurnaceJsonAdapter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(value = RecipeBlastFurnaceJsonAdapter.class, remap = false)
public abstract class BlastKeysMixin {
    @ModifyVariable(method = "deserialize(Lcom/google/gson/JsonElement;Ljava/lang/reflect/Type;Lcom/google/gson/JsonDeserializationContext;)Lnet/minecraft/core/data/registry/recipe/entry/RecipeEntryBlastFurnace;",
            at = @At("HEAD"), argsOnly = true, require = 0)
    private JsonElement openhouse$keys(JsonElement json) {
        if (!json.isJsonObject()) return json;
        JsonObject o = json.getAsJsonObject();
        if (o.has("a") || !o.has("input")) return json;
        JsonObject n = new JsonObject();
        for (java.util.Map.Entry<String, JsonElement> e : o.entrySet()) n.add(e.getKey().equals("input") ? "a" : e.getKey(), e.getValue());
        return n;
    }
}
