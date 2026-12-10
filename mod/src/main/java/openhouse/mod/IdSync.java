package openhouse.mod;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Screen;

public final class IdSync {
    private IdSync() { }

    static final String CONFLICT = "gungun974.uselessnumerical.ConflictScreen";
    static final long AGAIN = 5 * 60_000L;

    public static Screen screen(Minecraft mc, Screen s) {
        if (s == null || !s.getClass().getName().equals(CONFLICT)) return s;
        String code = OpenHouseMod.joinedRoom();
        if (code == null) return s;

        File mark = new File(OpenHouseMod.dataDir(), "idsync.txt");
        try {
            if (mark.isFile() && System.currentTimeMillis() - mark.lastModified() < AGAIN
                    && new String(Files.readAllBytes(mark.toPath()), StandardCharsets.UTF_8).trim().equals(code)) {
                OpenHouseMod.LOG.warn("room {} still has other block numbers after loading them: the mod's own screen", code);
                return s;
            }
        } catch (Exception ignored) { }
        try {
            Object cfg = null;
            for (java.lang.reflect.Field f : s.getClass().getDeclaredFields())
                if (f.getType().getName().endsWith(".MinecraftIdsConfiguration")) { f.setAccessible(true); cfg = f.get(s); }
            if (cfg == null) return s;
            cfg.getClass().getMethod("saveInstanceConfiguration").invoke(cfg);
            mark.getParentFile().mkdirs();
            Files.write(mark.toPath(), code.getBytes(StandardCharsets.UTF_8));
            openhouse.OhCrash.note("room " + code + " numbers blocks differently (UselessNumerical): loaded its table, restarting into it");
            return new ScreenIdRestart(code);
        } catch (Throwable t) {
            OpenHouseMod.LOG.warn("couldn't load room {}'s block numbers for UselessNumerical: {}", code, t.toString());
            return s;
        }
    }
}
