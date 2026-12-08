package openhouse.mod.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Screen;
import net.minecraft.client.render.tessellator.TessellatorGeneral;
import openhouse.mod.OpenHostWorlds;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "net.minecraft.client.gui.ScreenSelectWorld$WorldSlot", remap = false)
public abstract class WorldSlotMixin {
    @Unique private int openhouse$text_r, openhouse$x;

    @Unique private static int openhouse$edge(Screen s) {
        int n = s instanceof OpenHostWorlds.Rows ? ((OpenHostWorlds.Rows) s).openhouse$rows() : 0;
        return n * 36 > s.height - 100 ? s.width / 2 + 122 : s.width - 2;
    }

    @Inject(method = "renderItem", at = @At("HEAD"), require = 0)
    private void openhouse$start(int row, int x, int y, int h, TessellatorGeneral t, CallbackInfo ci) {
        openhouse$text_r = 0; openhouse$x = x;

        try {
            Integer r = openhouse$last_r.get(row);
            Screen s = Minecraft.getMinecraft().currentScreen;
            if (r == null || s == null) return;
            if (!(s instanceof OpenHostWorlds.Rows) || !((OpenHostWorlds.Rows) s).openhouse$openhost(row) || !((OpenHostWorlds.Rows) s).openhouse$picked(row)) return;
            int x0 = s.width / 2 - 110, bx = s.width / 2 + 110, x1 = Math.min(openhouse$edge(s), x + 2 + r + (x + 2 - x0));
            if (x1 > bx) s.drawRect(bx - 1, y - 1, x1 - 1, y + h + 1, 0xFF000000);
        } catch (Throwable ignored) { }
    }
    @Unique private final java.util.Map<Integer, Integer> openhouse$last_r = new java.util.HashMap<>();

    @ModifyArg(method = "renderItem", at = @At(value = "INVOKE", target = "drawStringShadow"), index = 1, require = 0)
    private CharSequence openhouse$measure(CharSequence txt) {
        try {
            Screen s = Minecraft.getMinecraft().currentScreen;
            if (s == null || txt == null) return txt;

            int left = openhouse$x + 2, room = openhouse$edge(s) - (left - (s.width / 2 - 110)) - left;
            int w = s.fontRenderer.stringWidth(txt);
            if (room > 40 && w > room) {
                String t = txt.toString();
                int dots = s.fontRenderer.stringWidth("...");
                while (t.length() > 0 && s.fontRenderer.stringWidth(t) + dots > room) t = t.substring(0, t.length() - 1);
                if (t.endsWith("§")) t = t.substring(0, t.length() - 1);
                txt = t + "...";
                w = s.fontRenderer.stringWidth(txt);
            }
            openhouse$text_r = Math.max(openhouse$text_r, w);
        } catch (Throwable ignored) { }
        return txt;
    }

    @Inject(method = "renderItem", at = @At("TAIL"), require = 0)
    private void openhouse$frame(int row, int x, int y, int h, TessellatorGeneral t, CallbackInfo ci) {
        try {
            openhouse$last_r.put(row, openhouse$text_r);
            Minecraft mc = Minecraft.getMinecraft();
            Screen s = mc == null ? null : mc.currentScreen;
            if (!(s instanceof OpenHostWorlds.Rows) || !((OpenHostWorlds.Rows) s).openhouse$openhost(row)) return;
            boolean picked = ((OpenHostWorlds.Rows) s).openhouse$picked(row);
            int x0 = s.width / 2 - 110, x1 = s.width / 2 + 110, y0 = y - 2, y1 = y + h + 2;
            if (openhouse$text_r > 0) x1 = Math.min(openhouse$edge(s), Math.max(x1, x + 2 + openhouse$text_r + (x + 2 - x0)));
            double th = picked ? 1 : 0.5;
            int c = picked ? 0xFFFFC890 : 0xFFE8762A;
            s.drawRectDouble(x0, y0, x1, y0 + th, c);
            s.drawRectDouble(x0, y1 - th, x1, y1, c);
            s.drawRectDouble(x0, y0, x0 + th, y1, c);
            s.drawRectDouble(x1 - th, y0, x1, y1, c);
        } catch (Throwable ignored) { }
    }
}
