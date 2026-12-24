package openhouse.mod;

import net.fabricmc.loader.api.FabricLoader;

import java.io.File;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.TreeSet;

final class Unpin {
    private Unpin() { }
    static final String FILE = "fabric_loader_dependencies.json";

    static void run() {
        if (!System.getProperty("openhouse.pack", "").isEmpty()) return;
        try {
            File gd = FabricLoader.getInstance().getGameDir().toFile(), data = new File(gd, "openhouse");
            File f = FabricLoader.getInstance().getConfigDir().resolve(FILE).toFile(), mark = new File(data, "unpin.sha");
            String had = f.isFile() ? new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8) : null;
            if (had != null && !(mark.isFile() && new String(Files.readAllBytes(mark.toPath()), StandardCharsets.UTF_8).trim().equals(sha(had)))) return;
            TreeSet<String> ids = new TreeSet<>();
            try (InputStream in = Unpin.class.getResourceAsStream("/assets/openhouse/unpin.txt")) {
                if (in != null) for (String l : new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\n")) if (ok(l.trim())) ids.add(l.trim());
            }
            String prop = System.getProperty("fabric.modsFolder", "");
            File[] ov = new File(prop.isEmpty() ? new File(gd, "mods") : new File(prop), DropIn.FOLDER).listFiles((d, n) -> n.toLowerCase(java.util.Locale.ROOT).endsWith(".jar"));
            if (ov != null) for (File x : ov) { String id = DropIn.mod_id(x); if (id != null && ok(id)) ids.add(id); }
            if (ids.isEmpty()) return;
            StringBuilder b = new StringBuilder("{\n  \"version\": 1,\n  \"overrides\": {\n");
            int n = 0;
            for (String id : ids) b.append(n++ == 0 ? "" : ",\n").append("    \"").append(id).append("\": { \"-depends\": { \"minecraft\": \"*\" } }");
            String now = b.append("\n  }\n}\n").toString();
            if (now.equals(had)) return;
            f.getParentFile().mkdirs();
            data.mkdirs();

            File tmp = new File(f.getPath() + ".tmp");
            Files.write(tmp.toPath(), now.getBytes(StandardCharsets.UTF_8));
            Files.write(mark.toPath(), sha(now).getBytes(StandardCharsets.UTF_8));
            Files.move(tmp.toPath(), f.toPath(), StandardCopyOption.REPLACE_EXISTING);
        } catch (Throwable t) { }
    }

    static boolean ok(String id) { return id.matches("[a-z][a-z0-9_\\-]{1,63}") && !id.equals("minecraft") && !id.equals("java") && !id.equals("fabricloader"); }

    static String sha(String s) throws Exception {
        StringBuilder b = new StringBuilder();
        for (byte x : java.security.MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.UTF_8))) b.append(String.format("%02x", x));
        return b.toString();
    }
}
