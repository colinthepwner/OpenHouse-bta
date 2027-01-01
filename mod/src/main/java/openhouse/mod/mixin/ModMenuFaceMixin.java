package openhouse.mod.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.fabricmc.loader.api.metadata.ModMetadata;
import openhouse.gate.Face;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = { "io.github.prospector.modmenu.gui.ModListEntry", "io.github.prospector.modmenu.gui.ModListScreen",
    "io.github.prospector.modmenu.gui.DescriptionListWidget", "io.github.prospector.modmenu.util.ModListSearch",
    "io.github.prospector.modmenu.util.HardcodedUtil" }, remap = false)
public abstract class ModMenuFaceMixin {
    @WrapOperation(method = "*", at = @At(value = "INVOKE", target = "Lnet/fabricmc/loader/api/metadata/ModMetadata;getName()Ljava/lang/String;"), require = 0)
    private static String openhouse$face_name(ModMetadata md, Operation<String> op) {
        String s = op.call(md);
        try { return Face.name(md.getId(), s); } catch (Throwable t) { return s; }
    }

    @WrapOperation(method = "*", at = @At(value = "INVOKE", target = "Lnet/fabricmc/loader/api/metadata/ModMetadata;getDescription()Ljava/lang/String;"), require = 0)
    private static String openhouse$face_about(ModMetadata md, Operation<String> op) {
        String s = op.call(md);
        try { return Face.about(md.getId(), s); } catch (Throwable t) { return s; }
    }
}
