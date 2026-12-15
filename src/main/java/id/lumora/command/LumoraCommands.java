package id.lumora.command;

import java.util.List;
import java.util.stream.Collectors;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.tree.LiteralCommandNode;

import id.lumora.LumoraConfig;
import id.lumora.LumoraMod;
import id.lumora.PlayerStore;
import id.lumora.menu.Menus;
import id.lumora.util.Fmt;
import id.lumora.util.Util;
import me.lucko.fabric.api.permissions.v0.Permissions;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.server.level.ServerPlayer;

public final class LumoraCommands {
	private static final int PER_PAGE = 15;

	private static final SuggestionProvider<CommandSourceStack> RANK_GROUPS = (ctx, b) -> SharedSuggestionProvider.suggest(
			LumoraMod.cfg().ranks.stream().map(r -> r.group).collect(Collectors.toList()), b);
	private static final SuggestionProvider<CommandSourceStack> KEY_CRATES = (ctx, b) -> SharedSuggestionProvider.suggest(
			LumoraMod.cfg().keys.stream().map(k -> k.crate).collect(Collectors.toList()), b);
	private static final SuggestionProvider<CommandSourceStack> RANK_FIELDS = (ctx, b) -> SharedSuggestionProvider.suggest(
			List.of("display", "weight", "op-only", "group"), b);
	private static final SuggestionProvider<CommandSourceStack> KEY_FIELDS = (ctx, b) -> SharedSuggestionProvider.suggest(
			List.of("display", "crate"), b);
	private static final SuggestionProvider<CommandSourceStack> DEFAULT_FIELDS = (ctx, b) -> SharedSuggestionProvider.suggest(
			List.of("display", "group"), b);

	private LumoraCommands() {
	}

	public static void register(CommandDispatcher<CommandSourceStack> d) {
		LiteralCommandNode<CommandSourceStack> tab = d.register(Commands.literal("bukatab")
				.executes(c -> openTab(c.getSource())));
		d.register(Commands.literal("pemain").redirect(tab));
		d.register(Commands.literal("players").redirect(tab));

		d.register(Commands.literal("bukulist")
				.requires(Permissions.require("lumora.staff", 2))
				.executes(c -> list(c.getSource(), 1))
				.then(Commands.argument("halaman", IntegerArgumentType.integer(1))
						.executes(c -> list(c.getSource(), IntegerArgumentType.getInteger(c, "halaman")))));

		d.register(Commands.literal("von")
				.requires(Permissions.require("lumora.nightvision", true))
				.executes(c -> nightVision(c.getSource())));

		EssentialsCommands.register(d);

		d.register(Commands.literal("lumora")
				.requires(Permissions.require("lumora.admin", 2))
				.executes(c -> help(c.getSource()))
				.then(Commands.literal("help").executes(c -> help(c.getSource())))
				.then(Commands.literal("reload").executes(c -> reload(c.getSource())))
				.then(rankTree())
				.then(keyTree()));
	}

	// ------------------------------------------------------------------ helpers

	private static void msg(CommandSourceStack s, String text) {
		LumoraConfig c = LumoraMod.cfg();
		s.sendSystemMessage(Fmt.component(c.fill(c.prefix) + text));
	}

	private static void save() {
		LumoraMod.cfg().save();
	}

	// ------------------------------------------------------------------ perintah pemain

	private static int openTab(CommandSourceStack s) {
		if (!LumoraMod.cfg().features.playerMenu) {
			msg(s, "&cFitur ini dimatikan.");
			return 0;
		}
		ServerPlayer p = s.getPlayer();
		if (p == null) {
			msg(s, "&cHanya bisa dipakai oleh pemain.");
			return 0;
		}
		Menus.openPlayers(p, 0);
		return 1;
	}

	private static int nightVision(CommandSourceStack s) {
		if (!LumoraMod.cfg().features.nightVision) {
			msg(s, "&cFitur ini dimatikan.");
			return 0;
		}
		ServerPlayer p = s.getPlayer();
		if (p == null) {
			msg(s, "&cHanya bisa dipakai oleh pemain.");
			return 0;
		}
		boolean on = Util.toggleNightVision(p);
		msg(s, on ? "&aNight vision &lAKTIF" : "&cNight vision &lMATI");
		return 1;
	}

	private static int list(CommandSourceStack s, int page) {
		if (!LumoraMod.cfg().features.playerList) {
			msg(s, "&cFitur ini dimatikan.");
			return 0;
		}
		List<PlayerStore.Entry> all = LumoraMod.players().all();
		int pages = Math.max(1, (all.size() + PER_PAGE - 1) / PER_PAGE);
		int pg = Math.min(page, pages);
		msg(s, "&e&lDaftar pemain &7(" + all.size() + ") halaman " + pg + "/" + pages);
		for (int i = (pg - 1) * PER_PAGE; i < Math.min(all.size(), pg * PER_PAGE); i++) {
			s.sendSystemMessage(Fmt.component("&7 " + (i + 1) + ". &f" + all.get(i).name));
		}
		if (pg < pages) {
			s.sendSystemMessage(Fmt.component("&7 Ketik &f/bukulist " + (pg + 1) + " &7untuk halaman berikutnya"));
		}
		return 1;
	}

