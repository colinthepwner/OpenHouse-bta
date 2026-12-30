package openhouse.mod.voice;

import net.minecraft.client.gui.ButtonElement;
import net.minecraft.client.gui.Screen;
import net.minecraft.core.lang.I18n;
import openhouse.mod.Chime;
import openhouse.mod.Nick;
import openhouse.mod.NickRules;
import openhouse.mod.OpenHouseMod;
import openhouse.mod.Streamer;

public final class BetaOpts {
    private BetaOpts() { }

    public static String tr(String k) { return I18n.getInstance().translateKey(k); }

    public static String nick() { return Nick.mine(); }
    public static void set_nick(String s) { Nick.set(s); }
    public static int nick_max() { return NickRules.MAX; }

    public static boolean hurt_custom() { return VoiceCfg.hurt_custom; }
    public static void hurt_toggle() {
        if (HurtClip.busy()) return;
        VoiceCfg.hurt_custom = !VoiceCfg.hurt_custom;
        VoiceCfg.save();
        if (VoiceCfg.hurt_custom) HurtClip.neutral_under();
    }

    static String said_shown;
    static long said_until;

    public static String hurt_text() {
        String name = tr("options.player.hurtsound") + ": ";
        if (HurtClip.recording()) return name + tr("gui.openhouse.hurt.rec");
        if (HurtClip.loading) return name + tr("gui.openhouse.hurt.checking");
        String s = HurtClip.said;
        if (s != null) { HurtClip.said = null; said_shown = s; said_until = System.currentTimeMillis() + 3000; }
        if (said_shown != null && System.currentTimeMillis() < said_until) return name + tr(said_shown);
        said_shown = null;
        return name + tr("options.player.hurtsound." + (VoiceCfg.hurt_custom ? "custom" : "default"));
    }

    static boolean pressing;
    static long down_at;
    public static void mic_down(int mb) {
        if (HurtClip.loading || System.currentTimeMillis() - HurtClip.picker_closed < HurtClip.PICKER_GRACE) return;
        if (mb == 1) { said_shown = null; HurtClip.upload(); return; }
        if (mb != 0) return;
        if (HurtClip.recording()) { HurtClip.stop(); pressing = false; return; }
        HurtClip.said = null; said_shown = null;
        HurtClip.start();
        pressing = true;
        down_at = System.currentTimeMillis();
    }
    public static void mic_up() {
        if (!pressing) return;
        pressing = false;
        if (System.currentTimeMillis() - down_at < HurtSoundComponent.CLICK_MS) HurtClip.until_quiet(); else HurtClip.stop();
    }
    public static void mic_close() { if (HurtClip.recording()) HurtClip.stop(); pressing = false; }

    static final ButtonElement G = new ButtonElement(0, 0, 0, 20, 20, "");
    public static void draw_mic(int x, int y) {
        boolean has = HurtClip.has();
        int c = HurtClip.recording() ? VoiceHud.pulse(VoiceHud.RED) : has ? HurtSoundComponent.SET : HurtSoundComponent.ORANGE;
        int ix = x + (20 - 9) / 2, iy = y + (20 - 12) / 2;
        VoiceHud.mic(G, ix + 1, iy + 1, VoiceHud.SHADOW, false);
        VoiceHud.mic(G, ix, iy, c, false);
        if (has && !HurtClip.recording()) {
            int tx = x + 13, ty = y + 12;
            tick(tx + 1, ty + 1, VoiceHud.SHADOW);
            tick(tx, ty, HurtSoundComponent.TICK);
        }
    }
    static void tick(int x, int y, int c) {
        G.drawRect(x, y + 1, x + 1, y + 3, c);
        G.drawRect(x + 1, y + 2, x + 2, y + 4, c);
        G.drawRect(x + 2, y + 1, x + 3, y + 3, c);
        G.drawRect(x + 3, y, x + 4, y + 2, c);
        G.drawRect(x + 4, y - 1, x + 5, y + 1, c);
    }

    public static float vol() { return VoiceCfg.vol / 2; }
    public static void set_vol(float v) { VoiceCfg.vol = Math.max(0, Math.min(2, v * 2)); VoiceCfg.save(); }
    public static String vol_text(float v) { return tr("options.openhouse.voice") + ": " + (v <= 0 ? tr("options.off") : Math.round(v * 200) + "%"); }

    public static boolean chimes() { return Chime.is_on(); }
    public static void chimes_toggle(boolean shift) {
        boolean v = !Chime.is_on();
        Chime.set(v);
        if (v) { if (shift) Chime.demo(); else Chime.play("sounds_on"); }
    }

    public static boolean locator() { return OpenHouseMod.locator_on(); }
    public static void locator_toggle() { OpenHouseMod.set_locator(!OpenHouseMod.locator_on()); }
    public static boolean waypoints() { return openhouse.mod.Marks.on(); }
    public static void waypoints_toggle() { openhouse.mod.Marks.set_on(!openhouse.mod.Marks.on()); }
    public static boolean mod_updates() { return OpenHouseMod.mod_updates(); }
    public static void mod_updates_toggle() { OpenHouseMod.set_mod_updates(!OpenHouseMod.mod_updates()); }

    static final String[] MODES = { "auto", "on", "off" };
    public static void streamer_next() {
        String m = Streamer.mode();
        int i = 0;
        for (int k = 0; k < MODES.length; k++) if (MODES[k].equals(m)) i = k;
        Streamer.set_mode(MODES[(i + 1) % MODES.length]);
    }
    public static String streamer_text() {
        String m = Streamer.mode(), v;
        if (!"auto".equals(m)) v = tr("options." + m);
        else { String f = Streamer.found(); v = f != null ? I18n.getInstance().translateKeyAndFormat("gui.openhouse.streamer.auto.on", f) : tr("gui.openhouse.streamer.auto"); }
        return tr("options.openhouse.streamer") + ": " + v;
    }

    public static Object voice_screen(Object parent) { return new ScreenVoice((Screen) parent); }
}
