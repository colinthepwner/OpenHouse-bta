package openhouse.mod.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = Minecraft.class, remap = false)
public abstract class UuidCacheMixin {
    @WrapOperation(method = "startMainThread", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/util/helper/UUIDHelper;getUUIDFromName(Ljava/lang/String;)Ljava/util/UUID;"), require = 0)
    private static UUID oh_cached_uuid(String name, Operation<UUID> og) {
        java.io.File f;
        java.util.Properties p = new java.util.Properties();
        try {
            f = new java.io.File(net.fabricmc.loader.api.FabricLoader.getInstance().getGameDir().toFile(), "openhouse/uuids.properties");
            if (f.isFile()) try (java.io.InputStream in = new java.io.FileInputStream(f)) { p.load(in); }
        } catch (Throwable t) { return og.call(name); }
        String had = name == null ? null : p.getProperty(name.toLowerCase(java.util.Locale.ROOT));
        if (had == null) {
            UUID[] got = new UUID[1];
            Thread ask = new Thread(() -> { try { got[0] = og.call(name); save(f, name, got[0]); } catch (Throwable ignored) { } }, "OpenHouse uuid");
            ask.setDaemon(true);
            ask.start();
            try { ask.join(8000); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
            return got[0];
        }
        Thread side = new Thread(() -> { try { save(f, name, og.call(name)); } catch (Throwable ignored) { } }, "OpenHouse uuid refresh");
        side.setDaemon(true);
        side.start();
        try { return had.equals("-") ? null : UUID.fromString(had); } catch (Throwable t) { return og.call(name); }
    }

    private static synchronized void save(java.io.File f, String name, UUID u) {
        if (name == null) return;
        try {
            java.util.Properties p = new java.util.Properties();
            if (f.isFile()) try (java.io.InputStream in = new java.io.FileInputStream(f)) { p.load(in); }
            String v = u == null ? "-" : u.toString();
            String was = p.getProperty(name.toLowerCase(java.util.Locale.ROOT));
            if (v.equals(was) || u == null && was != null) return;
            p.setProperty(name.toLowerCase(java.util.Locale.ROOT), v);
            f.getParentFile().mkdirs();
            try (java.io.OutputStream out = new java.io.FileOutputStream(f)) { p.store(out, null); }
        } catch (Throwable ignored) { }
    }
}
