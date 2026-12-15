package id.lumora.command;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.stream.Collectors;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;

import id.lumora.DataStore;
import id.lumora.Loc;
import id.lumora.LumoraMod;
import id.lumora.util.Teleports;
import id.lumora.util.Util;
import me.lucko.fabric.api.permissions.v0.Permissions;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/** Fitur ala Essentials: spawn, home, warp, back, tpa. */
public final class EssentialsCommands {
	private record TpaRequest(UUID from, boolean here, long expiresAt) {
	}

	/** Kunci = UUID penerima permintaan. */
	private static final Map<UUID, TpaRequest> TPA = new HashMap<>();

	private static final SuggestionProvider<CommandSourceStack> HOMES = (ctx, b) -> {
		ServerPlayer p = ctx.getSource().getPlayer();
		List<String> names = p == null ? List.of() : new ArrayList<>(data().homesOf(p.getUUID()).keySet());
		return SharedSuggestionProvider.suggest(names, b);
	};
	private static final SuggestionProvider<CommandSourceStack> WARPS = (ctx, b) ->
			SharedSuggestionProvider.suggest(new ArrayList<>(data().warps.keySet()), b);
	private static final SuggestionProvider<CommandSourceStack> PLAYERS = (ctx, b) -> {
		MinecraftServer s = LumoraMod.server();
		List<String> names = s == null ? List.of()
				: s.getPlayerList().getPlayers().stream().map(Util::name).collect(Collectors.toList());
		return SharedSuggestionProvider.suggest(names, b);
	};

	private EssentialsCommands() {
	}

	private static DataStore data() {
		return LumoraMod.data();
	}

	private static Predicate<CommandSourceStack> perm(String node) {
		return s -> LumoraMod.cfg().features.essentials && Permissions.check(s, node, true);
	}

	private static Predicate<CommandSourceStack> admin() {
		return s -> LumoraMod.cfg().features.essentials && Permissions.check(s, "lumora.admin", 2);
	}

	private static ServerPlayer player(CommandSourceStack s) {
		ServerPlayer p = s.getPlayer();
		if (p == null) {
			s.sendSystemMessage(id.lumora.util.Fmt.component("&cHanya bisa dipakai oleh pemain."));
		}
		return p;
	}

	private static ServerPlayer find(String name) {
		MinecraftServer server = LumoraMod.server();
		if (server == null) {
			return null;
		}
		for (ServerPlayer p : server.getPlayerList().getPlayers()) {
			if (Util.name(p).equalsIgnoreCase(name)) {
				return p;
			}
		}
		return null;
	}

	public static void register(CommandDispatcher<CommandSourceStack> d) {
		// spawn
		d.register(Commands.literal("spawn").requires(perm("lumora.spawn")).executes(c -> spawn(c.getSource())));
		d.register(Commands.literal("setspawn").requires(admin()).executes(c -> setSpawn(c.getSource())));

		// home
		d.register(Commands.literal("sethome").requires(perm("lumora.home"))
				.executes(c -> setHome(c.getSource(), "home"))
				.then(Commands.argument("name", StringArgumentType.word()).suggests(HOMES)
						.executes(c -> setHome(c.getSource(), StringArgumentType.getString(c, "name")))));
		d.register(Commands.literal("home").requires(perm("lumora.home"))
				.executes(c -> home(c.getSource(), null))
				.then(Commands.argument("name", StringArgumentType.word()).suggests(HOMES)
						.executes(c -> home(c.getSource(), StringArgumentType.getString(c, "name")))));
		d.register(Commands.literal("delhome").requires(perm("lumora.home"))
				.then(Commands.argument("name", StringArgumentType.word()).suggests(HOMES)
						.executes(c -> delHome(c.getSource(), StringArgumentType.getString(c, "name")))));
		d.register(Commands.literal("homes").requires(perm("lumora.home")).executes(c -> homes(c.getSource())));

		// warp
		d.register(Commands.literal("warp").requires(perm("lumora.warp"))
				.executes(c -> warps(c.getSource()))
				.then(Commands.argument("name", StringArgumentType.word()).suggests(WARPS)
						.executes(c -> warp(c.getSource(), StringArgumentType.getString(c, "name")))));
		d.register(Commands.literal("warps").requires(perm("lumora.warp")).executes(c -> warps(c.getSource())));
		d.register(Commands.literal("setwarp").requires(admin())
				.then(Commands.argument("name", StringArgumentType.word())
						.executes(c -> setWarp(c.getSource(), StringArgumentType.getString(c, "name")))));
		d.register(Commands.literal("delwarp").requires(admin())
				.then(Commands.argument("name", StringArgumentType.word()).suggests(WARPS)
						.executes(c -> delWarp(c.getSource(), StringArgumentType.getString(c, "name")))));

		// back
		d.register(Commands.literal("back").requires(perm("lumora.back")).executes(c -> back(c.getSource())));

		// tpa
		d.register(Commands.literal("tpa").requires(perm("lumora.tpa"))
				.then(Commands.argument("player", StringArgumentType.word()).suggests(PLAYERS)
						.executes(c -> tpa(c, false))));
		d.register(Commands.literal("tpahere").requires(perm("lumora.tpa"))
				.then(Commands.argument("player", StringArgumentType.word()).suggests(PLAYERS)
						.executes(c -> tpa(c, true))));
		d.register(Commands.literal("tpaccept").requires(perm("lumora.tpa")).executes(c -> tpAccept(c.getSource())));
		d.register(Commands.literal("tpdeny").requires(perm("lumora.tpa")).executes(c -> tpDeny(c.getSource())));
	}

