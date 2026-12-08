package openhouse.mod.mixin;

import net.minecraft.client.gui.ButtonElement;
import net.minecraft.client.gui.Screen;
import net.minecraft.client.gui.server.ScreenSelectServer;
import net.minecraft.core.lang.I18n;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.List;

@Mixin(value = ScreenSelectServer.class, remap = false)
public abstract class ScreenSelectServerRoomMixin {
    @Unique private static final int ROOM_BTN = 7310;
    @Unique private ButtonElement openhouse$direct;

    @Inject(method = "initButtons", at = @At("TAIL"), require = 0)
    private void openhouse$room_btn(CallbackInfo ci) {
        if (!openhouse.gate.Gate.v7()) return;
        Screen s = (Screen) (Object) this;
        String label = I18n.getInstance().translateKey("gui.openhouse.page.title");
        List<ButtonElement> top = new ArrayList<>(), low = new ArrayList<>();
        for (ButtonElement b : s.buttons) {
            if (b.yPosition == s.height - 52) top.add(b);
            else if (b.yPosition == s.height - 28) low.add(b);
        }
        top.sort((a, b) -> a.xPosition - b.xPosition);
        low.sort((a, b) -> a.xPosition - b.xPosition);
        openhouse$direct = null;
        if (top.size() != 3 || low.size() != 4) {
            s.buttons.add(new ButtonElement(ROOM_BTN, s.width - 106, 6, 100, 20, label));
            return;
        }

        int l = low.get(0).xPosition, r = low.get(3).xPosition + low.get(3).width, w = (r - l - 12) / 4;
        ButtonElement room = new ButtonElement(ROOM_BTN, 0, s.height - 52, w, 20, label);
        List<ButtonElement> row = new ArrayList<>(top);
        row.add(2, room);
        int need = 0;
        for (ButtonElement b : row) need = Math.max(need, openhouse.mod.Txt.width(b.displayString) + 12);
        for (ButtonElement b : low) need = Math.max(need, openhouse.mod.Txt.width(b.displayString) + 12);
        if (need > w) {
            w = Math.min(need, (s.width - 8 - 12) / 4);
            l = (s.width - (4 * w + 12)) / 2;
            r = l + 4 * w + 12;
            for (int i = 0; i < 4; i++) { ButtonElement b = low.get(i); b.xPosition = l + i * (w + 4); b.width = w; }
        }
        for (int i = 0; i < 4; i++) { ButtonElement b = row.get(i); b.xPosition = l + i * (w + 4); b.width = i == 3 ? r - b.xPosition : w; }
        openhouse$direct = top.get(1);
        s.buttons.add(room);
    }

    @Inject(method = "buttonClicked", at = @At("HEAD"), cancellable = true, require = 0)
    private void openhouse$room_click(ButtonElement b, CallbackInfo ci) {
        if (!openhouse.gate.Gate.v7() || !b.enabled) return;
        boolean direct = b == openhouse$direct;
        if (b.id != ROOM_BTN && !direct) return;
        ci.cancel();
        Screen s = (Screen) (Object) this;
        s.mc.displayScreen(new openhouse.mod.ScreenRoomCode(s, direct));
    }
}
