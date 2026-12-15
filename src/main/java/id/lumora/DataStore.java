package id.lumora;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import net.fabricmc.loader.api.FabricLoader;

/** Data spawn, home, dan warp. File: config/lumora-data.json */
public final class DataStore {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	public Loc spawn;
	public Map<String, Map<String, Loc>> homes = new LinkedHashMap<>();
	public Map<String, Loc> warps = new LinkedHashMap<>();

	private static Path path() {
		return FabricLoader.getInstance().getConfigDir().resolve("lumora-data.json");
	}

	public static DataStore load() {
		if (Files.exists(path())) {
			try (Reader r = Files.newBufferedReader(path())) {
				DataStore d = GSON.fromJson(r, DataStore.class);
				if (d != null) {
					if (d.homes == null) d.homes = new LinkedHashMap<>();
					if (d.warps == null) d.warps = new LinkedHashMap<>();
					return d;
				}
			} catch (Exception e) {
				LumoraMod.LOGGER.error("Gagal membaca lumora-data.json: {}", e.toString());
			}
		}
		return new DataStore();
	}

	public Map<String, Loc> homesOf(UUID id) {
		return homes.getOrDefault(id.toString(), Collections.emptyMap());
	}

	public Map<String, Loc> homesForEdit(UUID id) {
		return homes.computeIfAbsent(id.toString(), k -> new LinkedHashMap<>());
	}

	public void save() {
		try {
			Files.createDirectories(path().getParent());
			try (Writer w = Files.newBufferedWriter(path())) {
				GSON.toJson(this, w);
			}
		} catch (IOException e) {
			LumoraMod.LOGGER.error("Gagal menyimpan lumora-data.json: {}", e.toString());
		}
	}
}
