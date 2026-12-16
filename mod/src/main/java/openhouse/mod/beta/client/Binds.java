package openhouse.mod.beta.client;

import net.minecraft.client.gui.options.components.KeyBindingComponent;
import net.minecraft.client.gui.options.components.OptionsCategory;
import net.minecraft.client.gui.options.data.OptionsPages;
import net.minecraft.client.input.InputDevice;
import net.minecraft.client.option.GameSettings;
import net.minecraft.client.option.KeyBinding;
import openhouse.mod.beta.Beta;
import openhouse.mod.beta.ml.ModLoader;

import java.util.HashMap;
import java.util.Map;

final class Binds {
    private Binds() { }
    static final Map<openhouse.mod.beta.game.KeyBinding, KeyBinding> MADE = new HashMap<>();
    static final Map<openhouse.mod.beta.game.KeyBinding, Integer> CODE = new HashMap<>();
    static OptionsCategory cat;

    static void tick() {
        for (ModLoader.Key k : ModLoader.KEYS) {
            KeyBinding b = MADE.get(k.key);
            if (b == null) { if (!MADE.containsKey(k.key)) make(k); continue; }
            int now = ClientGuis.key(b);

            if (k.key.keyCode != CODE.get(k.key)) b.bind(device(k.key.keyCode), code(k.key.keyCode));
            else if (now != k.key.keyCode) k.key.keyCode = now;
            CODE.put(k.key, k.key.keyCode);
        }
    }
    static InputDevice device(int c) { return c < 0 ? InputDevice.mouse : InputDevice.keyboard; }
    static int code(int c) { return c < 0 ? c + 100 : c; }
    static void make(ModLoader.Key k) {
        MADE.put(k.key, null);
        try {
            String name = k.mod.getClass().getSimpleName().replaceFirst("^mod_", ""), id = "beta." + name.toLowerCase(java.util.Locale.ROOT) + "." + k.n;
            if (cat == null) {
                cat = new OptionsCategory("gui.options.page.controls.category.beta_mods");
                ModLoader.AddLocalization("gui.options.page.controls.category.beta_mods", "Beta mods");
                OptionsPages.CONTROLS.withComponent(cat);
            }
            String said = ModLoader.translate(k.key.keyDescription);
            ModLoader.AddLocalization(id, name + ": " + (said == null ? k.key.keyDescription : said));
            KeyBinding b = GameSettings.register(new KeyBinding(id).setDefault(device(k.key.keyCode), code(k.key.keyCode)));
            cat.withComponent(new KeyBindingComponent(b));
            MADE.put(k.key, b);
            k.key.keyCode = ClientGuis.key(b);
            CODE.put(k.key, k.key.keyCode);
        } catch (Throwable t) { Beta.log("key " + k.key.keyDescription + " isn't in the controls screen: " + t); }
    }
}
