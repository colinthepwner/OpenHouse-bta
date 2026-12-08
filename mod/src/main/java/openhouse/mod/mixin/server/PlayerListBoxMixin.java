package openhouse.mod.mixin.server;

import net.minecraft.server.player.PlayerListBox;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(value = PlayerListBox.class, remap = false)
public class PlayerListBoxMixin {
    @ModifyArg(method = "updateList", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/net/packet/PacketPlayerList;<init>(I[Ljava/lang/String;[Ljava/lang/String;)V"), index = 2, require = 0)
    private static String[] openhouse$pings(String[] scores) {
        return openhouse.mod.server.NetTags.scores(scores);
    }
}
