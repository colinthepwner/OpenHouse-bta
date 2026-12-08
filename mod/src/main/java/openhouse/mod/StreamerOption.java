package openhouse.mod;

import net.minecraft.client.option.OptionToggleable;
import net.minecraft.core.lang.I18n;
import org.jetbrains.annotations.NotNull;

public final class StreamerOption extends OptionToggleable<String> {
    static final String[] MODES = { "auto", "on", "off" };
    public static final StreamerOption INSTANCE = new StreamerOption();

    private StreamerOption() {
        super("openhouse.streamer", "auto", MODES);
        value = pick(Streamer.mode());
    }

    static String pick(String m) { for (String s : MODES) if (s.equals(m)) return s; return "auto"; }

    @Override public void fromOptionsString(@NotNull String s) { }
    @Override public boolean isSlider() { return false; }

    @Override
    public void onUpdate() {
        super.onUpdate();
        Streamer.set_mode(value);
    }

    @NotNull
    @Override
    public String getDisplayStringValue() { return getDisplayString(); }

    @NotNull
    @Override
    public String getDisplayString() {
        I18n t = I18n.getInstance();
        if (!value.equals("auto")) return t.translateKey("options." + value);
        String f = Streamer.found();
        return f != null ? t.translateKeyAndFormat("gui.openhouse.streamer.auto.on", f) : t.translateKey("gui.openhouse.streamer.auto");
    }
}
