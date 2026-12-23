package openhouse.gate;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;
import org.spongepowered.asm.mixin.extensibility.IMixinConfig;
import org.spongepowered.asm.mixin.extensibility.IMixinErrorHandler;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

public final class MixinErrors implements IMixinErrorHandler {

    public static final Set<String> SKIPPED = Collections.synchronizedSet(new LinkedHashSet<>());

    @Override
    public ErrorAction onPrepareError(IMixinConfig config, Throwable th, IMixinInfo mixin, ErrorAction action) {
        return soften(config == null ? null : config.getName(), mixin, th, action);
    }

    @Override
    public ErrorAction onApplyError(String target, Throwable th, IMixinInfo mixin, ErrorAction action) {
        return soften(mixin == null || mixin.getConfig() == null ? null : mixin.getConfig().getName(), mixin, th, action);
    }

    static ErrorAction soften(String cfg, IMixinInfo mixin, Throwable th, ErrorAction action) {

        boolean early = th != null && th.getClass().getSimpleName().equals("MixinTargetAlreadyLoadedException");
        if (action != ErrorAction.ERROR || cfg == null || cfg.startsWith("openhouse") && !early) return action;
        String what = cfg + " " + (mixin == null ? "?" : mixin.getClassName());
        if (SKIPPED.add(what))
            System.out.println("[openhouse] " + (mixin == null ? cfg : mixin.getClassName()) + " (" + cfg + (early ? ") came too late, its class was loaded already" : ") doesn't fit this BTA") + " - skipped so the game can start: "
                    + (th == null ? "" : th.getMessage()));
        return ErrorAction.WARN;
    }
}
