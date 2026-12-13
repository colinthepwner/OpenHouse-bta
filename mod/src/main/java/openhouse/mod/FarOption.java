package openhouse.mod;

import net.minecraft.client.option.OptionBoolean;

public final class FarOption extends OptionBoolean {
    public static final FarOption INSTANCE = new FarOption();

    private FarOption() {
        super("openhouse.far", OpenHouseMod.far_on());
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        OpenHouseMod.set_far(value);
    }
}
