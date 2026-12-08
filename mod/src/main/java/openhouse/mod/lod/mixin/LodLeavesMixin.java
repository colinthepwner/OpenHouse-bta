package openhouse.mod.lod.mixin;

import net.minecraft.client.render.block.model.generic.BlockModelGenericLeaves;
import net.minecraft.core.util.helper.Direction;
import net.minecraft.core.world.WorldSource;
import net.minecraft.core.world.pos.TilePos;
import net.minecraft.core.world.pos.TilePosc;
import openhouse.mod.lod.Lod;
import openhouse.mod.lod.LodMesh;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = BlockModelGenericLeaves.class, remap = false)
public abstract class LodLeavesMixin {
    @Inject(method = "cullSide", at = @At("HEAD"), cancellable = true, require = 0)
    private void openhouse$lodFaces(WorldSource w, TilePosc p, Direction d, CallbackInfoReturnable<Boolean> cir) {

        if (Lod.mode != Lod.DEEP || d == null) return;
        LodMesh.SPLIT.face(LodMesh.deep_face(p, d));
    }
}
