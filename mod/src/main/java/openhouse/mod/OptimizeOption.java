package openhouse.mod;

import net.minecraft.client.option.OptionBoolean;

public final class OptimizeOption extends OptionBoolean {
    public static final OptimizeOption INSTANCE = new OptimizeOption();

    private OptimizeOption() {
        super("openhouse.optimize", OpenHouseMod.opt_on());
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        OpenHouseMod.set_opt(value);
    }
}
