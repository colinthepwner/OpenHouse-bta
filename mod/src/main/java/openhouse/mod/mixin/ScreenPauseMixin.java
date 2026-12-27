package openhouse.mod.mixin;

import openhouse.mod.OpenHouseMod;
import openhouse.mod.LocalServer;
import openhouse.mod.ScreenOpenToFriends;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ButtonElement;
import net.minecraft.client.gui.Screen;
import net.minecraft.client.gui.ScreenPause;
import net.minecraft.core.Global;
import net.minecraft.core.achievement.stat.StatList;
import net.minecraft.core.lang.I18n;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ScreenPause.class, remap = false, priority = 1100)
public abstract class ScreenPauseMixin {
    private static final int OPEN = 7701, CODE = 7702, COPY = 7703;

    private static final int VOICE = 7704;

    private static final int JOINED = 7705;

    private static final int TIMELINE = 1, REPLACE = 7706;
    private static final int ICON = 20;
    private static long copiedUntil;

    private boolean openhouse$shared, openhouse$stacked;

    private boolean openhouse$drawn;

    @Inject(method = "init", at = @At("TAIL"))
    private void openhouse$init(CallbackInfo ci) {
        Screen s = (Screen) (Object) this;
        openhouse$shared = openhouse$stacked = openhouse$drawn = false;
        I18n t = I18n.getInstance();
        int x = s.width / 2 - 100, y = s.height / 4 + 56;
        if ((!s.mc.isMultiplayerWorld() || LocalServer.solo_on()) && s.mc.currentWorld != null) {
            ButtonElement b = new ButtonElement(OPEN, x, y, 200, 20, t.translateKey("gui.openhouse.lan.button.open"));
            if (!LocalServer.supported()) {

                b.enabled = false;
                b.displayString = t.translateKeyAndFormat("gui.openhouse.lan.button.unsupported", LocalServer.gameVersion());
            }
            s.buttons.add(b);
        } else if (LocalServer.hosting() && s.mc.isMultiplayerWorld()) {
            s.buttons.add(new ButtonElement(CODE, x, y, 200 - ICON - 2, 20, codeLabel(s.mc, 200 - ICON - 2, false)));
            s.buttons.add(new ButtonElement(COPY, x + 200 - ICON, y, ICON, 20, ""));
            for (ButtonElement b : s.buttons) if (b.id == 1) b.displayString = t.translateKey("gui.openhouse.lan.button.close");
        }
        else if (s.mc.isMultiplayerWorld() && s.mc.currentWorld != null) {
            ButtonElement b = new ButtonElement(JOINED, x, y, 200, 20, joinedLabel(s.mc, 200, false));
            b.enabled = false;
            s.buttons.add(b);
        }
        if (s.mc.currentWorld != null) s.buttons.add(new ButtonElement(VOICE, x - ICON - 2, y, ICON, 20, ""));

        if (openhouse.mod.WorldGuard.visiting() && (!s.mc.isMultiplayerWorld() || LocalServer.ours())) {
            for (ButtonElement b : new java.util.ArrayList<>(s.buttons)) {
                if (b.id != 1) continue;
                b.width = 98;
                b.displayString = fitLabel(s.mc, "gui.openhouse.rewind.pause.back", 98);
                s.buttons.add(new ButtonElement(REPLACE, b.xPosition + 102, b.yPosition, 98, 20, fitLabel(s.mc, "gui.openhouse.rewind.pause.replace", 98)));
            }
        }
        openhouse$layout();
    }

    private static ButtonElement buttonById(Screen s, int id) {
        for (ButtonElement b : s.buttons) if (b.id == id) return b;
        return null;
    }

    private static String fitLabel(Minecraft mc, String key, int width) {
        I18n t = I18n.getInstance();
        String full = t.translateKey(key);
        return mc == null || openhouse.mod.Txt.width(full) <= width - 8 ? full : t.translateKey(key + ".short");
    }

    @Inject(method = "render", at = @At("HEAD"))
    private void openhouse$render(int mx, int my, float partialTick, CallbackInfo ci) {
        openhouse$layout();
        openhouse$drawn = true;
        Screen s = (Screen) (Object) this;
        for (ButtonElement b : s.buttons) {

            boolean over = b.visible && mx >= b.xPosition && mx < b.xPosition + b.width && my >= b.yPosition && my < b.yPosition + b.height;
            if (b.id == CODE) b.displayString = codeLabel(s.mc, b.width, openhouse.mod.Streamer.revealed(CODE, over));
            if (b.id == JOINED) b.displayString = joinedLabel(s.mc, b.width, openhouse.mod.Streamer.revealed(JOINED, over));
            if (b.id == OPEN && b.enabled) b.displayString = openLabel(s.mc, b.width);
        }
    }

