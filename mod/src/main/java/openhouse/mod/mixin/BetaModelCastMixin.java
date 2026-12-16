package openhouse.mod.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.core.block.BlockLogic;
import openhouse.mod.beta.game.Block;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(targets = { "net.minecraft.client.render.block.model.BlockModelSlab", "net.minecraft.client.render.block.model.BlockModelStairs", "net.minecraft.client.render.block.model.BlockModelFence", "net.minecraft.client.render.block.model.BlockModelFenceThin", "net.minecraft.client.render.block.model.BlockModelBasket", "net.minecraft.client.render.block.model.BlockModelBrazier", "net.minecraft.client.render.block.model.BlockModelDoor", "net.minecraft.client.render.block.model.BlockModelLamp", "net.minecraft.client.render.block.model.BlockModelPortal", "net.minecraft.client.render.block.model.BlockModelRail", "net.minecraft.client.render.block.model.BlockModelRepeater", "net.minecraft.client.render.block.model.BlockModelSignPainted", "net.minecraft.client.render.block.model.BlockModelPiePumpkin" })
public abstract class BetaModelCastMixin {
    @ModifyExpressionValue(method = { "<init>", "*" }, require = 0, at = @At(value = "INVOKE", target = "Lnet/minecraft/core/block/Block;getLogic()Lnet/minecraft/core/block/BlockLogic;"))
    private BlockLogic openhouse$was(BlockLogic l) { return l instanceof Block b ? b.lg() : l; }
}
