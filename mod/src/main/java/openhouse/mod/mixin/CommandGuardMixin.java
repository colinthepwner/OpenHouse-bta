package openhouse.mod.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.core.net.command.CommandManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = CommandManager.class, remap = false)
public abstract class CommandGuardMixin {
    @WrapOperation(method = "init", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/net/command/CommandManager$CommandRegistry;register(Lcom/mojang/brigadier/CommandDispatcher;)V"), require = 0)
    private void openhouse$guard(CommandManager.CommandRegistry r, CommandDispatcher<?> d, Operation<Void> op) {
        try { op.call(r, d); }
        catch (Throwable t) {
            if (openhouse$said.add(r.getClass().getName()))
                System.out.println("[openhouse] " + r.getClass().getName() + "'s commands don't fit this BTA, skipped: " + t);
        }
    }

    private static final java.util.Set<String> openhouse$said = java.util.Collections.synchronizedSet(new java.util.HashSet<>());
}
