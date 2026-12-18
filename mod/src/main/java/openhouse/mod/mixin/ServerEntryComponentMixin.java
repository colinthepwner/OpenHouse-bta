package openhouse.mod.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.gui.server.ServerEntryComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = ServerEntryComponent.class, remap = false)
public abstract class ServerEntryComponentMixin {
    @WrapOperation(method = "render", at = @At(value = "INVOKE", target = "Ljava/lang/StringBuilder;setLength(I)V"), require = 0)
    private void openhouse$cut_only(StringBuilder sb, int n, Operation<Void> op) {
        if (n < sb.length()) op.call(sb, Math.max(n, 0));
    }
}
