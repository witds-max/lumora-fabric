package id.lumora;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;

import net.fabricmc.loader.api.FabricLoader;

/** Mencatat semua pemain yang pernah join (untuk /bukulist). File: config/lumora-players.json */
public final class PlayerStore {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	public static final class Entry {
		public String name;
		public long lastSeen;
	}

	private Map<String, Entry> players = new LinkedHashMap<>();

	private static Path path() {
		return FabricLoader.getInstance().getConfigDir().resolve("lumora-players.json");
	}

	public static PlayerStore load() {
		PlayerStore s = new PlayerStore();
		if (Files.exists(path())) {
			try (Reader r = Files.newBufferedReader(path())) {
				Map<String, Entry> m = GSON.fromJson(r, new TypeToken<LinkedHashMap<String, Entry>>() {
				}.getType());
				if (m != null) {
					s.players = m;
				}
			} catch (Exception e) {
				LumoraMod.LOGGER.error("Gagal membaca lumora-players.json: {}", e.toString());
			}
		}
		return s;
	}

	/** @return true jika pemain ini baru pertama kali tercatat */
	public boolean record(String uuid, String name) {
		boolean isNew = !players.containsKey(uuid);
		Entry e = players.computeIfAbsent(uuid, k -> new Entry());
		e.name = name;
		e.lastSeen = System.currentTimeMillis();
		save();
		return isNew;
	}

	public List<Entry> all() {
		List<Entry> list = new ArrayList<>(players.values());
		list.sort((a, b) -> String.valueOf(a.name).compareToIgnoreCase(String.valueOf(b.name)));
		return list;
	}

	private void save() {
		try {
			Files.createDirectories(path().getParent());
			try (Writer w = Files.newBufferedWriter(path())) {
				GSON.toJson(players, w);
			}
		} catch (IOException e) {
			LumoraMod.LOGGER.error("Gagal menyimpan lumora-players.json: {}", e.toString());
		}
	}
}
