package openhouse.mod.beta.client;

import net.minecraft.client.gui.Screen;
import net.minecraft.client.gui.ScreenCreateWorld;
import net.minecraft.core.world.Dimension;
import net.minecraft.core.world.settings.WorldConfiguration;
import openhouse.mod.beta.Beta;
import openhouse.mod.beta.Low;

import java.lang.reflect.Field;

final class LowNote {
    private static Field conf;
    static void draw(Screen s) {
        if (!(s instanceof ScreenCreateWorld) || Low.names().isEmpty()) return;
        try {
            if (conf == null) { conf = ScreenCreateWorld.class.getDeclaredField("worldConfiguration"); conf.setAccessible(true); }
            String[] n = Low.note(((WorldConfiguration) conf.get(s)).getWorldType(Dimension.OVERWORLD));
            if (n == null) return;
            int y = Math.min(s.height / 4 + 164, s.height - 19);
            for (String l : n) { s.drawStringCenteredShadow(s.fontRenderer, l, s.width / 2, y, 0xFFCC55); y += 10; }
        } catch (Throwable t) { Beta.log_once("create world note: " + t); }
    }
}
