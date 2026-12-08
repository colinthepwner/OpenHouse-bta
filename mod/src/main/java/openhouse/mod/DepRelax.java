package openhouse.mod;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.fabricmc.loader.api.metadata.ModDependency;

final class DepRelax {
    private DepRelax() { }

    static int run() throws Exception {
        String v = FabricLoader.getInstance().getModContainer("minecraft").map(m -> m.getMetadata().getVersion().getFriendlyString()).orElse("");
        String fam = family(v);
        if (fam == null) return 0;
        File f = new File(FabricLoader.getInstance().getConfigDir().toFile(), "fabric_loader_dependencies.json");
        Gson g = new GsonBuilder().setPrettyPrinting().create();
        JsonObject root = f.isFile() ? g.fromJson(new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8), JsonObject.class) : null;
        if (root == null) { root = new JsonObject(); root.addProperty("version", 1); }
        if (!root.has("overrides") || !root.get("overrides").isJsonObject()) root.add("overrides", new JsonObject());
        JsonObject ov = root.getAsJsonObject("overrides");
        int added = 0;
        for (ModContainer m : FabricLoader.getInstance().getAllMods()) {
            String id = m.getMetadata().getId();
            if (id.equals("minecraft") || id.equals("java") || id.equals("fabricloader") || id.equals("openhouse") || ov.has(id)) continue;
            for (ModDependency d : m.getMetadata().getDependencies()) {
                if (d.getKind() != ModDependency.Kind.DEPENDS || !d.getModId().equals("minecraft")) continue;
                String want = String.valueOf(d.getVersionRequirements());
                if (!want.contains(fam) || want.contains("*")) continue;
                JsonObject drop = new JsonObject(), what = new JsonObject();
                what.addProperty("minecraft", "IGNORED");
                drop.add("-depends", what);
                ov.add(id, drop);
                added++;
            }
        }
        if (added == 0) return 0;
        Files.write(f.toPath(), g.toJson(root).getBytes(StandardCharsets.UTF_8));
        return added;
    }

    static String family(String v) {
        if (v.startsWith("1.0.0-beta.7.3") || v.equals("b1.7.3")) return null;
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("^(\\d+)\\.(\\d+)").matcher(v.replaceAll("^1\\.0\\.0-beta\\.", ""));
        return m.find() ? m.group(1) + "." + m.group(2) : null;
    }
}
