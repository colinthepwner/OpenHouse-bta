package openhouse.mod.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.io.DataOutputStream;
import java.io.IOException;
import net.minecraft.core.net.packet.PacketCommandManager;
import openhouse.mod.CommandFit;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = PacketCommandManager.class, remap = false)
public abstract class CommandFitMixin {
    @WrapOperation(method = "write", at = @At(value = "INVOKE", target = "Ljava/io/DataOutputStream;writeUTF(Ljava/lang/String;)V"), require = 0)
    private void openhouse$fit(DataOutputStream dos, String s, Operation<Void> op) throws IOException { op.call(dos, CommandFit.fit(s)); }
}
