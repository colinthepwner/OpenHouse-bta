package openhouse.mod.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.io.File;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.render.texturepack.TexturePackList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = TexturePackList.class, remap = false)
public abstract class PackZipGuardMixin {

    @Unique private static final Map<String, String> openhouse$zip_ok = new HashMap<>();

    @WrapOperation(method = "updateAvailableTexturePacks", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/texturepack/TexturePackList;isTexturePack(Ljava/io/File;)Z"), require = 0)
    private boolean openhouse$opens(TexturePackList self, File f, Operation<Boolean> op) {
        if (!op.call(self, f)) return false;
        if (f.isDirectory()) return true;
        String k = f.getAbsolutePath(), stamp = f.length() + ":" + f.lastModified() + ":";
        String was = openhouse$zip_ok.get(k);
        if (was != null && was.startsWith(stamp)) return was.endsWith("1");
        boolean ok;
        try (java.util.zip.ZipFile z = new java.util.zip.ZipFile(f)) { ok = true; }
        catch (Throwable t) { ok = false; }
        if (!ok && (was == null || was.endsWith("1"))) openhouse.mod.OpenHouseMod.LOG.warn("asset pack {} isn't a readable zip (broken, or still copying in): left off the list till it changes", f.getName());
        openhouse$zip_ok.put(k, stamp + (ok ? "1" : "0"));
        return ok;
    }
}