	// ------------------------------------------------------------------ spawn

	private static int spawn(CommandSourceStack s) {
		ServerPlayer p = player(s);
		if (p == null) return 0;
		Loc sp = data().spawn;
		if (sp == null) {
			Util.tell(p, "&cSpawn belum diatur. Admin: &f/setspawn");
			return 0;
		}
		Teleports.go(p, sp);
		Util.tell(p, "&aTeleport ke spawn.");
		return 1;
	}

	private static int setSpawn(CommandSourceStack s) {
		ServerPlayer p = player(s);
		if (p == null) return 0;
		data().spawn = Teleports.here(p);
		data().save();
		Util.tell(p, "&aSpawn diatur di posisimu sekarang.");
		return 1;
	}

	// ------------------------------------------------------------------ home

	private static int setHome(CommandSourceStack s, String rawName) {
		ServerPlayer p = player(s);
		if (p == null) return 0;
		String name = rawName.toLowerCase();
		Map<String, Loc> homes = data().homesForEdit(p.getUUID());
		int max = LumoraMod.cfg().maxHomes;
		if (!homes.containsKey(name) && homes.size() >= max && !Permissions.check(p, "lumora.home.unlimited", 2)) {
			Util.tell(p, "&cBatas home tercapai (&f" + max + "&c). Hapus dulu dengan &f/delhome&c.");
			return 0;
		}
		homes.put(name, Teleports.here(p));
		data().save();
		Util.tell(p, "&aHome &f" + name + " &adisimpan.");
		return 1;
	}

	private static int home(CommandSourceStack s, String rawName) {
		ServerPlayer p = player(s);
		if (p == null) return 0;
		Map<String, Loc> homes = data().homesOf(p.getUUID());
		if (homes.isEmpty()) {
			Util.tell(p, "&cKamu belum punya home. Pakai &f/sethome&c.");
			return 0;
		}
		String name;
		if (rawName != null) {
			name = rawName.toLowerCase();
		} else if (homes.containsKey("home")) {
			name = "home";
		} else if (homes.size() == 1) {
			name = homes.keySet().iterator().next();
		} else {
			Util.tell(p, "&eHome kamu: &f" + String.join(", ", homes.keySet()));
			return 1;
		}
		Loc loc = homes.get(name);
		if (loc == null) {
			Util.tell(p, "&cHome &f" + name + " &ctidak ada. Daftar: &f" + String.join(", ", homes.keySet()));
			return 0;
		}
		Teleports.go(p, loc);
		Util.tell(p, "&aTeleport ke home &f" + name);
		return 1;
	}

	private static int delHome(CommandSourceStack s, String rawName) {
		ServerPlayer p = player(s);
		if (p == null) return 0;
		String name = rawName.toLowerCase();
		if (data().homesForEdit(p.getUUID()).remove(name) == null) {
			Util.tell(p, "&cHome &f" + name + " &ctidak ada.");
			return 0;
		}
		data().save();
		Util.tell(p, "&aHome &f" + name + " &adihapus.");
		return 1;
	}

	private static int homes(CommandSourceStack s) {
		ServerPlayer p = player(s);
		if (p == null) return 0;
		Map<String, Loc> homes = data().homesOf(p.getUUID());
		Util.tell(p, homes.isEmpty() ? "&cKamu belum punya home."
				: "&eHome (" + homes.size() + "/" + LumoraMod.cfg().maxHomes + "): &f" + String.join(", ", homes.keySet()));
		return 1;
	}

	// ------------------------------------------------------------------ warp

	private static int warps(CommandSourceStack s) {
		ServerPlayer p = player(s);
		if (p == null) return 0;
		Util.tell(p, data().warps.isEmpty() ? "&cBelum ada warp."
				: "&eWarp: &f" + String.join(", ", data().warps.keySet()));
		return 1;
	}

