package openhouse.mod.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.io.File;
import net.minecraft.client.render.texturepack.TexturePackCustom;
import openhouse.mod.PackIndex;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = TexturePackCustom.class, remap = false)
public abstract class PackIndexMixin {
    @Shadow @Final public File file;

    @Inject(method = "hasFile", at = @At("HEAD"), cancellable = true, require = 0)
    private void oh_zip_has(String path, CallbackInfoReturnable<Boolean> cir) {
        try {
            if (path == null || !path.startsWith("/") || !Boolean.TRUE.equals(PackIndex.is_zip(file))) return;
            Boolean b = PackIndex.zip_has(file, path.substring(1));
            if (b != null && PackIndex.CHECK) PackIndex.zip_check(file, path, b);
            else if (b != null) cir.setReturnValue(b);
        } catch (Throwable ignored) { }
    }

    @WrapOperation(method = { "hasFile", "getResourceAsStream(Ljava/lang/String;Z)Ljava/io/InputStream;" }, at = @At(value = "INVOKE", target = "Ljava/io/File;isFile()Z"), require = 0)
    private boolean oh_pack_is_zip(File f, Operation<Boolean> og) {
        try {
            if (f == file) { Boolean z = PackIndex.is_zip(file); if (z != null && PackIndex.CHECK) { boolean d = og.call(f); if (d != z) PackIndex.odd("isFile " + f + " listing=" + z + " disk=" + d); return d; } if (z != null) return z; }
        } catch (Throwable ignored) { }
        return og.call(f);
    }

    @WrapOperation(method = { "hasFile", "getResourceAsStream(Ljava/lang/String;Z)Ljava/io/InputStream;" }, at = @At(value = "INVOKE", target = "Ljava/io/File;exists()Z"), require = 0)
    private boolean oh_dir_has(File f, Operation<Boolean> og) {
        try {
            Boolean b = PackIndex.dir_has(file, f);
            if (b != null && PackIndex.CHECK) { boolean d = og.call(f); if (d != b) PackIndex.odd("exists " + f + " listing=" + b + " disk=" + d); return d; }
            if (b != null) return b;
        } catch (Throwable ignored) { }
        return og.call(f);
    }
}
