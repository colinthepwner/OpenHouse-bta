package openhouse.mod.mixin;

import net.minecraft.core.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(value = World.class, remap = false)
public abstract class BetaSoundMixin {
    @ModifyVariable(method = "playSoundAtEntity", at = @At("HEAD"), argsOnly = true, require = 0)
    private String openhouse$beta_sound_ent(String name) { return openhouse.mod.beta.Beta.sound(name); }
    @ModifyVariable(method = "playSoundEffect", at = @At("HEAD"), argsOnly = true, require = 0)
    private String openhouse$beta_sound_fx(String name) { return openhouse.mod.beta.Beta.sound(name); }
    @ModifyVariable(method = "playSoundEffectAtTile", at = @At("HEAD"), argsOnly = true, require = 0)
    private String openhouse$beta_sound_tile(String name) { return openhouse.mod.beta.Beta.sound(name); }
}
