package openhouse.mod;

import java.io.File;
import net.minecraft.client.gui.ButtonElement;
import net.minecraft.client.gui.Screen;
import org.jetbrains.annotations.NotNull;

public final class ScreenIdRestart extends Screen {
    final String code;
    final File numbers;
    Process kid;
    long quit_at = Long.MAX_VALUE;
    String err;
    private ButtonElement back;

    private boolean begun;
    ScreenIdRestart(String code) { this(code, BetaIds.DIR.isEmpty() ? null : new File(BetaIds.DIR)); }
    ScreenIdRestart(String code, File numbers) { super(null); this.code = code; this.numbers = numbers; }

    @Override public void init() {
        buttons.clear();
        back = add(new ButtonElement(0, width / 2 - 100, height / 4 + 120, 200, 20, "Back"));
        back.visible = err != null;
    }

    private File pack() {
        if (OpenHouseMod.PACK.isEmpty() || code.equals("worlds") && !OpenHouseMod.PACK.equals(DropIn.NAME)) return null;
        File p = new File(new File(OpenHouseMod.dataDir(), "packs"), OpenHouseMod.PACK);
        return p.isDirectory() ? p : null;
    }

    private void begin() {
        try {
            leave();
            Relaunch.numbers = numbers;
            File pack = pack();
            kid = Relaunch.start(pack, code, pack != null ? OpenHouseMod.PACK : null);
            quit_at = System.currentTimeMillis() + 4000;
        } catch (Exception e) {
            err = e.getMessage() == null ? e.toString() : e.getMessage();
            back.visible = true;
        }
    }

    private void leave() {
        if (mc.currentWorld == null) return;
        if (mc.isMultiplayerWorld()) mc.currentWorld.sendQuittingDisconnectingPacket();
        net.minecraft.core.data.registry.Registries.RECIPES = net.minecraft.core.data.registry.Registries.RECIPES_LOCAL_COPY;
        mc.changeWorld(null);
    }

    @Override protected void buttonClicked(@NotNull ButtonElement b) {
        if (b == back) mc.displayScreen(new net.minecraft.client.gui.ScreenMainMenu());
    }

    @Override public void tick() {
        if (!begun) { begun = true; begin(); }
        if (kid == null || quit_at == Long.MAX_VALUE) return;
        if (!kid.isAlive()) {
            File pack = pack();
            Process again = Relaunch.plain_again(kid, pack, code, pack != null ? OpenHouseMod.PACK : null);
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
        boolean room = !code.startsWith("server:") && !code.equals("worlds");
        String why = code.equals("worlds") ? "The blocks still have the last server's numbers." : "This " + (room ? "room" : "server") + " numbers its blocks differently.";
        String now = code.equals("worlds") ? "Restarting with your own" : "Restarting with its numbers";
        ScreenRoomCode.head(room ? "Room " + Streamer.hide(code) : "One moment", cx, y, 0xFFFFFF, 44, why, err == null ? now + "..." : err);
        drawStringCenteredShadow(fontRenderer, why, cx, y + 18, 0xE0E0E0);
        if (err == null) drawStringCenteredShadow(fontRenderer, now + dots, cx, y + 30, 0xA0A0A0);
        else drawStringCenteredShadow(fontRenderer, err, cx, y + 30, 0xFF8080);
        super.render(mx, my, pt);
    }
}
