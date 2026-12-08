package openhouse.mod;

import net.minecraft.client.option.OptionBoolean;

public final class ChimeOption extends OptionBoolean {
    public static final ChimeOption INSTANCE = new ChimeOption();

    private ChimeOption() { super("openhouse.chimes", Chime.on); }

    @Override
    public void onUpdate() {
        super.onUpdate();
        Chime.set(value);

        if (value) { if (org.lwjgl.input.Keyboard.isKeyDown(org.lwjgl.input.Keyboard.KEY_LSHIFT) || org.lwjgl.input.Keyboard.isKeyDown(org.lwjgl.input.Keyboard.KEY_RSHIFT)) Chime.demo(); else Chime.play("sounds_on"); }
    }
}