    @Inject(method = "render", at = @At("TAIL"))
    private void openhouse$icon(int mx, int my, float partialTick, CallbackInfo ci) {
        Screen s = (Screen) (Object) this;
        openhouse.mod.Icons.red(s, s.fontRenderer, buttonById(s, REPLACE));

        ButtonElement code = buttonById(s, CODE);

        if (code != null && code.visible && openhouse.mod.OpenHouseDiscord.shareCode) {
            int x0 = code.xPosition, y0 = code.yPosition, x1 = x0 + code.width, y1 = y0 + code.height, c = 0xFF5865F2;
            s.drawRect(x0, y0, x1, y0 + 1, c); s.drawRect(x0, y1 - 1, x1, y1, c);
            s.drawRect(x0, y0 + 1, x0 + 1, y1 - 1, c); s.drawRect(x1 - 1, y0 + 1, x1, y1 - 1, c);
        }
        if (code != null && code.visible && mx >= code.xPosition && mx < code.xPosition + code.width && my >= code.yPosition && my < code.yPosition + code.height)
            s.drawStringCenteredShadow(s.fontRenderer, I18n.getInstance().translateKey(openhouse.mod.Streamer.on() && !openhouse.mod.Streamer.revealed(CODE, true)
                    ? "gui.openhouse.lan.button.code.tip.streamer" : openhouse.mod.OpenHouseDiscord.shareCode ? "gui.openhouse.lan.button.code.tip.public" : "gui.openhouse.lan.button.code.tip"),
                    s.width / 2, code.yPosition + code.height > s.height - 16 ? 4 : s.height - 14, 0xA0A0A0);
        for (ButtonElement b : s.buttons) {
            if (b.id == VOICE && b.visible) {
                boolean off = !openhouse.mod.voice.VoiceCfg.on || openhouse.mod.voice.VoiceCfg.muted;
                int c = off ? openhouse.mod.voice.VoiceHud.RED : openhouse.mod.voice.Voice.talking() ? openhouse.mod.voice.VoiceHud.GOLD : 0xFFE0E0E0;

                int mx0 = b.xPosition + (b.width - 9) / 2, my0 = b.yPosition + (b.height - 12) / 2;
                openhouse.mod.voice.VoiceHud.mic(s, mx0 + 1, my0 + 1, openhouse.mod.voice.VoiceHud.SHADOW, off);
                openhouse.mod.voice.VoiceHud.mic(s, mx0, my0, c, off);
            }
            if (b.id != COPY || !b.visible) continue;

            if (System.currentTimeMillis() < copiedUntil) openhouse.mod.Icons.copied(s, b.xPosition, b.yPosition, b.width, b.height);
            else openhouse.mod.Icons.clipboard(s, b.xPosition, b.yPosition, b.width, b.height);
        }
    }

    private void openhouse$layout() {
        Screen s = (Screen) (Object) this;
        ButtonElement ours = null, copy = null, mic = null;
        for (ButtonElement b : s.buttons) {
            if (b.id == OPEN || b.id == CODE || b.id == JOINED) ours = b;
            if (b.id == COPY) copy = b;
            if (b.id == VOICE) mic = b;
        }
        if (!openhouse$drawn) untangle(s);
        if (ours == null) return;

        if (openhouse$shared && !openhouse$stacked && (covered(s, ours) || covered(s, copy) || covered(s, mic))) openhouse$stacked = true;
        if (!openhouse$stacked && !openhouse$shared) openhouse$share(s, ours, copy, mic);
        if (openhouse$stacked) stack(s, ours, copy, mic);
    }

    private void openhouse$share(Screen s, ButtonElement ours, ButtonElement copy, ButtonElement mic) {
        int cx = s.width / 2;
        ButtonElement other = under(s, ours);
        if (other == null) other = under(s, copy);
        if (other != null) {

            if (other.width > 200) { openhouse$stacked = true; return; }
            openhouse$shared = true;

            other.width = 98;
            other.xPosition = cx - 100;
            int x = cx + 2, w = 98;
            if (mic != null) { mic.xPosition = x; mic.yPosition = ours.yPosition; x += ICON + 2; w -= ICON + 2; }
            if (copy != null) { copy.xPosition = cx + 2 + 98 - ICON; w -= ICON + 2; }
            ours.xPosition = x;
            ours.width = w;
            relabel(s, ours);
        } else if (covered(s, mic)) {

            openhouse$shared = true;
            mic.xPosition = ours.xPosition;
            ours.xPosition += ICON + 2;
            ours.width -= ICON + 2;
            relabel(s, ours);
        }
    }

