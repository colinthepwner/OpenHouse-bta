package openhouse.mod;

import net.minecraft.client.gui.ButtonElement;
import net.minecraft.client.gui.Screen;
import org.jetbrains.annotations.NotNull;

import java.io.File;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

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

    private Process kid;
    private long log_len = -1, log_moved;
    private boolean tried_again, asked_again;
    private long crashed_at;
    private long shown_at;

    public ScreenDropIn(Screen back) { super(back); this.back = back; }

    private boolean early;
    private static final File AGAIN = new File("");
    public ScreenDropIn(Screen back, DropIn.Lacking had) { this(back); early = true; lack = had.need.isEmpty() ? null : had; err = had.getMessage(); started = true; shown_at = System.currentTimeMillis();

        if (lack == null && had.getMessage().contains(DropIn.died_log().getName()) && !had.getMessage().contains("(it got stuck)")) try {
            List<String> all = Files.readAllLines(DropIn.died_log().toPath(), java.nio.charset.StandardCharsets.ISO_8859_1);
            String how = had.getMessage().contains("(it crashed)") ? "crashed" : "exited";
            CrashReports.problem("The game restarted into the " + Rube.NAME + " mods " + how + " while starting", how, new ArrayList<>(all.subList(Math.max(0, all.size() - 200), all.size())));
        } catch (Exception ignored) { }
    }
    private File ready() throws Exception { return early ? AGAIN : DropIn.build(); }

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
                        if (got == 0) {

                            for (java.util.Map.Entry<File, java.util.List<String>> e : l.need.entrySet()) {
                                java.util.List<String> no = new ArrayList<>(e.getValue());
                                no.removeAll(found);
                                if (!no.isEmpty()) DropIn.cant_find(e.getKey(), DropIn.mod_name(e.getKey()), no);
                            }

                            if (!early) try { pack = ready(); return; } catch (DropIn.Lacking none) { }
                        }
                        if (got == 0) throw new java.io.IOException("Couldn't find " + String.join(", ", left) + " on Modrinth. Add " + (left.size() == 1 ? "it" : "them") + " to mods/" + DropIn.FOLDER + " yourself.");
                    }
                    try { pack = ready(); return; }
                    catch (DropIn.Lacking again) {
                        if (!fetch || round >= 5) throw again;
                        l = again;
                    }
                }
            } catch (Throwable e) {

                if (e instanceof DropIn.Lacking || e instanceof DropGet.Offline) OpenHouseMod.LOG.info("mods/{}: {}", DropIn.FOLDER, e.getMessage());
                else OpenHouseMod.LOG.warn("couldn't get mods/{} ready", DropIn.FOLDER, e);
                if (e instanceof DropIn.Lacking) lack = (DropIn.Lacking) e;
                if (e instanceof DropGet.Offline) lack = need;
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
                kid = p == AGAIN ? Relaunch.start(null, null) : Relaunch.start(p, null, DropIn.NAME);
                quit_at = System.currentTimeMillis() + 4000;
                skip.enabled = false;
            } catch (Exception e) { err = e.getMessage() == null ? e.toString() : e.getMessage(); pack = null; }
        }
        if (quit_at == Long.MAX_VALUE) return;

        if (pack == AGAIN) { if (System.currentTimeMillis() > quit_at) { quit_at = Long.MAX_VALUE; mc.shutdown(); } return; }
        Process k = kid;
        File log = new File(OpenHouseMod.dataDir(), "restart.log");
        if (k != null && !k.isAlive()) {
            Process again = Relaunch.plain_again(k, pack, null, DropIn.NAME);
            if (again != null) { kid = again; quit_at = System.currentTimeMillis() + 4000; log_len = -1; return; }
            gave_up("The game didn't start again with them (it stopped, exit " + k.exitValue() + ")", "exited"); return; }
        if (k != null && Relaunch.handoff != null && (crashed_at != 0 || Handoff.crashed(log))) {

            long now = System.currentTimeMillis();
            if (crashed_at == 0) crashed_at = now;
            if (now - crashed_at < 1500) return;

            k.destroyForcibly();
            gave_up("The game crashed starting with them", "crashed");
            return;
        }
        if (k != null && Relaunch.handoff != null && hung(k, log)) {
            k.destroyForcibly();
            ScreenRoomJoin.hang_report();
            if (!tried_again) {
                tried_again = true;
                OpenHouseMod.LOG.warn("the restarted game hung starting, trying it once more");
                try { kid = Relaunch.start(pack, null, DropIn.NAME); quit_at = System.currentTimeMillis() + 4000; log_len = -1; }
                catch (Exception e) { gave_up(e.getMessage() == null ? e.toString() : e.getMessage(), null); }
            } else gave_up("The game got stuck starting with them, twice", null);
            return;
        }

        if (Relaunch.handoff != null) {
            if (Handoff.ready(Relaunch.handoff) || System.currentTimeMillis() > quit_at + 600_000L) { quit_at = Long.MAX_VALUE; mc.shutdown(); }
        } else if (System.currentTimeMillis() > quit_at) { quit_at = Long.MAX_VALUE; mc.shutdown(); }
    }

    private void gave_up(String what, String why) {
        File was = pack;
        crashed_at = 0;
        quit_at = Long.MAX_VALUE;
        kid = null;
        pack = null;
        err = what + ". What it said is in openhouse/restart.log.";
        skip.enabled = true;
        OpenHouseMod.LOG.warn("{} (restart.log has the rest)", what);
        if (why != null) try {
            List<String> all = Files.readAllLines(new File(OpenHouseMod.dataDir(), "restart.log").toPath(), java.nio.charset.StandardCharsets.ISO_8859_1);

            if (!asked_again && DropIn.died_needing(all, was)) { asked_again = true; work(false); return; }
            CrashReports.problem("The game restarted into the " + Rube.NAME + " mods " + why + " while starting", why, new ArrayList<>(all.subList(Math.max(0, all.size() - 200), all.size())));
        } catch (Throwable ignored) { }
    }

    private boolean hung(Process p, File log) {
        if (!p.isAlive() || Handoff.ready(Relaunch.handoff)) return false;
        if (Handoff.stuck(Relaunch.handoff)) return true;
        long n = log.length(), now = System.currentTimeMillis();
        if (n != log_len) { log_len = n; log_moved = now; return false; }
        return now - log_moved > 180_000L;
    }

    @Override public void render(int mx, int my, float pt) {
        renderBackground();
        int cx = width / 2;
        String e = err, now = ModTranslate.now;
        String line = e != null ? ScreenRoomCode.fit(e, width - 40) : quit_at != Long.MAX_VALUE ? "Restarting with them..." : getting && !DropGet.now.isEmpty() ? ScreenRoomCode.fit(DropGet.now, width - 40) : now.isEmpty() ? "Looking at mods/" + DropIn.FOLDER : ScreenRoomCode.fit(now, width - 40);
        String count = e == null && ModTranslate.steps > 0 && quit_at == Long.MAX_VALUE ? Math.min(ModTranslate.step + 1, ModTranslate.steps) + " of " + ModTranslate.steps : null;
        String[] ls = e != null ? ScreenRoomCode.wrap(e, width - 40) : new String[] { line };

        int lh = Math.max(24, Math.min(47, height / 6)), ph = e != null ? 24 + 12 * ls.length : count == null ? 36 : 48, bh = add != null ? 44 : 20;

        int th = HookFeed.tip_h(this), fh = HookFeed.height(height - (lh + 12 + 10 + ph + 12 + bh) - 20 - th), fg = fh > 0 ? fh + 8 : 0;
        int top = Math.max(4, (height - th - (lh + 12 + 10 + ph + fg + 12 + bh)) / 2), y = top + lh + 12 + 10;
        Rube.logo(cx, top, lh);
        if (add != null) { add.yPosition = y + ph + fg + 12; skip.yPosition = y + ph + fg + 36; }
        else skip.yPosition = y + ph + fg + 12;
        if (fh > 0) HookFeed.draw(this, cx, y + ph + 10, fh);
        if (e != null) ScreenRoomCode.head(Rube.NAME + " couldn't get those mods ready", cx, y, 0xFF8080, ph, (CharSequence[]) ls);
        else ScreenRoomCode.head(Rube.NAME + " is getting your mods ready", cx, y, 0xFFFFFF, ph, line, count);
        for (int i = 0; i < ls.length; i++) drawStringCenteredShadow(fontRenderer, ls[i], cx, y + 22 + 12 * i, e != null ? 0xFFC0C0 : 0xC0C0C0);
        if (count != null) drawStringCenteredShadow(fontRenderer, count, cx, y + 34, 0x808080);
        HookFeed.tip(this, cx, skip.yPosition + 20);
        super.render(mx, my, pt);
    }
}
