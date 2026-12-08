package openhouse.mod;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.core.world.save.ISaveFormat;
import net.minecraft.core.world.save.SaveFile;
import openhouse.OpenHostList;

public final class OpenHostWorlds {
    private OpenHostWorlds() { }

    static String label(Minecraft mc, String name) {
        String tag = " " + net.minecraft.core.net.command.TextFormatting.ORANGE + "(Hosted using OpenHost)" + net.minecraft.core.net.command.TextFormatting.RESET;
        if (name == null) name = "";
        try {
            int room = 212 - openhouse.mod.Txt.width(tag);
            if (openhouse.mod.Txt.width(name) > room) {
                while (name.length() > 1 && openhouse.mod.Txt.width(name + "...") > room) name = name.substring(0, name.length() - 1);
                name = name + "...";
            }
        } catch (Throwable ignored) { }
        return name + tag;
    }

    public interface Rows { boolean openhouse$openhost(int row); boolean openhouse$picked(int row); int openhouse$rows(); }

    public static volatile OpenHostList.Server playing;

    static final Map<String, String> names = new java.util.concurrent.ConcurrentHashMap<>();
    public static String nameOf(OpenHostList.Server s) {
        String n = names.get(s.folder.getAbsolutePath());
        return n == null || n.isEmpty() ? s.level : n;
    }

    public static List<SaveFile> entries(Minecraft mc, Map<SaveFile, OpenHostList.Server> into) {
        List<SaveFile> out = new ArrayList<>();
        ISaveFormat own;
        try { own = mc.getSaveFormat(); } catch (Throwable t) { return out; }
        for (OpenHostList.Server s : OpenHostList.all()) {
            try {

                ISaveFormat f = own.getClass().getConstructor(File.class).newInstance(s.folder);
                for (SaveFile sf : f.getSaveFileList()) {
                    if (!sf.getFileName().equals(s.level)) continue;
                    names.put(s.folder.getAbsolutePath(), sf.getDisplayName());

                    String fn = sf.getFileName(), dn = sf.getDisplayName();
                    rename(sf, fn, s.folder.getName());
                    rename(sf, dn, label(mc, dn));
                    SaveFile mine = sf;
                    into.put(mine, s);
                    out.add(mine);
                }
            } catch (Throwable t) {
                OpenHouseMod.LOG.info("couldn't read the OpenHost world in {}: {}", s.folder, t.toString());
            }
        }
        return out;
    }

    static void rename(SaveFile sf, String was, String v) throws ReflectiveOperationException {
        java.lang.reflect.Field hit = null;
        for (int pass = 0; pass < 2 && hit == null; pass++)
            for (java.lang.reflect.Field f : SaveFile.class.getDeclaredFields()) {
                if (f.getType() != String.class || java.lang.reflect.Modifier.isStatic(f.getModifiers())) continue;
                f.setAccessible(true);
                Object o = f.get(sf);
                if (pass == 0 ? o == was : was != null && was.equals(o)) { hit = f; break; }
            }
        if (hit == null) throw new NoSuchFieldException("no field holds " + was);
        hit.set(sf, v);
    }

    public static void open(File dir) {

        String os = System.getProperty("os.name", "").toLowerCase(java.util.Locale.ROOT);
        String cmd = os.contains("win") ? "explorer" : os.contains("mac") ? "open" : "xdg-open";
        try { new ProcessBuilder(cmd, dir.getAbsolutePath()).start(); return; } catch (Exception ignored) { }
        try { java.awt.Desktop.getDesktop().open(dir); } catch (Throwable e) { OpenHouseMod.LOG.info("couldn't open {}: {}", dir, e.toString()); }
    }
}
