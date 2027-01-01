package openhouse.mod.mixin;

import openhouse.mod.OpenHouseMod;
import net.minecraft.client.gui.Screen;
import net.minecraft.client.gui.ScreenMainMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ScreenMainMenu.class, remap = false)
public abstract class ScreenMainMenuMixin {
    @Inject(method = "init", at = @At("TAIL"))
    private void openhouse$init(CallbackInfo ci) {
        OpenHouseMod.titleScreen((ScreenMainMenu) (Object) this);
    }

    @Unique
    private String openhouse$quiet_text() { return openhouse.gate.Face.say(openhouse$quiet_plain()); }

    @Unique
    private String openhouse$quiet_plain() {
        openhouse.Update.Release r = openhouse.mod.Updater.quiet;
        if (r == null) return null;
        net.minecraft.core.lang.I18n t = net.minecraft.core.lang.I18n.getInstance();
        switch (openhouse.mod.Updater.bg) {
            case DOWNLOADING: return t.translateKeyAndFormat("gui.openhouse.update.quiet.downloading", r.version, openhouse.mod.Updater.bg_pct);
            case READY: return t.translateKeyAndFormat("gui.openhouse.update.quiet.ready", r.version);
            case FAILED: return t.translateKeyAndFormat("gui.openhouse.update.quiet.failed", r.version);

            default: return r.important == null ? t.translateKeyAndFormat("gui.openhouse.update.quiet", r.version)
                    : r.important.isEmpty() ? t.translateKeyAndFormat("gui.openhouse.update.quiet.important", r.version)
                    : t.translateKeyAndFormat("gui.openhouse.update.quiet.important.why", r.version, r.important);
        }
    }

    @org.spongepowered.asm.mixin.Unique private static boolean openhouse$crash_seen;

    @Inject(method = "render", at = @At("TAIL"))
    private void openhouse$quiet(int mx, int my, float pt, CallbackInfo ci) {
        Screen me = (Screen) (Object) this;

        String bs = openhouse.mod.BackupSpace.notice;
        String s = openhouse$quiet_text();

        if (bs != null) {
            int lw = s == null ? 0 : Math.max(openhouse.mod.Txt.width(s), 160) + 14;
            int y = s == null ? 12 : 2;
            for (String l : openhouse.mod.ScreenRoomCode.wrap(bs, Math.max(120, me.width - 10 - lw))) {
                me.drawStringShadow(me.fontRenderer, l, s == null ? 2 : me.width - 2 - openhouse.mod.Txt.width(l), y, 0xA0A0A0);
                y += 9;
            }
        }

        if (!openhouse$crash_seen) { openhouse$crash_seen = true; openhouse.mod.CrashReports.crash_seen(); }
        if (openhouse.mod.CrashReports.crashed_last) {
            net.minecraft.core.lang.I18n t = net.minecraft.core.lang.I18n.getInstance();
            java.util.List<String> ls = new java.util.ArrayList<>();

            String top = t.translateKey("gui.openhouse.crashedlast"), why = t.translateKey("gui.openhouse.tryagain");
            java.util.List<String> w = java.util.Arrays.asList(openhouse.mod.CrashReports.crashed_why.split("\n"));
            String its = null, took = null;
            for (String l : w) { if (l.startsWith("other=")) its = l.substring(6); if (l.startsWith("took=")) took = l.substring(5); }
            if (its != null) {
                top += " " + t.translateKey("gui.openhouse.crashedlast.other").replace("%s", its);
                why = took != null ? t.translateKey("gui.openhouse.crashedlast.took").replace("%s", took) : w.contains("rube") ? t.translateKey("gui.openhouse.crashedlast.rube") : null;
            }
            int max = Math.min(me.width - 20, its != null ? 400 : 330);
            ls.addAll(java.util.Arrays.asList(openhouse.mod.ScreenRoomCode.wrap(top, max)));
            if (why != null) ls.addAll(java.util.Arrays.asList(openhouse.mod.ScreenRoomCode.wrap(why, max)));
            int y = s == null ? 11 : 21;
            for (String l : ls) { me.drawStringCenteredShadow(me.fontRenderer, l, me.width / 2, y, 0xE08060); y += 9; }
        }
        if (s == null) return;
        int w = openhouse.mod.Txt.width(s);
        openhouse.mod.Updater.Bg st = openhouse.mod.Updater.bg;
        boolean click = st == openhouse.mod.Updater.Bg.IDLE || st == openhouse.mod.Updater.Bg.FAILED;
        boolean over = click && mx >= 2 && mx < 2 + w && my >= 12 && my < 21;
        boolean imp = openhouse.mod.Updater.quiet != null && openhouse.mod.Updater.quiet.important != null;
        me.drawStringShadow(me.fontRenderer, s, 2, 12, st == openhouse.mod.Updater.Bg.READY ? 0x80E080 : over ? 0xFFFFA0 : imp ? 0xFF7040 : 0xE0C040);
    }

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void openhouse$quiet_click(int mx, int my, int btn, CallbackInfo ci) {
        String s = openhouse$quiet_text();
        openhouse.mod.Updater.Bg st = openhouse.mod.Updater.bg;
        if (s == null || btn != 0 || st == openhouse.mod.Updater.Bg.DOWNLOADING || st == openhouse.mod.Updater.Bg.READY) return;
        Screen me = (Screen) (Object) this;
        if (mx < 2 || mx >= 2 + openhouse.mod.Txt.width(s) || my < 12 || my >= 21) return;
        ci.cancel();
        openhouse.mod.Updater.updateOnQuit();
    }
}
