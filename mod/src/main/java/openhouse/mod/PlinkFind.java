package openhouse.mod;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Properties;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.fabricmc.loader.api.FabricLoader;

final class PlinkFind {
    private PlinkFind() { }

    static void fill() throws Exception {
        File game = FabricLoader.getInstance().getGameDir().toFile();
        String[] args = FabricLoader.getInstance().getLaunchArguments(true);
        String assets = null, idx = null;
        for (int i = 0; i + 1 < args.length; i++) {
            if (args[i].equals("--assetsDir")) assets = args[i + 1];
            else if (args[i].equals("--assetIndex")) idx = args[i + 1];
        }
        String json = null;
        for (String inst : Plink.need()) {
            String rel = "minecraft/sounds/note/" + inst + ".ogg";
            File f = new File(game, "resources/" + rel);
            if (!f.isFile() && assets != null) {
                f = new File(assets, "virtual/" + (idx != null ? idx : "legacy") + "/" + rel);
                if (!f.isFile() && idx != null) {
                    if (json == null) {
                        File j = new File(assets, "indexes/" + idx + ".json");
                        json = j.isFile() ? new String(Files.readAllBytes(j.toPath()), StandardCharsets.UTF_8) : "";
                    }
                    Matcher m = Pattern.compile("\"" + Pattern.quote(rel) + "\"\\s*:\\s*\\{\\s*\"hash\"\\s*:\\s*\"([0-9a-f]{40})\"").matcher(json);
                    if (m.find()) f = new File(assets, "objects/" + m.group(1).substring(0, 2) + "/" + m.group(1));
                }
            }
            if (f.isFile()) synchronized (Plink.class) { Plink.where.put(inst, f.getAbsolutePath()); }
        }

        boolean on = true;
        File s = new File(game, OpenHouseMod.MOD_ID + "/openhouse.properties");
        if (s.isFile()) {
            Properties p = new Properties();
            try (InputStream in = new FileInputStream(s)) { p.load(in); }
            on = !"false".equals(p.getProperty("chimes", "true").trim());
        }
        Plink.vol = on ? 1 : 0;
    }
}
