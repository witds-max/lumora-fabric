package id.lumora;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import com.google.gson.FieldNamingPolicy;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import net.fabricmc.loader.api.FabricLoader;

/** Config: config/lumora.json (nama field snake_case). */
public final class LumoraConfig {
	private static final Gson GSON = new GsonBuilder()
			.setPrettyPrinting()
			.disableHtmlEscaping()
			.setFieldNamingPolicy(FieldNamingPolicy.LOWER_CASE_WITH_UNDERSCORES)
			.create();

	public static final class Rank {
		public String group = "";
		public String display = "";
		public int weight = 0;
		public boolean opOnly = false;

		public Rank() {
		}

		public Rank(String group, String display, int weight, boolean opOnly) {
			this.group = group;
			this.display = display;
			this.weight = weight;
			this.opOnly = opOnly;
		}
	}

	public static final class Key {
		public String crate = "";
		public String display = "";

		public Key() {
		}

		public Key(String crate, String display) {
			this.crate = crate;
			this.display = display;
		}
	}

	public static final class Features {
		public boolean playerMenu = true;
		public boolean playerList = true;
		public boolean nightVision = true;
		public boolean joinQuitMessage = true;
		public boolean banner = true;
		/** /spawn /home /warp /back /tpa */
		public boolean essentials = true;
		/** format chat dengan prefix rank */
		public boolean chat = true;
	}

	public static final class MenuActions {
		public boolean teleport = true;
		public boolean seen = true;
		public boolean inventory = true;
		public boolean spawn = true;
		public boolean rank = true;
		public boolean giveKey = true;
		public boolean ban = true;
	}

	public static final class ClearLag {
		public boolean enabled = true;
		public int intervalSeconds = 600;
		public List<Integer> chatTimes = new ArrayList<>(List.of(30, 20, 10, 5, 4, 3, 2, 1));
		public List<Integer> titleTimes = new ArrayList<>(List.of(30, 20, 10, 5, 4, 3, 2, 1));
		public boolean skipWhenEmpty = true;
		/** Dicocokkan sebagai potongan nama dimensi, contoh: "the_nether". */
		public List<String> excludeWorlds = new ArrayList<>();
		public Chat chat = new Chat();
		public Title title = new Title();
		public Sound sound = new Sound();

		public static final class Chat {
			public boolean enabled = true;
			public String warn = "&#55ccff&l[CLEARLAG] &fItem di tanah akan dibersihkan dalam &#55ccff&l{time} &fdetik";
			public String done = "&#55ccff&l[CLEARLAG] &fBerhasil menghapus &#55ccff&l{count} &fitem di tanah";
		}

		public static final class Title {
			public boolean enabled = true;
			public String title = "&#55ccff&l{time} DETIK";
			public int finalSeconds = 5;
			public String finalTitle = "&#55ccff&l{time}";
			public String subtitle = "&#7fdcff&lITEM DI TANAH DI HAPUS";
			public boolean showDone = true;
			public String doneTitle = "&#55ccff&lSELESAI";
			public String doneSubtitle = "&#7fdcff&lITEM DI TANAH SUDAH DIHAPUS";
			public int fadeIn = 2;
			public int stay = 16;
			public int fadeOut = 4;
		}

		public static final class Sound {
			public boolean enabled = true;
			public String warn = "minecraft:block.note_block.hat";
			public String done = "minecraft:entity.player.levelup";
			public double volume = 1.0;
			public double warnPitch = 1.4;
			public double donePitch = 1.2;
		}
	}

	public String serverName = "LUMORA";
	public String prefix = "&#55ccff&l[{server}] &f";
	public String menuTitleFormat = "&#55ccff&l{server} &8\u00bb &f{title}";
	public String joinMessage = "&#55ccff&l+ &f{player} &7bergabung";
	public String quitMessage = "&c&l- &f{player} &7keluar";

	/** Placeholder: {rank} {player} {message} {server} */
	public String chatFormat = "{rank} &f{player}&8: {message}";
	public String chatMessageColor = "&7";
	public int maxHomes = 3;
	public int tpaTimeoutSeconds = 60;
	public boolean spawnOnFirstJoin = true;

	public List<Rank> ranks = defaultRanks();
	public String defaultGroup = "default";
	public String defaultDisplay = "&f&lMEMBER";

