package openhouse.mod.cmds;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import net.fabricmc.loader.api.FabricLoader;

import java.io.Reader;
import java.io.Writer;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Map;
import java.util.TreeMap;

public final class Store {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Type T = new TypeToken<Map<String, Long>>() {}.getType();
	private final String file;
	private Map<String, Long> data;

	public Store(String file) { this.file = file; }

	private Path path() { return FabricLoader.getInstance().getGameDir().resolve("sovryncmds").resolve(file); }

	public synchronized Map<String, Long> all() {
		if (data != null) return data;
		data = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
		Path f = path();
		if (Files.isRegularFile(f)) {
			try (Reader r = Files.newBufferedReader(f, StandardCharsets.UTF_8)) {
				Map<String, Long> got = GSON.fromJson(r, T);
				if (got != null) data.putAll(got);
			} catch (Exception e) {
				Sovryn.LOG.error("{} is busted, starting fresh", file, e);
			}
		}
		return data;
	}

	public synchronized void put(String k, long v) {
		all().put(k, v);
		Path f = path();
		try {
			Files.createDirectories(f.getParent());
			Path tmp = f.resolveSibling(file + ".tmp");
			try (Writer w = Files.newBufferedWriter(tmp, StandardCharsets.UTF_8)) { GSON.toJson(data, T, w); }
			Files.move(tmp, f, StandardCopyOption.REPLACE_EXISTING);
		} catch (Exception e) {
			Sovryn.LOG.error("couldnt save {}", file, e);
		}
	}
}
