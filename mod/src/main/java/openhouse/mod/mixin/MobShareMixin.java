package openhouse.mod.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.List;
import net.minecraft.core.entity.SpawnListEntry;
import net.minecraft.core.enums.MobCategory;
import net.minecraft.core.world.SpawnerMobs;
import net.minecraft.core.world.World;
import net.minecraft.core.world.biome.Biome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = SpawnerMobs.class, remap = false)
public abstract class MobShareMixin {
    @WrapOperation(method = "performSpawning", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/world/biome/Biome;getSpawnableList(Lnet/minecraft/core/enums/MobCategory;)Ljava/util/List;"), require = 0)
    private static List<SpawnListEntry> openhouse$share(Biome b, MobCategory cat, Operation<List<SpawnListEntry>> op, World world) {
        List<SpawnListEntry> l = op.call(b, cat);
        if (cat != MobCategory.MONSTER) return l;
        try {
            if (Boolean.FALSE.equals(world.getGameRuleValue(openhouse.mod.voice.VoiceWire.KEEP_VANILLA_MOBS))) return l;
            return openhouse.mod.MobShare.pick_list(b, l);
        } catch (Throwable t) { return l; }
    }
}
