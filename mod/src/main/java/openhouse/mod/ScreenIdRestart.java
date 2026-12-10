package openhouse.mod;

import java.io.File;
import net.minecraft.client.gui.ButtonElement;
import net.minecraft.client.gui.Screen;
import org.jetbrains.annotations.NotNull;

public final class ScreenIdRestart extends Screen {
    final String code;
    Process kid;
    long quit_at = Long.MAX_VALUE;
    String err;
    private ButtonElement back;

    ScreenIdRestart(String code) { super(null); this.code = code; }

    @Override public void init() {
        buttons.clear();
        back = add(new ButtonElement(0, width / 2 - 100, height / 4 + 120, 200, 20, "Back"));
        back.visible = err != null;
        if (kid != null || err != null) return;
        try {

            File pack = OpenHouseMod.PACK.isEmpty() ? null : new File(new File(OpenHouseMod.dataDir(), "packs"), OpenHouseMod.PACK);
            kid = Relaunch.start(pack != null && pack.isDirectory() ? pack : null, code);
            quit_at = System.currentTimeMillis() + 4000;
        } catch (Exception e) {
            err = e.getMessage() == null ? e.toString() : e.getMessage();
            back.visible = true;
        }
    }

    @Override protected void buttonClicked(@NotNull ButtonElement b) {
        if (b == back) mc.displayScreen(new net.minecraft.client.gui.ScreenMainMenu());
    }

    @Override public void tick() {
        if (kid == null || quit_at == Long.MAX_VALUE) return;
        if (!kid.isAlive()) {
            File pack = OpenHouseMod.PACK.isEmpty() ? null : new File(new File(OpenHouseMod.dataDir(), "packs"), OpenHouseMod.PACK);
            Process again = Relaunch.plain_again(kid, pack != null && pack.isDirectory() ? pack : null, code, null);
            if (again != null) { kid = again; quit_at = System.currentTimeMillis() + 4000; return; }
            quit_at = Long.MAX_VALUE;
            err = "The game didn't start again (" + kid.exitValue() + "). Start BTA again to join with the room's block numbers.";
            back.visible = true;
            return;
        }
        if (Relaunch.handoff != null) {
            if (Handoff.ready(Relaunch.handoff) || System.currentTimeMillis() > quit_at + 600_000L) { quit_at = Long.MAX_VALUE; mc.shutdown(); }
        } else if (System.currentTimeMillis() > quit_at) { quit_at = Long.MAX_VALUE; mc.shutdown(); }
    }

    @Override public void render(int mx, int my, float pt) {
        renderBackground();
        int cx = width / 2, y = height / 4 + 20;
        String dots = "...".substring(0, (int) (System.currentTimeMillis() / 400 % 4));
        ScreenRoomCode.head("Room " + Streamer.hide(code), cx, y, 0xFFFFFF, 44, "This room numbers its blocks differently.", err == null ? "Restarting with its numbers..." : err);
        drawStringCenteredShadow(fontRenderer, "This room numbers its blocks differently.", cx, y + 18, 0xE0E0E0);
        if (err == null) drawStringCenteredShadow(fontRenderer, "Restarting with its numbers" + dots, cx, y + 30, 0xA0A0A0);
        else drawStringCenteredShadow(fontRenderer, err, cx, y + 30, 0xFF8080);
        super.render(mx, my, pt);
    }
}
