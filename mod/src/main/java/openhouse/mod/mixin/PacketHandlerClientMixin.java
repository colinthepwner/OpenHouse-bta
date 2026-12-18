package openhouse.mod.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.net.handler.PacketHandlerClient;
import net.minecraft.core.data.registry.Registries;
import net.minecraft.core.net.packet.PacketLogin;
import openhouse.mod.OpenHouseMod;
import openhouse.mod.ServerRecipes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = PacketHandlerClient.class, remap = false)
public abstract class PacketHandlerClientMixin {

    @Inject(method = "handleTranslatableMessage", at = @At("HEAD"), require = 0)
    private void openhouse$msg_key(net.minecraft.core.net.packet.PacketMessageTranslatable p, org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
        p.key = openhouse.mod.MsgKeys.remap(p.key);
    }

    @WrapOperation(method = "handleHandshake", at = @At(value = "INVOKE", target = "Ljava/lang/String;equalsIgnoreCase(Ljava/lang/String;)Z"), require = 0)
    private boolean openhouse$roomDecides(String answer, String ok, Operation<Boolean> op) {
        if (answer != null && op.call(answer, ok)) return true;
        if (!OpenHouseMod.connectingToRoom()) return false;
        OpenHouseMod.LOG.info("Mojang didn't accept this session (\"{}\") - joining the room anyway, its host decides", answer);
        return true;
    }

    @Inject(method = "handleLogin", at = @At("HEAD"), require = 0)
    private void openhouse$beforeLogin(PacketLogin packet, CallbackInfo ci) {
        ServerRecipes.remember(Registries.RECIPES);
        openhouse$own = Registries.RECIPES;
    }

    @org.spongepowered.asm.mixin.Unique private static net.minecraft.core.data.registry.recipe.RecipeRegistry openhouse$own;
    @Inject(method = "handleLogin", at = @At("RETURN"), require = 0)
    private void openhouse$afterLogin(PacketLogin packet, CallbackInfo ci) {
        if (openhouse.mod.ModWrap.bridged_now && openhouse$own != null) Registries.RECIPES = openhouse$own;
        openhouse$own = null;
    }
}