    private static void stack(Screen s, ButtonElement ours, ButtonElement copy, ButtonElement mic) {
        ButtonElement col = null;
        for (ButtonElement b : s.buttons) if (b.visible && !is_ours(b) && (col == null || b.width > col.width)) col = b;
        if (col == null) return;
        int x = col.xPosition, w = col.width, top = col.yPosition, bottom = top + col.height;
        for (ButtonElement b : s.buttons) {
            if (!b.visible || is_ours(b) || b.xPosition >= x + w || b.xPosition + b.width <= x) continue;
            top = Math.min(top, b.yPosition);
            bottom = Math.max(bottom, b.yPosition + b.height);
        }
        ButtonElement rep = buttonById(s, REPLACE);
        if (rep != null && covered(s, rep)) {
            rep.xPosition = x; rep.width = w;
            rep.yPosition = bottom + 24 <= s.height ? bottom + 4 : Math.max(0, top - 24);
        }
        if (rep != null) { top = Math.min(top, rep.yPosition); bottom = Math.max(bottom, rep.yPosition + rep.height); }
        int y = bottom + 24 <= s.height ? bottom + 4 : Math.max(0, top - 24);
        ours.yPosition = y;
        if (mic != null) {
            mic.yPosition = y;
            mic.xPosition = x - ICON - 2;
            if (mic.xPosition < 0 || covered(s, mic)) { mic.xPosition = x; x += ICON + 2; w -= ICON + 2; }
        }
        if (copy != null) { copy.yPosition = y; copy.xPosition = x + w - ICON; w -= ICON + 2; }
        ours.xPosition = x;
        ours.width = w;
        relabel(s, ours);
    }

    private static boolean is_ours(ButtonElement b) { return b.id >= OPEN && b.id <= REPLACE; }

    private static final int[] GAME = { 0, 1, 4, 5, 6, 7 };
    private static boolean game_btn(ButtonElement b) { for (int i : GAME) if (b.id == i) return true; return false; }
    private static void untangle(Screen s) {
        for (ButtonElement b : new java.util.ArrayList<>(s.buttons)) {
            if (!b.visible || is_ours(b) || game_btn(b)) continue;
            boolean half = false;

            for (ButtonElement g : s.buttons) if (g.visible && game_btn(g) && g.yPosition != b.yPosition && overlaps(b, g)) half = true;
            if (!half) continue;
            int bottom = 0;
            for (ButtonElement o : s.buttons) {
                if (o == b || !o.visible || is_ours(o) || o.xPosition >= b.xPosition + b.width || o.xPosition + o.width <= b.xPosition) continue;
                bottom = Math.max(bottom, o.yPosition + o.height);
            }
            if (bottom + 4 + b.height <= s.height) b.yPosition = bottom + 4;
        }
    }

    private static ButtonElement under(Screen s, ButtonElement ours) {
        if (ours != null) for (ButtonElement b : s.buttons) if (b.visible && !is_ours(b) && overlaps(b, ours)) return b;
        return null;
    }

    private static boolean covered(Screen s, ButtonElement b) { return under(s, b) != null; }

    private static boolean overlaps(ButtonElement a, ButtonElement b) {
        return a.xPosition < b.xPosition + b.width && a.xPosition + a.width > b.xPosition
                && a.yPosition < b.yPosition + b.height && a.yPosition + a.height > b.yPosition;
    }

    private static void relabel(Screen s, ButtonElement b) {
        if (b.id == CODE) b.displayString = codeLabel(s.mc, b.width, false);
        if (b.id == JOINED) b.displayString = joinedLabel(s.mc, b.width, false);
        if (b.id == OPEN && b.enabled) b.displayString = openLabel(s.mc, b.width);
    }

    private static String openLabel(Minecraft mc, int width) {
        I18n t = I18n.getInstance();
        String full = t.translateKey("gui.openhouse.lan.button.open");
        return mc == null || openhouse.mod.Txt.width(full) <= width - 8 ? full : t.translateKey("gui.openhouse.lan.button.open.short");
    }

    private static String codeLabel(Minecraft mc, int width, boolean revealed) {
        I18n t = I18n.getInstance();
        LocalServer ls = LocalServer.current();
        String code = ls == null ? null : openhouse.mod.Streamer.shown(ls.code, revealed);
        String[] tries;
        if (code == null && ls != null && ls.roomProblem != null) tries = new String[] { t.translateKey("gui.openhouse.lan.button.blocked"), t.translateKey("gui.openhouse.lan.button.blocked.short") };
        else if (code == null) tries = new String[] { t.translateKey("gui.openhouse.lan.button.nocode"), t.translateKey("gui.openhouse.lan.button.nocode.short") };
        else {

            boolean pub = openhouse.mod.OpenHouseDiscord.shareCode;
            tries = new String[] { t.translateKeyAndFormat(pub ? "gui.openhouse.lan.button.code.public" : "gui.openhouse.lan.button.code", code),
                    t.translateKeyAndFormat(pub ? "gui.openhouse.lan.button.code.short.public" : "gui.openhouse.lan.button.code.short", code), code };
        }

        for (String l : tries) if (mc == null || openhouse.mod.Txt.width(l) <= width - 8) return l;
        return tries[tries.length - 1];
    }