	private static int warp(CommandSourceStack s, String rawName) {
		ServerPlayer p = player(s);
		if (p == null) return 0;
		String name = rawName.toLowerCase();
		Loc loc = data().warps.get(name);
		if (loc == null) {
			Util.tell(p, "&cWarp &f" + name + " &ctidak ada.");
			return 0;
		}
		Teleports.go(p, loc);
		Util.tell(p, "&aTeleport ke warp &f" + name);
		return 1;
	}

	private static int setWarp(CommandSourceStack s, String rawName) {
		ServerPlayer p = player(s);
		if (p == null) return 0;
		String name = rawName.toLowerCase();
		data().warps.put(name, Teleports.here(p));
		data().save();
		Util.tell(p, "&aWarp &f" + name + " &adisimpan.");
		return 1;
	}

	private static int delWarp(CommandSourceStack s, String rawName) {
		ServerPlayer p = player(s);
		if (p == null) return 0;
		String name = rawName.toLowerCase();
		if (data().warps.remove(name) == null) {
			Util.tell(p, "&cWarp &f" + name + " &ctidak ada.");
			return 0;
		}
		data().save();
		Util.tell(p, "&aWarp &f" + name + " &adihapus.");
		return 1;
	}

	// ------------------------------------------------------------------ back

	private static int back(CommandSourceStack s) {
		ServerPlayer p = player(s);
		if (p == null) return 0;
		Loc loc = Teleports.backOf(p);
		if (loc == null) {
			Util.tell(p, "&cTidak ada lokasi sebelumnya.");
			return 0;
		}
		Teleports.go(p, loc); // posisi sekarang jadi lokasi /back berikutnya
		Util.tell(p, "&aKembali ke lokasi sebelumnya.");
		return 1;
	}

	// ------------------------------------------------------------------ tpa

	private static int tpa(CommandContext<CommandSourceStack> c, boolean here) {
		ServerPlayer p = player(c.getSource());
		if (p == null) return 0;
		ServerPlayer target = find(StringArgumentType.getString(c, "player"));
		if (target == null) {
			Util.tell(p, "&cPemain tidak ditemukan / offline.");
			return 0;
		}
		if (target.getUUID().equals(p.getUUID())) {
			Util.tell(p, "&cTidak bisa ke diri sendiri.");
			return 0;
		}
		long expires = System.currentTimeMillis() + LumoraMod.cfg().tpaTimeoutSeconds * 1000L;
		TPA.put(target.getUUID(), new TpaRequest(p.getUUID(), here, expires));
		Util.tell(p, "&aPermintaan dikirim ke &f" + Util.name(target));
		Util.tell(target, "&f" + Util.name(p) + (here
				? " &ameminta kamu teleport ke dia."
				: " &ameminta teleport ke kamu.") + " &7/tpaccept &8atau &7/tpdeny");
		return 1;
	}

	private static TpaRequest takeRequest(ServerPlayer p) {
		TpaRequest r = TPA.remove(p.getUUID());
		if (r == null) {
			Util.tell(p, "&cTidak ada permintaan teleport.");
			return null;
		}
		if (System.currentTimeMillis() > r.expiresAt()) {
			Util.tell(p, "&cPermintaan sudah kedaluwarsa.");
			return null;
		}
		return r;
	}

	private static int tpAccept(CommandSourceStack s) {
		ServerPlayer p = player(s);
		if (p == null) return 0;
		TpaRequest r = takeRequest(p);
		if (r == null) return 0;
		MinecraftServer server = LumoraMod.server();
		ServerPlayer from = server == null ? null : server.getPlayerList().getPlayer(r.from());
		if (from == null) {
			Util.tell(p, "&cPengirim sudah offline.");
			return 0;
		}
		if (r.here()) {
			Teleports.goToPlayer(p, from);
		} else {
			Teleports.goToPlayer(from, p);
		}
		Util.tell(p, "&aPermintaan diterima.");
		Util.tell(from, "&f" + Util.name(p) + " &amenerima permintaan teleport.");
		return 1;
	}

	private static int tpDeny(CommandSourceStack s) {
		ServerPlayer p = player(s);
		if (p == null) return 0;
		TpaRequest r = takeRequest(p);
		if (r == null) return 0;
		MinecraftServer server = LumoraMod.server();
		ServerPlayer from = server == null ? null : server.getPlayerList().getPlayer(r.from());
		Util.tell(p, "&cPermintaan ditolak.");
		if (from != null) {
			Util.tell(from, "&f" + Util.name(p) + " &cmenolak permintaan teleport.");
		}
		return 1;
	}
}
