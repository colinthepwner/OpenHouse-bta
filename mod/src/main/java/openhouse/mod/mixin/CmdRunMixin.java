package openhouse.mod.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.core.net.command.CommandManager;
import net.minecraft.core.net.command.CommandSource;
import openhouse.mod.cmds.fuzz.Who;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(value = CommandManager.class, remap = false)
public abstract class CmdRunMixin {
    @WrapMethod(method = "execute", require = 0)
    private int openhouse$in_cmd(String cmd, CommandSource src, Operation<Integer> op) {
        int[] d = Who.IN_CMD.get();
        d[0]++;
        try { return op.call(cmd, src); }
        finally { d[0]--; }
    }
}
