package openhouse.mod.cmds;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.entity.player.Player;

import java.io.Reader;
import java.io.Writer;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.TreeMap;

public final class Homes {
	private Homes() {}

	public static final int MAX = 16;

	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Type T = new TypeToken<Map<String, Map<String, Map<String, Spot>>>>() {}.getType();
	private static Map<String, Map<String, Map<String, Spot>>> data;

	private static Path file() {
		return FabricLoader.getInstance().getGameDir().resolve("sovryncmds").resolve("homes.json");
	}

	private static synchronized Map<String, Map<String, Map<String, Spot>>> all() {
		if (data != null) return data;
		data = new TreeMap<>();
		Path f = file();
		if (Files.isRegularFile(f)) {
			try (Reader r = Files.newBufferedReader(f, StandardCharsets.UTF_8)) {
				Map<String, Map<String, Map<String, Spot>>> got = GSON.fromJson(r, T);
				if (got != null) data.putAll(got);
			} catch (Exception e) {
				Sovryn.LOG.error("homes.json is busted, starting fresh (old file left alone)", e);
			}
		}
		return data;
	}

	public static volatile int stamp;

	private static synchronized void save() {
		stamp++;
		Path f = file();
		try {
			Files.createDirectories(f.getParent());
			Path tmp = f.resolveSibling("homes.json.tmp");
			try (Writer w = Files.newBufferedWriter(tmp, StandardCharsets.UTF_8)) { GSON.toJson(data, T, w); }
			Files.move(tmp, f, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
		} catch (Exception e) {
			Sovryn.LOG.error("couldnt save homes", e);
		}
	}

	public static volatile String client_key;

	private static String world_key(Player p) {
		String ck = client_key;
		if (ck != null && p.world != null && p.world.isClientSide) return ck;
		try { return p.world.getLevelData().getWorldName() + "|" + p.world.getRandomSeed(); }
		catch (Throwable t) { return "default"; }
	}

	public static Map<String, Spot> of(Player p) { return of(p, ""); }

	public static synchronized Map<String, Spot> of(Player p, String kind) {
		return all().computeIfAbsent(world_key(p), k -> new TreeMap<>()).computeIfAbsent(p.username + kind, k -> new TreeMap<>());
	}

	public static boolean set(Player p, String name, Spot s) { return set(p, name, s, ""); }
	public static boolean del(Player p, String name) { return del(p, name, ""); }

	public static synchronized boolean set(Player p, String name, Spot s, String kind) {
		Map<String, Spot> m = of(p, kind);
		if (!m.containsKey(name) && m.size() >= MAX) return false;
		m.put(name, s);
		save();
		return true;
	}

	public static synchronized Map<String, Spot> peek(Player p, String kind) {
		Map<String, Map<String, Spot>> w = all().get(world_key(p));
		Map<String, Spot> m = w == null ? null : w.get(p.username + kind);
		return m == null ? java.util.Collections.emptyMap() : new TreeMap<>(m);
	}

	public static synchronized java.util.List<Object[]> public_marks(Player p) {
		java.util.List<Object[]> out = new java.util.ArrayList<>();
		Map<String, Map<String, Spot>> w = all().get(world_key(p));
		if (w == null) return out;
		for (Map.Entry<String, Map<String, Spot>> u : w.entrySet()) {
			String k = u.getKey();
			if (!k.endsWith("#marks") || k.equals(p.username + "#marks")) continue;
			for (Map.Entry<String, Spot> e : u.getValue().entrySet()) if (e.getValue().pub) out.add(new Object[] { k.substring(0, k.length() - 6), e.getKey(), e.getValue() });
		}
		return out;
	}

	public static synchronized boolean set_icon(Player p, String name, String icon, String kind) {
		Spot s = of(p, kind).get(name);
		if (s == null) return false;
		s.icon = icon;
		save();
		return true;
	}

	public static synchronized boolean set_pub(Player p, String name, boolean pub, String kind) {
		Spot s = of(p, kind).get(name);
		if (s == null) return false;
		s.pub = pub;
		save();
		return true;
	}

	public static synchronized boolean del(Player p, String name, String kind) {
		boolean had = of(p, kind).remove(name) != null;
		if (had) save();
		return had;
	}
}
