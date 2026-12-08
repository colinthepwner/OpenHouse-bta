package openhouse.mod;

import net.minecraft.client.gui.ButtonElement;
import net.minecraft.client.gui.Screen;
import org.jetbrains.annotations.NotNull;

import java.io.File;

public final class ScreenDropIn extends Screen {
    Screen back;
    volatile boolean left;
    private ButtonElement skip, add;
    private volatile DropIn.Lacking lack;
    private volatile boolean getting;
    private boolean add_shown;
    private volatile File pack;
    private volatile String err;
    private boolean started;
    private long quit_at = Long.MAX_VALUE;
    private long shown_at;

    public ScreenDropIn(Screen back) { super(back); this.back = back; }

    @Override public void init() {
        buttons.clear();
        skip = add(new ButtonElement(0, width / 2 - 100, height / 4 + 120, "Play Without Them"));
        add_shown = lack != null && !getting;
        add = add_shown ? add(new ButtonElement(1, width / 2 - 100, height / 4 + 96, "Add and restart")) : null;
        if (started) return;
        started = true;
        shown_at = System.currentTimeMillis();
        work(false);
    }

    private void work(boolean fetch) {
        DropIn.Lacking need = lack;
        lack = null; err = null; getting = fetch;
        Thread th = new Thread(() -> {
            try {
                DropIn.Lacking l = need;
                for (int round = 0; ; round++) {
                    if (fetch && l != null) {
                        int got = 0;
                        java.util.Set<String> left = new java.util.LinkedHashSet<>(), found = new java.util.HashSet<>();
                        for (java.util.Map.Entry<File, java.util.List<String>> e : l.need.entrySet()) {
                            java.util.Set<String> gone = DropGet.set(e.getValue());
                            gone.removeAll(found);
                            java.util.Set<String> was = DropGet.set(gone);
                            got += DropGet.fetch(e.getKey(), gone, DropIn.folder()).size();
                            was.removeAll(gone);
                            found.addAll(was);
                            left.addAll(gone);
                        }
                        left.removeAll(found);
                        java.util.Set<String> say = new java.util.LinkedHashSet<>();
                        for (String x : left) say.add(DropIn.shown(x));
                        left = say;
                        if (got == 0) throw new java.io.IOException("Couldn't find " + String.join(", ", left) + " on Modrinth. Add " + (left.size() == 1 ? "it" : "them") + " to mods/" + DropIn.FOLDER + " yourself.");
                    }
                    try { pack = DropIn.build(); return; }
                    catch (DropIn.Lacking again) {
                        if (!fetch || round >= 5) throw again;
                        l = again;
                    }
                }
            } catch (Throwable e) {
                OpenHouseMod.LOG.warn("couldn't get mods/{} ready", DropIn.FOLDER, e);
                if (e instanceof DropIn.Lacking) lack = (DropIn.Lacking) e;
                err = e.getMessage() == null ? e.toString() : e.getMessage();
            } finally { getting = false; }
        }, "OpenHouse mod translation");
        th.setDaemon(true);
        th.start();
    }

    @Override protected void buttonClicked(@NotNull ButtonElement b) {
        if (b == skip && quit_at == Long.MAX_VALUE && System.currentTimeMillis() - shown_at > 700) { left = true; mc.displayScreen(back); }
        if (b == add && add != null && lack != null && !getting && quit_at == Long.MAX_VALUE) { work(true); init(); }
    }

    @Override public void tick() {
        super.tick();
        if (add_shown != (lack != null && !getting)) init();
        File p = pack;
        if (p != null && quit_at == Long.MAX_VALUE && err == null) {
            try {
                Relaunch.start(p, null, DropIn.NAME);
                quit_at = System.currentTimeMillis() + 4000;
                skip.enabled = false;
            } catch (Exception e) { err = e.getMessage() == null ? e.toString() : e.getMessage(); pack = null; }
        }
        if (quit_at == Long.MAX_VALUE) return;

        if (Relaunch.handoff != null) {
            if (Handoff.ready(Relaunch.handoff) || System.currentTimeMillis() > quit_at + 600_000L) { quit_at = Long.MAX_VALUE; mc.shutdown(); }
        } else if (System.currentTimeMillis() > quit_at) { quit_at = Long.MAX_VALUE; mc.shutdown(); }
    }

    @Override public void render(int mx, int my, float pt) {
        renderBackground();
        int cx = width / 2;
        String e = err, now = ModTranslate.now;
        String line = e != null ? ScreenRoomCode.fit(e, width - 40) : quit_at != Long.MAX_VALUE ? "Restarting with them..." : getting && !DropGet.now.isEmpty() ? ScreenRoomCode.fit(DropGet.now, width - 40) : now.isEmpty() ? "Looking at mods/" + DropIn.FOLDER : ScreenRoomCode.fit(now, width - 40);
        String count = e == null && ModTranslate.steps > 0 && quit_at == Long.MAX_VALUE ? Math.min(ModTranslate.step + 1, ModTranslate.steps) + " of " + ModTranslate.steps : null;
        String[] ls = e != null ? ScreenRoomCode.wrap(e, width - 40) : new String[] { line };

        int lh = Math.max(24, Math.min(47, height / 6)), ph = e != null ? 24 + 12 * ls.length : count == null ? 36 : 48, bh = add != null ? 44 : 20;
        int top = Math.max(4, (height - (lh + 12 + 10 + ph + 12 + bh)) / 2), y = top + lh + 12 + 10;
        Rube.logo(cx, top, lh);
        if (add != null) { add.yPosition = y + ph + 12; skip.yPosition = y + ph + 36; }
        else skip.yPosition = y + ph + 12;
        if (e != null) ScreenRoomCode.head(Rube.NAME + " couldn't get those mods ready", cx, y, 0xFF8080, ph, (CharSequence[]) ls);
        else ScreenRoomCode.head(Rube.NAME + " is getting your mods ready", cx, y, 0xFFFFFF, ph, line, count);
        for (int i = 0; i < ls.length; i++) drawStringCenteredShadow(fontRenderer, ls[i], cx, y + 22 + 12 * i, e != null ? 0xFFC0C0 : 0xC0C0C0);
        if (count != null) drawStringCenteredShadow(fontRenderer, count, cx, y + 34, 0x808080);
        super.render(mx, my, pt);
    }
}