	// ------------------------------------------------------------------ /lumora

	private static int help(CommandSourceStack s) {
		msg(s, "&e&lLumora &7v" + LumoraMod.version());
		String[] lines = {
				"/bukatab &7- menu pemain online",
				"/bukulist [halaman] &7- semua pemain yang pernah join",
				"/von &7- night vision",
				"/spawn /setspawn /home /sethome /delhome /homes &7- spawn & home",
				"/warp /warps /setwarp /delwarp &7- warp",
				"/back /tpa /tpahere /tpaccept /tpdeny &7- teleport",
				"/lumora reload",
				"/lumora rank list|add|edit|remove|default",
				"/lumora key list|add|edit|remove"
		};
		for (String l : lines) {
			s.sendSystemMessage(Fmt.component("&7 \u2022 &f" + l));
		}
		return 1;
	}

	private static int reload(CommandSourceStack s) {
		LumoraMod.reload();
		msg(s, "&aConfig dimuat ulang.");
		return 1;
	}

	// ------------------------------------------------------------------ rank

	private static LiteralArgumentBuilder<CommandSourceStack> rankTree() {
		return Commands.literal("rank")
				.then(Commands.literal("list").executes(c -> rankList(c.getSource())))
				.then(Commands.literal("add")
						.then(Commands.argument("group", StringArgumentType.word())
								.then(Commands.argument("weight", IntegerArgumentType.integer())
										.then(Commands.argument("op_only", BoolArgumentType.bool())
												.then(Commands.argument("display", StringArgumentType.greedyString())
														.executes(c -> rankAdd(c)))))))
				.then(Commands.literal("remove")
						.then(Commands.argument("group", StringArgumentType.word()).suggests(RANK_GROUPS)
								.executes(c -> rankRemove(c))))
				.then(Commands.literal("edit")
						.then(Commands.argument("group", StringArgumentType.word()).suggests(RANK_GROUPS)
								.then(Commands.argument("field", StringArgumentType.word()).suggests(RANK_FIELDS)
										.then(Commands.argument("value", StringArgumentType.greedyString())
												.executes(c -> rankEdit(c))))))
				.then(Commands.literal("default")
						.then(Commands.argument("field", StringArgumentType.word()).suggests(DEFAULT_FIELDS)
								.then(Commands.argument("value", StringArgumentType.greedyString())
										.executes(c -> rankDefault(c)))));
	}

	private static LumoraConfig.Rank findRank(String group) {
		for (LumoraConfig.Rank r : LumoraMod.cfg().ranks) {
			if (r.group.equalsIgnoreCase(group)) {
				return r;
			}
		}
		return null;
	}

	private static int rankList(CommandSourceStack s) {
		LumoraConfig cfg = LumoraMod.cfg();
		msg(s, "&e&lDaftar rank");
		for (LumoraConfig.Rank r : cfg.ranks) {
			s.sendSystemMessage(Fmt.component("&7 \u2022 &f" + r.group + " &7| " + r.display + " &7| bobot " + r.weight
					+ (r.opOnly ? " &c| op-only" : "")));
		}
		s.sendSystemMessage(Fmt.component("&7 \u2022 &fdefault: " + cfg.defaultGroup + " &7| " + cfg.defaultDisplay));
		return 1;
	}

	private static int rankAdd(CommandContext<CommandSourceStack> c) {
		String group = StringArgumentType.getString(c, "group");
		if (findRank(group) != null) {
			msg(c.getSource(), "&cRank &f" + group + " &csudah ada.");
			return 0;
		}
		LumoraMod.cfg().ranks.add(new LumoraConfig.Rank(group, StringArgumentType.getString(c, "display"),
				IntegerArgumentType.getInteger(c, "weight"), BoolArgumentType.getBool(c, "op_only")));
		save();
		msg(c.getSource(), "&aRank &f" + group + " &aditambahkan.");
		return 1;
	}

	private static int rankRemove(CommandContext<CommandSourceStack> c) {
		String group = StringArgumentType.getString(c, "group");
		LumoraConfig.Rank r = findRank(group);
		if (r == null) {
			msg(c.getSource(), "&cRank tidak ditemukan.");
			return 0;
		}
		LumoraMod.cfg().ranks.remove(r);
		save();
		msg(c.getSource(), "&aRank &f" + group + " &adihapus.");
		return 1;
	}

