package openhouse.mod.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.achievement.stat.Stat;
import net.minecraft.core.achievement.stat.StatList;
import net.minecraft.core.item.Item;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = StatList.class, remap = false)
public abstract class StatGuardMixin {
    @Unique private static boolean openhouse$told;

    @WrapOperation(method = "init", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/item/Item;createStat(Ljava/lang/String;Ljava/lang/String;)Lnet/minecraft/core/achievement/stat/Stat;"), require = 0)
    private static Stat openhouse$no_item(Item it, String a, String b, Operation<Stat> op) {
        if (it != null) return op.call(it, a, b);
        if (!openhouse$told) {
            openhouse$told = true;
            System.out.println("[OpenHouse] a recipe gives an item that isn't there (a mod's block or item didn't get made): no crafted stat for it");
        }
        return null;
    }
}
