package openhouse.mod;

import net.minecraft.client.option.OptionBoolean;

public final class OptimizeOption extends OptionBoolean {
    public static final OptimizeOption INSTANCE = new OptimizeOption();
    public static final boolean SHOWN = true;

    private OptimizeOption() {

        super(openhouse.gate.Face.rube() ? "openhouse.threaded" : "openhouse.optimize", OpenHouseMod.opt_on());
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        OpenHouseMod.set_opt(value);
        OptGuard.user_set();
    }
}
