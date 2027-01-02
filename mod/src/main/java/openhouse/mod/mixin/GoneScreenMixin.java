package openhouse.mod.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.player.PlayerLocal;
import net.minecraft.client.gui.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = Minecraft.class, remap = false)
public abstract class GoneScreenMixin {
    @Shadow public PlayerLocal thePlayer;
    @WrapOperation(method = "displayScreen", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Screen;removed()V"), require = 0)
    private void openhouse$gone(Screen s, Operation<Void> go) {
        if (thePlayer != null) { go.call(s); return; }
        try { go.call(s); }
        catch (NullPointerException e) { openhouse.mod.OpenHouseMod.LOG.info("{} wanted the player while closing, he's already out of the world", s.getClass().getName()); }
    }
}
