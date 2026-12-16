package openhouse.mod.beta;

import net.fabricmc.loader.api.FabricLoader;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Set;

public final class Where {
    private Where() { }

    static final Set<String> GAME = Set.of("saves", "resources", "texturepacks", "screenshots", "logs", "bin", "stats", "crash-reports", "options.txt", "servers.dat",
        "server.properties", "openhouse", "libraries", "versions", "assets", "world");

    private static final Set<String> OPENED = java.util.concurrent.ConcurrentHashMap.newKeySet();
    public static boolean opened(String name) { return OPENED.contains(name); }
    private static void note(Path conf, Path f) { if (f.startsWith(conf) && !f.equals(conf)) OPENED.add(conf.relativize(f).toString().replace('\\', '/')); }

    static Path game() { return FabricLoader.getInstance().getGameDir().toAbsolutePath().normalize(); }
    static Path conf() { return FabricLoader.getInstance().getConfigDir().toAbsolutePath().normalize(); }

    public static String at(File d, String n) { return at(new File(d, n).getPath()); }
    public static String at(String d, String n) { return at(new File(d, n).getPath()); }
    public static String at(String p) {
        if (p == null) return null;
        if (p.matches("/[A-Za-z]:/.*")) p = p.substring(1);
        try { return at(p, game(), conf(), !System.getProperty("openhouse.pack", "").isEmpty()); }
        catch (RuntimeException e) { return p; }
    }
    static String at(String p, Path game, Path conf, boolean pack) {
        Path f = game.resolve(p).normalize();

        if (!f.startsWith(game) && f.getFileName() != null && !Files.exists(f)) {
            Path to = conf.resolve("beta").resolve(f.getFileName().toString());
            if (Files.exists(to)) { note(conf, to); return to.toString(); }
        }
        note(conf, f);
        if (!f.startsWith(game) || f.equals(game) || f.startsWith(conf)) return p;
        Path r = game.relativize(f);
        String top = r.getName(0).toString();

        if (top.equals("config")) {
            Path c = r.getNameCount() == 1 ? conf : conf.resolve(r.subpath(1, r.getNameCount()));
            note(conf, c);
            return c.toString();
        }
        if (top.equals("resources") && !Files.exists(f) && Files.exists(conf.resolve("beta").resolve(r))) return conf.resolve("beta").resolve(r).toString();
        if (GAME.contains(top) || Files.exists(game.resolve(top).resolve("level.dat"))) return his(p, f, game);
        if (top.equals("mods") && (r.getNameCount() == 1 || Files.isRegularFile(game.resolve(r.subpath(0, 2))))) return p;
        Path to = conf.resolve("beta").resolve(r);
        if (!pack) bring(f, to);

        if (Files.isDirectory(f.getParent())) to.getParent().toFile().mkdirs();
        return to.toString();
    }

    public static net.minecraft.core.entity.player.Player whose;
    private static final Set<String> NAMES = java.util.concurrent.ConcurrentHashMap.newKeySet();
    static String his(String p, Path f, Path game) {
        if (!Beta.server()) return p;
        net.minecraft.core.entity.player.Player who = whose != null ? whose : openhouse.mod.beta.game.Minecraft.theMinecraft.field_2806;
        Path w = f.getParent();
        while (w != null && w.startsWith(game) && !Files.exists(w.resolve("level.dat"))) w = w.getParent();
        if (w == null || !w.startsWith(game) || w.equals(f) || Files.isDirectory(f)) return p;
        String n = w.relativize(f).toString();
        if (whose != null) NAMES.add(n);

        if (who == null || who.username == null || !NAMES.contains(n) || openhouse.mod.server.ServerRoom.LAN && (openhouse.mod.server.ServerRoom.lanHostName == null || openhouse.mod.server.ServerRoom.isLanHostName(who.username))) return p;
        Path to = w.resolve("beta_players").resolve(who.username.replaceAll("[^A-Za-z0-9_-]", "_")).resolve(n);
        to.getParent().toFile().mkdirs();
        return to.toString();
    }

    static void bring(Path from, Path to) {
        try {
            if (Files.isDirectory(from)) {
                if (Files.exists(to)) return;
                try (java.util.stream.Stream<Path> s = Files.walk(from)) { for (Path k : (Iterable<Path>) s::iterator) if (Files.isRegularFile(k)) bring(k, to.resolve(from.relativize(k))); }
                return;
            }
            if (!Files.isRegularFile(from) || Files.exists(to) && Files.getLastModifiedTime(from).compareTo(Files.getLastModifiedTime(to)) <= 0) return;
            Files.createDirectories(to.getParent());
            Files.copy(from, to, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.COPY_ATTRIBUTES);
        } catch (IOException e) { Beta.log_once("couldn't bring " + from + " along: " + e); }
    }
}