	private static int rankEdit(CommandContext<CommandSourceStack> c) {
		LumoraConfig.Rank r = findRank(StringArgumentType.getString(c, "group"));
		if (r == null) {
			msg(c.getSource(), "&cRank tidak ditemukan.");
			return 0;
		}
		String field = StringArgumentType.getString(c, "field").toLowerCase();
		String value = StringArgumentType.getString(c, "value");
		try {
			switch (field) {
				case "display" -> r.display = value;
				case "group" -> r.group = value.trim();
				case "weight" -> r.weight = Integer.parseInt(value.trim());
				case "op-only", "op_only" -> r.opOnly = Boolean.parseBoolean(value.trim());
				default -> {
					msg(c.getSource(), "&cField harus: display, weight, op-only, group");
					return 0;
				}
			}
		} catch (NumberFormatException e) {
			msg(c.getSource(), "&cNilai harus angka.");
			return 0;
		}
		save();
		msg(c.getSource(), "&aRank diperbarui.");
		return 1;
	}

	private static int rankDefault(CommandContext<CommandSourceStack> c) {
		String field = StringArgumentType.getString(c, "field").toLowerCase();
		String value = StringArgumentType.getString(c, "value");
		LumoraConfig cfg = LumoraMod.cfg();
		switch (field) {
			case "display" -> cfg.defaultDisplay = value;
			case "group" -> cfg.defaultGroup = value.trim();
			default -> {
				msg(c.getSource(), "&cField harus: display atau group");
				return 0;
			}
		}
		save();
		msg(c.getSource(), "&aRank bawaan diperbarui.");
		return 1;
	}

	// ------------------------------------------------------------------ key

	private static LiteralArgumentBuilder<CommandSourceStack> keyTree() {
		return Commands.literal("key")
				.then(Commands.literal("list").executes(c -> keyList(c.getSource())))
				.then(Commands.literal("add")
						.then(Commands.argument("crate", StringArgumentType.word())
								.executes(c -> keyAdd(c, ""))
								.then(Commands.argument("display", StringArgumentType.greedyString())
										.executes(c -> keyAdd(c, StringArgumentType.getString(c, "display"))))))
				.then(Commands.literal("remove")
						.then(Commands.argument("crate", StringArgumentType.word()).suggests(KEY_CRATES)
								.executes(c -> keyRemove(c))))
				.then(Commands.literal("edit")
						.then(Commands.argument("crate", StringArgumentType.word()).suggests(KEY_CRATES)
								.then(Commands.argument("field", StringArgumentType.word()).suggests(KEY_FIELDS)
										.then(Commands.argument("value", StringArgumentType.greedyString())
												.executes(c -> keyEdit(c))))));
	}

	private static LumoraConfig.Key findKey(String crate) {
		for (LumoraConfig.Key k : LumoraMod.cfg().keys) {
			if (k.crate.equalsIgnoreCase(crate)) {
				return k;
			}
		}
		return null;
	}

	private static int keyList(CommandSourceStack s) {
		msg(s, "&e&lDaftar key");
		for (LumoraConfig.Key k : LumoraMod.cfg().keys) {
			s.sendSystemMessage(Fmt.component("&7 \u2022 &f" + k.crate + " &7| " + k.display));
		}
		return 1;
	}

	private static int keyAdd(CommandContext<CommandSourceStack> c, String display) {
		String crate = StringArgumentType.getString(c, "crate");
		if (findKey(crate) != null) {
			msg(c.getSource(), "&cKey &f" + crate + " &csudah ada.");
			return 0;
		}
		LumoraMod.cfg().keys.add(new LumoraConfig.Key(crate, display));
		save();
		msg(c.getSource(), "&aKey &f" + crate + " &aditambahkan.");
		return 1;
	}

	private static int keyRemove(CommandContext<CommandSourceStack> c) {
		LumoraConfig.Key k = findKey(StringArgumentType.getString(c, "crate"));
		if (k == null) {
			msg(c.getSource(), "&cKey tidak ditemukan.");
			return 0;
		}
		LumoraMod.cfg().keys.remove(k);
		save();
		msg(c.getSource(), "&aKey dihapus.");
		return 1;
	}

	private static int keyEdit(CommandContext<CommandSourceStack> c) {
		LumoraConfig.Key k = findKey(StringArgumentType.getString(c, "crate"));
		if (k == null) {
			msg(c.getSource(), "&cKey tidak ditemukan.");
			return 0;
		}
		String field = StringArgumentType.getString(c, "field").toLowerCase();
		String value = StringArgumentType.getString(c, "value");
		switch (field) {
			case "display" -> k.display = value;
			case "crate" -> k.crate = value.trim();
			default -> {
				msg(c.getSource(), "&cField harus: display atau crate");
				return 0;
			}
		}
		save();
		msg(c.getSource(), "&aKey diperbarui.");
		return 1;
	}
}
