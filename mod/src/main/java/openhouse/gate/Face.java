package openhouse.gate;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;

public final class Face {
    private Face() { }

    public static final String NAME = "RUBE";
    public static final String ICON = "/assets/openhouse/rube/icon.png", STANDIN = "/assets/openhouse/rube/standin.png",
        HEAD16 = "/assets/openhouse/rube/head16.png", HEAD33 = "/assets/openhouse/rube/head33.png";

    static Boolean rube;
    public static boolean rube() {
        Boolean r = rube;
        if (r != null) return r;
        boolean v = false;

        try {
            String p = System.getProperty("openhouse.face");
            if (p != null) v = p.equalsIgnoreCase("rube");

            else if (!Gate.rube()) v = Named.look();
        } catch (Throwable ignored) { }
        rube = v;
        return v;
    }

    static final class Named {
        static boolean look() throws Exception {
            File f = new File(new File(FabricLoader.getInstance().getGameDir().toFile(), "openhouse"), "face.txt");
            String was = f.isFile() ? new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8).trim().toLowerCase(Locale.ROOT) : "";
            ModContainer me = FabricLoader.getInstance().getModContainer("openhouse").orElse(null);
            boolean named = false;
            if (me != null) for (Path j : me.getOrigin().getPaths())
                if (j.getFileName() != null && j.getFileName().toString().toLowerCase(Locale.ROOT).contains("rube")) named = true;
            if (was.isEmpty() && named) {
                f.getParentFile().mkdirs();
                Files.write(f.toPath(), "rube".getBytes(StandardCharsets.UTF_8));
            }
            return was.isEmpty() ? named : was.equals("rube");
        }
    }

    public static String say(String s) { return s != null && rube() ? s.replace("OpenHouse", NAME) : s; }

    public static String name(String id, String was) {
        if (!rube() || was == null) return was;
        if (id.equals("openhouse")) return NAME;
        return id.startsWith("openhouse_") && was.startsWith("OpenHouse") ? NAME + was.substring(9) : was;
    }
    public static String about(String id, String was) {
        if (!rube() || was == null || !id.equals("openhouse")) return was;
        String cut = "No port forwarding.";
        int i = was.indexOf(cut);
        return "Run BTA! mods made for any version. Play with your friends using a room code." + (i < 0 ? "" : was.substring(i + cut.length()));
    }
}
