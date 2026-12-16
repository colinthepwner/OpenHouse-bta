package openhouse.mod.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.controller.PlayerController;
import net.minecraft.core.entity.Entity;
import net.minecraft.core.entity.player.Player;
import openhouse.mod.beta.Guis;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = Minecraft.class, remap = false)
public abstract class BetaEchoMixin {
    @WrapOperation(method = "clickMouse", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/controller/PlayerController;attack(Lnet/minecraft/core/entity/player/Player;Lnet/minecraft/core/entity/Entity;)V"), require = 0)
    private void openhouse$hit(PlayerController c, Player p, Entity e, Operation<Void> go) {
        boolean on = Guis.echo(p.world, 1);
        try { go.call(c, p, e); } finally { if (on) Guis.echo(p.world, -1); }
    }
    @WrapOperation(method = "clickMouse", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/controller/PlayerController;interact(Lnet/minecraft/core/entity/player/Player;Lnet/minecraft/core/entity/Entity;)Z"), require = 0)
    private boolean openhouse$click(PlayerController c, Player p, Entity e, Operation<Boolean> go) {
        boolean on = Guis.echo(p.world, 1);
        try { return go.call(c, p, e); } finally { if (on) Guis.echo(p.world, -1); }
    }
}
