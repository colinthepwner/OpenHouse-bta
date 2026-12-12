package openhouse.mod;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Screen;
import net.minecraft.core.lang.I18n;

public final class ScreenGuard {
    private ScreenGuard() { }

    static final Set<String> told = new HashSet<>();

    public static boolean caught(Minecraft mc, Screen s, Throwable t) {
        if (s == null || mc == null || !(t instanceof RuntimeException || t instanceof LinkageError || t instanceof StackOverflowError)) return false;
        String cls = s.getClass().getName();
        if (cls.startsWith("net.minecraft.") || cls.startsWith("openhouse.")) return false;
        List<String> lines = new ArrayList<>();
        for (String l : CrashReports.stack(t).split("\r?\n")) lines.add(l);
        String who = CrashReports.blame(lines);
        if (who == null || who.isEmpty()) who = cls.substring(cls.lastIndexOf('.') + 1);
        OpenHouseMod.LOG.error("{}'s screen {} threw, closed it instead of crashing the game", who, cls, t);
        Screen back = null;
        try { back = s.getParentScreen(); } catch (Throwable ignored) { }
        if (back == s) back = null;
        try { mc.displayScreen(back); }
        catch (Throwable x) { try { mc.displayScreen(null); } catch (Throwable ignored) { } }

        if (told.add(who + "|" + t)) {
            String msg;
            try { msg = I18n.getInstance().translateKeyAndFormat("gui.openhouse.screen.broke", who); }
            catch (Throwable x) { msg = who + "'s menu ran into a problem and was closed."; }
            synchronized (CrashReports.chat) { CrashReports.chat.add(msg); }
            CrashReports.problem("A mod's menu broke and was closed (blamed " + who + ")", t.toString(), lines);
        }
        return true;
    }
}
