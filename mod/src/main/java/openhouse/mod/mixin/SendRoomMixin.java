package openhouse.mod.mixin;

import net.minecraft.core.net.NetworkManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(value = NetworkManager.class, remap = false)
public abstract class SendRoomMixin {
    @ModifyConstant(method = "processReadPackets", constant = @Constant(intValue = 1048576), require = 0)
    private int openhouse$room_sized(int was) { return 32 << 20; }
}
