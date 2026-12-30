package openhouse.mod;

import net.minecraft.client.option.OptionBoolean;

public final class ModUpdateOption extends OptionBoolean {
    public static final ModUpdateOption INSTANCE = new ModUpdateOption();

    private ModUpdateOption() {
        super("openhouse.modupdates", OpenHouseMod.mod_updates());
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        OpenHouseMod.set_mod_updates(value);
    }
}
