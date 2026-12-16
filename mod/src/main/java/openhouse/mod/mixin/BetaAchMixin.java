package openhouse.mod.mixin;

import net.minecraft.client.gui.achievements.data.AchievementPage;
import net.minecraft.client.gui.achievements.data.AchievementPageRegistry;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

@Mixin(value = AchievementPageRegistry.class, remap = false)
public abstract class BetaAchMixin {
    @Shadow @Final private List<AchievementPage> pages;
    @Inject(method = "getPages", at = @At("HEAD"), require = 0)
    private void openhouse$beta_pages(CallbackInfoReturnable<List<AchievementPage>> ci) { openhouse.mod.beta.client.AchPage.fill(pages); }
}
