package openhouse.mod.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.net.URI;
import java.nio.file.FileSystem;
import java.util.Map;
import net.minecraft.core.lang.I18n;
import openhouse.mod.ZipShare;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = I18n.class, remap = false)
public abstract class ZipShareLangMixin {

    @WrapOperation(method = "getFilesInDirectory", at = @At(value = "INVOKE", target = "Ljava/nio/file/FileSystems;getFileSystem(Ljava/net/URI;)Ljava/nio/file/FileSystem;"), require = 0)
    private static FileSystem openhouse$lendHad(URI uri, Operation<FileSystem> op) {
        FileSystem fs = ZipShare.lend(uri);
        return fs != null ? fs : op.call(uri);
    }

    @WrapOperation(method = "getFilesInDirectory", at = @At(value = "INVOKE", target = "Ljava/nio/file/FileSystems;newFileSystem(Ljava/net/URI;Ljava/util/Map;)Ljava/nio/file/FileSystem;"), require = 0)
    private static FileSystem openhouse$lend(URI uri, Map<String, ?> env, Operation<FileSystem> op) {
        FileSystem fs = ZipShare.lend(uri);
        return fs != null ? fs : op.call(uri, env);
    }

    @WrapOperation(method = "getFilesInDirectory", at = @At(value = "INVOKE", target = "Ljava/nio/file/FileSystem;close()V"), require = 0)
    private static void openhouse$keep(FileSystem fs, Operation<Void> op) {
        if (!ZipShare.give_back(fs)) op.call(fs);
    }
}
