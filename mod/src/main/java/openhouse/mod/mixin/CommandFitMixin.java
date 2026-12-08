package openhouse.mod.mixin;

import java.io.DataOutputStream;
import java.io.IOException;
import net.minecraft.core.net.packet.PacketCommandManager;
import openhouse.mod.CommandFit;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(value = PacketCommandManager.class, remap = false)
public abstract class CommandFitMixin {
    @Redirect(method = "write", at = @At(value = "INVOKE", target = "Ljava/io/DataOutputStream;writeUTF(Ljava/lang/String;)V"), require = 0)
    private void openhouse$fit(DataOutputStream dos, String s) throws IOException { dos.writeUTF(CommandFit.fit(s)); }
}
