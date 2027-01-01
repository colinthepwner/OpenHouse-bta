package openhouse.mod;

import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.fabricmc.loader.api.metadata.ModMetadata;

public final class ModIcons {
    private ModIcons() { }

    static final Map<String, BufferedImage> made = new HashMap<>();

    static final java.util.Set<String> SKIP = new java.util.HashSet<>(java.util.Arrays.asList("minecraft", "java", "fabricloader", "mixinextras"));

    public static synchronized BufferedImage missing(ModMetadata md) {
        String id = md.getId();
        if (SKIP.contains(id) || id.startsWith("fabric")) return null;
        if (made.containsKey(id)) return made.get(id);
        BufferedImage out = null;
        try {
            ModContainer c = FabricLoader.getInstance().getModContainer(id).orElse(null);
            if (c != null && !has_own(c, md)) {
                if (id.startsWith("openhouse_")) out = ours(id);
                else out = pick(c, id);
            }
        } catch (Throwable ignored) { }
        made.put(id, out);
        return out;
    }

    static BufferedImage ours(String id) {
        try {
            ModContainer oh = FabricLoader.getInstance().getModContainer("openhouse").orElse(null);
            if (oh == null) return null;
            boolean r = openhouse.gate.Face.rube();
            Path p = oh.findPath(id.equals("openhouse_v7_stubs") ? (r ? openhouse.gate.Face.STANDIN.substring(1) : "assets/openhouse/standin.png") : r ? openhouse.gate.Face.ICON.substring(1) : "icon.png").orElse(null);
            if (p == null) return null;
            try (InputStream in = Files.newInputStream(p)) { return javax.imageio.ImageIO.read(in); }
        } catch (Throwable t) { return null; }
    }

    static boolean has_own(ModContainer c, ModMetadata md) {
        String p = md.getIconPath(64).orElse("assets/" + md.getId() + "/icon.png");
        try { return Files.exists(c.getPath(p)); } catch (Throwable t) { return false; }
    }

    static BufferedImage pick(ModContainer c, String id) {
        List<Path> items = new ArrayList<>(), blocks = new ArrayList<>();
        for (Path root : c.getRootPaths()) {
            Path a = root.resolve("assets");
            if (!Files.isDirectory(a)) continue;
            try (Stream<Path> w = Files.walk(a, 6)) {
                w.forEach(p -> {
                    String s = p.toString().replace('\\', '/').toLowerCase(java.util.Locale.ROOT);
                    if (!s.endsWith(".png")) return;
                    if (s.contains("/textures/item/") || s.contains("/textures/items/")) items.add(p);
                    else if (s.contains("/textures/block/") || s.contains("/textures/blocks/")) blocks.add(p);
                });
            } catch (Exception ignored) { }
        }
        String bare = id.replaceAll("[^a-z0-9]", "");
        for (List<Path> l : java.util.Arrays.asList(items, blocks)) {
            l.sort((x, y) -> {
                int nx = named(x, bare), ny = named(y, bare);
                return nx != ny ? ny - nx : x.toString().compareTo(y.toString());
            });
            for (Path p : l) {
                BufferedImage img = read_square(p);
                if (img != null) return img;
            }
        }
        return null;
    }

    static int named(Path p, String bare) {
        String f = p.getFileName().toString().toLowerCase(java.util.Locale.ROOT).replaceAll("[^a-z0-9]", "");
        return f.startsWith(bare) || bare.startsWith(f.replace("png", "")) ? 1 : 0;
    }

    static BufferedImage read_square(Path p) {
        try (InputStream in = Files.newInputStream(p)) {
            BufferedImage img = javax.imageio.ImageIO.read(in);
            if (img == null || img.getWidth() != img.getHeight() || img.getWidth() < 8 || img.getWidth() > 256) return null;
            int seen = 0;
            for (int y = 0; y < img.getHeight(); y++) for (int x = 0; x < img.getWidth(); x++) if ((img.getRGB(x, y) >>> 24) > 16) seen++;
            if (seen < img.getWidth() * img.getHeight() / 8) return null;
            int k = Math.max(1, 64 / img.getWidth()), n = img.getWidth() * k;
            BufferedImage big = new BufferedImage(n, n, BufferedImage.TYPE_INT_ARGB);
            for (int y = 0; y < n; y++) for (int x = 0; x < n; x++) big.setRGB(x, y, img.getRGB(x / k, y / k));
            return big;
        } catch (Exception e) { return null; }
    }
}