	/** Placeholder: {uuid} {player} {group} */
	public String rankSetCommand = "lp user {uuid} parent set {group}";
	/** Placeholder: {crate} {amount} {player}. Ganti dengan command mod crate kamu. */
	public String keyGiveCommand = "give {player} minecraft:tripwire_hook {amount}";
	/** Placeholder: {staff} {player} */
	public String teleportCommand = "tp {staff} {player}";
	/** Placeholder: {player}. Butuh mod yang menyediakan /spawn (mis. Essential Commands). */
	public String spawnCommand = "execute as {player} run spawn";
	/** Placeholder: {player} {staff} */
	public String banCommand = "ban {player} Dibanned oleh {staff}";

	public List<Key> keys = defaultKeys();
	public ClearLag clearlag = new ClearLag();
	public Features features = new Features();
	public MenuActions menuActions = new MenuActions();

	private static List<Rank> defaultRanks() {
		List<Rank> r = new ArrayList<>();
		r.add(new Rank("owner", "&4&lOWNER", 100, true));
		r.add(new Rank("developer", "&5&lDEVELOPER", 90, true));
		r.add(new Rank("staff", "&b&lSTAFF", 80, true));
		r.add(new Rank("helper", "&3&lHELPER", 70, false));
		r.add(new Rank("admin", "&c&lADMIN", 60, true));
		r.add(new Rank("mythic", "&d&lMYTHIC", 50, false));
		r.add(new Rank("creator", "&6&lCREATOR", 45, false));
		r.add(new Rank("legend", "&e&lLEGEND", 40, false));
		r.add(new Rank("master", "&9&lMASTER", 30, false));
		r.add(new Rank("elite", "&a&lELITE", 20, false));
		return r;
	}

	private static List<Key> defaultKeys() {
		List<Key> k = new ArrayList<>();
		k.add(new Key("Gacha-Common", "&7&lCommon Key"));
		k.add(new Key("Gacha-Uncommon", "&a&lUncommon Key"));
		k.add(new Key("Gacha-Rare", "&b&lRare Key"));
		k.add(new Key("Gacha-Epic", "&d&lEpic Key"));
		k.add(new Key("Gacha-VIP", "&6&lVIP Key"));
		k.add(new Key("Gacha-VVIP", "&c&lVVIP Key"));
		return k;
	}

	public static Path path() {
		return FabricLoader.getInstance().getConfigDir().resolve("lumora.json");
	}

	public static LumoraConfig load() {
		Path p = path();
		if (Files.exists(p)) {
			try (Reader r = Files.newBufferedReader(p)) {
				LumoraConfig c = GSON.fromJson(r, LumoraConfig.class);
				if (c != null) {
					c.sanitize();
					c.save(); // tulis ulang supaya field baru muncul
					return c;
				}
			} catch (Exception e) {
				LumoraMod.LOGGER.error("lumora.json rusak, memakai nilai bawaan (file TIDAK ditimpa): {}", e.toString());
				LumoraConfig c = new LumoraConfig();
				c.sanitize();
				return c;
			}
		}
		LumoraConfig c = new LumoraConfig();
		c.save();
		return c;
	}

	public void save() {
		try {
			Files.createDirectories(path().getParent());
			try (Writer w = Files.newBufferedWriter(path())) {
				GSON.toJson(this, w);
			}
		} catch (IOException e) {
			LumoraMod.LOGGER.error("Gagal menyimpan lumora.json: {}", e.toString());
		}
	}

	private void sanitize() {
		if (ranks == null) ranks = defaultRanks();
		if (keys == null) keys = defaultKeys();
		if (clearlag == null) clearlag = new ClearLag();
		if (clearlag.chat == null) clearlag.chat = new ClearLag.Chat();
		if (clearlag.title == null) clearlag.title = new ClearLag.Title();
		if (clearlag.sound == null) clearlag.sound = new ClearLag.Sound();
		if (clearlag.chatTimes == null) clearlag.chatTimes = new ArrayList<>();
		if (clearlag.titleTimes == null) clearlag.titleTimes = new ArrayList<>();
		if (clearlag.excludeWorlds == null) clearlag.excludeWorlds = new ArrayList<>();
		if (clearlag.intervalSeconds < 5) clearlag.intervalSeconds = 5;
		if (features == null) features = new Features();
		if (menuActions == null) menuActions = new MenuActions();
		if (serverName == null) serverName = "LUMORA";
		if (prefix == null) prefix = "";
		if (chatFormat == null) chatFormat = "{rank} &f{player}&8: {message}";
		if (chatMessageColor == null) chatMessageColor = "&7";
		if (maxHomes < 0) maxHomes = 0;
		if (tpaTimeoutSeconds < 5) tpaTimeoutSeconds = 5;
	}

	/** Ganti {server} lalu ubah ke teks. */
	public String fill(String s) {
		return s == null ? "" : s.replace("{server}", serverName);
	}
}
