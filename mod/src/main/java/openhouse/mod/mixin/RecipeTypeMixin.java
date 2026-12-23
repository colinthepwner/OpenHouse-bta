package openhouse.mod.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.net.handler.PacketHandlerClient;
import net.minecraft.core.net.packet.PacketRecipeSync;
import openhouse.mod.RecipeSkip;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = PacketHandlerClient.class, remap = false)
public abstract class RecipeTypeMixin {
    @WrapOperation(method = "handleRecipeSync",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/core/data/DataLoader;loadRecipeFromServer(Lnet/minecraft/core/net/packet/PacketRecipeSync;)V"),
            require = 0)
    private void openhouse$kind(PacketRecipeSync p, Operation<Void> op) {
        try { op.call(p); }
        catch (RuntimeException e) { RecipeSkip.unreadable(null, e); }
    }
}