    private static String joinedLabel(Minecraft mc, int width, boolean revealed) {
        I18n t = I18n.getInstance();
        String code = OpenHouseMod.joinedRoom();
        if (code == null || code.isEmpty()) code = openhouse.mod.voice.Voice.server_code();
        if (code == null || code.isEmpty()) return t.translateKey("gui.openhouse.lan.button.open");
        code = openhouse.mod.Streamer.shown(code, revealed);
        String[] tries = { t.translateKeyAndFormat("gui.openhouse.lan.button.joined", code), t.translateKeyAndFormat("gui.openhouse.lan.button.joined.short", code), code };
        for (String l : tries) if (mc == null || openhouse.mod.Txt.width(l) <= width - 8) return l;
        return tries[tries.length - 1];
    }

    @Inject(method = "buttonClicked", at = @At("HEAD"), cancellable = true)
    private void openhouse$clicked(ButtonElement button, CallbackInfo ci) {
        Minecraft mc = ((Screen) (Object) this).mc;
        if ((button.id == TIMELINE || button.id == REPLACE) && openhouse.mod.WorldGuard.visiting()
                && (!mc.isMultiplayerWorld() || LocalServer.ours())) {

            ci.cancel();
            if (button.id == TIMELINE) openhouse.mod.ScreenRewind.leave(mc, false);
            else mc.displayScreen(new openhouse.mod.ScreenReplaceConfirm((Screen) (Object) this, () -> openhouse.mod.ScreenRewind.leave(mc, true)));
            return;
        }
        if (button.id == VOICE) {
            ci.cancel();
            mc.displayScreen(new openhouse.mod.voice.ScreenVoice((Screen) (Object) this));
        } else if (button.id == OPEN && LocalServer.solo_on()) {

            ci.cancel();
            LocalServer.current().share();
            mc.displayScreen(new net.minecraft.client.gui.ScreenPause());
        } else if (button.id == OPEN) {
            ci.cancel();
            String world = OpenHouseMod.worldFolder(mc);
            if (world == null) {
                mc.hudIngame.addChatMessage(I18n.getInstance().translateKey("gui.openhouse.lan.noworld"));
                return;
            }

            mc.statsCounter.add(StatList.leaveGameStat, 1);
            LocalServer ls = LocalServer.start(mc, world);
            try {
                mc.changeWorld(null);
            } finally {

                try { openhouse.mod.RegionFiles.release(); } finally { ls.worldClosed(); }
            }
            mc.displayScreen(new ScreenOpenToFriends(ls, false));
        } else if (button.id == COPY) {
            ci.cancel();
            LocalServer ls = LocalServer.current();

            boolean shift = org.lwjgl.input.Keyboard.isKeyDown(org.lwjgl.input.Keyboard.KEY_LSHIFT) || org.lwjgl.input.Keyboard.isKeyDown(org.lwjgl.input.Keyboard.KEY_RSHIFT);
            String what = ls == null ? null : shift && ls.steam != null ? ls.steam : ls.code;
            if (what != null) {
                try { Global.accessor.copyToClipboard(what); } catch (Exception ignored) { }
                copiedUntil = System.currentTimeMillis() + 1500;
            }
        } else if (button.id == CODE && (org.lwjgl.input.Keyboard.isKeyDown(org.lwjgl.input.Keyboard.KEY_LSHIFT) || org.lwjgl.input.Keyboard.isKeyDown(org.lwjgl.input.Keyboard.KEY_RSHIFT))) {

            ci.cancel();
            openhouse.mod.ScreenRoomText.askPassword((Screen) (Object) this);
        } else if (button.id == CODE) {

            ci.cancel();
            openhouse.mod.OpenHouseDiscord.shareCode = !openhouse.mod.OpenHouseDiscord.shareCode;
            openhouse.mod.PublicRooms.host_set(mc, openhouse.mod.OpenHouseDiscord.shareCode);
            mc.hudIngame.addChatMessage(I18n.getInstance().translateKey(openhouse.mod.OpenHouseDiscord.shareCode
                    ? "gui.openhouse.discord.public" : "gui.openhouse.discord.friends"));
        } else if (button.id == 1 && LocalServer.ours() && mc.isMultiplayerWorld()) {

            ci.cancel();
            mc.statsCounter.add(StatList.leaveGameStat, 1);
            mc.currentWorld.sendQuittingDisconnectingPacket();
            mc.changeWorld(null);
            LocalServer ls = LocalServer.current();
            ls.stop();
            mc.displayScreen(new ScreenOpenToFriends(ls, true));
        }
    }
}
