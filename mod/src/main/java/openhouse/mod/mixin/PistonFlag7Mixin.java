package openhouse.mod.mixin;

import net.minecraft.core.block.Block;
import net.minecraft.core.block.BlockLogic;
import net.minecraft.core.block.material.Material;
import net.minecraft.core.world.World;
import net.minecraft.core.world.pos.TilePosc;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = BlockLogic.class, remap = false)
public abstract class PistonFlag7Mixin {
    @Shadow @Final public Block<?> block;

    @Inject(method = "getPistonPushReaction", at = @At("HEAD"), cancellable = true, require = 0)
    private void openhouse$immovable(World w, TilePosc p, CallbackInfoReturnable<Integer> cir) {
        if (((Object) this.block) instanceof openhouse.mod.Flags7 && ((openhouse.mod.Flags7) (Object) this.block).openhouse$immovable()) cir.setReturnValue(Material.PISTON_CANT_PUSH);
    }
}
