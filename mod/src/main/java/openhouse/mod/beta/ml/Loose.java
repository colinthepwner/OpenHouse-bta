package openhouse.mod.beta.ml;

import net.fabricmc.loader.api.FabricLoader;
import openhouse.mod.beta.Beta;
import openhouse.vt.BetaTex;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import java.util.stream.Stream;

final class Loose {
    private Loose() { }

    static void out(String id) {
        try {
            var m = FabricLoader.getInstance().getModContainer(BetaTex.ns(id)).orElse(null);
            if (m == null) return;
            for (Path root : m.getRootPaths()) for (Path d : dirs(root)) copy(d, FabricLoader.getInstance().getGameDir().toAbsolutePath().normalize(), id);
            for (Path root : m.getRootPaths()) { settings(root, id); sounds(root); }
        } catch (Throwable t) { Beta.log(id + "'s loose files: " + t); }
    }

    private static void settings(Path root, String id) throws java.io.IOException {
        List<Path> l;
        try (Stream<Path> s = Files.list(root)) { l = s.filter(p -> Files.isRegularFile(p) && p.getFileName().toString().toLowerCase(Locale.ROOT).matches(".*\\.(txt|properties|cfg|conf|ini)")).collect(Collectors.toList()); }
        if (l.isEmpty()) return;
        List<String> code = code(root);
        for (Path f : l) {
            String n = f.getFileName().toString();
            if (code.stream().noneMatch(c -> c.contains(n))) continue;
            Path to = Path.of(openhouse.mod.beta.Where.at(FabricLoader.getInstance().getGameDir().resolve(n).toString()));
            if (Files.exists(to) || !to.toAbsolutePath().normalize().startsWith(FabricLoader.getInstance().getConfigDir().toAbsolutePath().normalize())) continue;
            Files.createDirectories(to.getParent());
            Files.copy(f, to);
            Beta.log("put " + id + "'s " + n + " in config/beta");
        }
    }
    private static List<String> code(Path root) throws java.io.IOException {
        List<String> code = new java.util.ArrayList<>();
        try (Stream<Path> s = Files.walk(root)) { for (Path c : (Iterable<Path>) s.filter(p -> p.toString().endsWith(".class"))::iterator) code.add(new String(Files.readAllBytes(c), java.nio.charset.StandardCharsets.ISO_8859_1)); }
        return code;
    }

    private static void sounds(Path root) throws java.io.IOException {
        Path res = root.resolve("resources");
        if (!Files.isDirectory(res) || code(root).stream().noneMatch(c -> c.contains("resources"))) return;
        Path to = FabricLoader.getInstance().getConfigDir().toAbsolutePath().normalize().resolve("beta/resources");
        try (Stream<Path> s = Files.walk(res)) { for (Path d : (Iterable<Path>) s.filter(Files::isDirectory)::iterator) Files.createDirectories(to.resolve(res.relativize(d).toString())); }
    }
    private static List<Path> dirs(Path root) throws java.io.IOException {
        try (Stream<Path> s = Files.walk(root, 2)) {
            return s.filter(p -> p.getFileName() != null && Files.isDirectory(p) && p.getFileName().toString().toLowerCase(Locale.ROOT).matches("(.*\\b(in|into|to) (the |your )?\\.?minecraft (folder|dir|directory)/?|\\.?minecraft_?(dir|folder)/?|\\.minecraft/?)")).collect(Collectors.toList());
        }
    }

    static boolean fine(String rel) {
        String r = rel.toLowerCase(Locale.ROOT);
        if (!r.contains("/") || r.contains("/.") || r.startsWith(".")) return false;
        if (r.matches("(mods|bin|saves|config|openhouse|logs|stats|texturepacks|resources|libraries|versions|world)/.*")) return false;
        return r.matches(".*\\.(txt|png|properties|cfg|csv|xml|json|nbt|dat|schematic|lang|ogg|wav|mus)");
    }
    private static void copy(Path from, Path game, String id) throws java.io.IOException {
        List<Path> all;
        try (Stream<Path> s = Files.walk(from)) { all = s.filter(p -> !p.equals(from)).collect(Collectors.toList()); }
        int n = 0;
        for (Path f : all) {
            String rel = from.relativize(f).toString().replace('\\', '/');
            Path to = game.resolve(rel).normalize();
            boolean dir = Files.isDirectory(f);
            if (!fine(dir ? (rel.endsWith("/") ? rel : rel + "/") + "x.txt" : rel) || !to.startsWith(game)) continue;

            to = Path.of(openhouse.mod.beta.Where.at(to.toString()));
            if (Files.exists(to)) continue;

            if (dir) { Files.createDirectories(to); continue; }
            Files.createDirectories(to.getParent());
            Files.copy(f, to);
            n++;
        }
        if (n > 0) Beta.log("put " + n + " of " + id + "'s files in config/beta");
    }
}
