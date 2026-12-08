package openhouse.mod;

import net.minecraft.client.option.OptionBoolean;

public final class MarksOption extends OptionBoolean {
    public static final MarksOption INSTANCE = new MarksOption();

    private MarksOption() {
        super("openhouse.waypoints", Marks.on());
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        Marks.set_on(value);
    }
}
