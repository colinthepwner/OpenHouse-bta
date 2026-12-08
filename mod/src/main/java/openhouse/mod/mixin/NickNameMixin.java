package openhouse.mod.mixin;

import net.minecraft.core.entity.player.Player;
import net.minecraft.core.net.command.TextFormatting;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = Player.class, remap = false)
public abstract class NickNameMixin {
    @Inject(method = "getDisplayName", at = @At("HEAD"), cancellable = true, require = 0)
    private void openhouse$real(CallbackInfoReturnable<String> cir) {
        Player p = (Player) (Object) this;
        if (p.world == null || !p.world.isClientSide || p.nickname == null || p.nickname.isEmpty() || !openhouse.mod.Nick.real_names()) return;
        cir.setReturnValue(TextFormatting.get(p.chatColor) + p.username);
    }
}
