package id.lumora.menu;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

import id.lumora.LumoraConfig;
import id.lumora.LumoraMod;
import id.lumora.Ranks;
import id.lumora.util.Console;
import id.lumora.util.Fmt;
import id.lumora.util.Util;
import me.lucko.fabric.api.permissions.v0.Permissions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.Items;

public final class Menus {
	private static final int PAGE = 45;

	private Menus() {
	}

	private static LumoraConfig cfg() {
		return LumoraMod.cfg();
	}

	private static Component title(String t) {
		return Fmt.component(cfg().fill(cfg().menuTitleFormat).replace("{title}", t));
	}

	public static boolean isStaff(ServerPlayer p) {
		return Permissions.check(p, "lumora.staff", 2);
	}

	public static boolean isAdmin(ServerPlayer p) {
		return Permissions.check(p, "lumora.admin", 2);
	}

	private static boolean canBan(ServerPlayer p) {
		return Permissions.check(p, "lumora.ban", 3);
	}

	private static String fill(String cmd, ServerPlayer staff, ServerPlayer target) {
		return cmd.replace("{staff}", staff == null ? "" : Util.name(staff))
				.replace("{player}", Util.name(target))
				.replace("{uuid}", target.getUUID().toString());
	}

	// ------------------------------------------------------------------ daftar pemain

	public static void openPlayers(ServerPlayer viewer, int page) {
		MinecraftServer server = LumoraMod.server();
		if (server == null) {
			return;
		}
		List<ServerPlayer> online = new ArrayList<>(server.getPlayerList().getPlayers());
		online.sort(Comparator.comparingInt((ServerPlayer p) -> Ranks.of(p).weight).reversed()
				.thenComparing(p -> Util.name(p).toLowerCase()));

		int pages = Math.max(1, (online.size() + PAGE - 1) / PAGE);
		int pg = Math.min(Math.max(page, 0), pages - 1);
		boolean staff = isStaff(viewer);

		SimpleContainer c = new SimpleContainer(54);
		List<UUID> shown = new ArrayList<>();
		for (int i = 0; i < PAGE; i++) {
			int idx = pg * PAGE + i;
			if (idx >= online.size()) {
				break;
			}
			ServerPlayer t = online.get(idx);
			shown.add(t.getUUID());
			String rank = Ranks.of(t).display;
			c.setItem(i, staff
					? Gui.head(t, rank + " &f" + Util.name(t), "&7Klik untuk menu aksi")
					: Gui.head(t, rank + " &f" + Util.name(t)));
		}
		if (pg > 0) {
			c.setItem(45, Gui.icon(Items.ARROW, "&e&lSebelumnya"));
		}
		if (cfg().features.nightVision) {
			c.setItem(47, Gui.icon(Items.GOLDEN_CARROT, "&a&lNight Vision", "&7Klik untuk hidup/mati"));
		}
		c.setItem(49, Gui.icon(Items.BARRIER, "&c&lTutup", "&7Halaman " + (pg + 1) + "/" + pages));
		if (pg < pages - 1) {
			c.setItem(53, Gui.icon(Items.ARROW, "&e&lBerikutnya"));
		}
		Gui.fillEmpty(c);

		final int cur = pg;
		LumoraMenu.open(viewer, title("Pemain Online (" + online.size() + ")"), 6, c, (p, slot, btn) -> {
			if (slot < PAGE) {
				if (staff && slot < shown.size()) {
					ServerPlayer t = server.getPlayerList().getPlayer(shown.get(slot));
					if (t == null) {
						Util.tell(p, "&cPemain sudah offline.");
					} else {
						openActions(p, t);
					}
				}
			} else if (slot == 45 && cur > 0) {
				openPlayers(p, cur - 1);
			} else if (slot == 53 && cur < pages - 1) {
				openPlayers(p, cur + 1);
			} else if (slot == 47 && cfg().features.nightVision) {
				boolean on = Util.toggleNightVision(p);
				Util.tell(p, on ? "&aNight vision &lAKTIF" : "&cNight vision &lMATI");
			} else if (slot == 49) {
				p.closeContainer();
			}
		});
	}

	// ------------------------------------------------------------------ aksi player

	public static void openActions(ServerPlayer viewer, ServerPlayer target) {
		if (!isStaff(viewer)) {
			return;
		}
		LumoraConfig.MenuActions a = cfg().menuActions;
		SimpleContainer c = new SimpleContainer(27);
		c.setItem(4, Gui.head(target, Ranks.of(target).display + " &f" + Util.name(target)));
		if (a.teleport) c.setItem(10, Gui.icon(Items.ENDER_PEARL, "&b&lTeleport", "&7Teleport ke pemain ini"));
		if (a.seen) c.setItem(11, Gui.icon(Items.ENDER_EYE, "&e&lSeen", "&7Lihat info pemain"));
		if (a.inventory) c.setItem(12, Gui.icon(Items.CHEST, "&6&lInventory", "&7Lihat isi inventory (hanya lihat)"));
		if (a.spawn) c.setItem(13, Gui.icon(Items.COMPASS, "&a&lSpawn", "&7Kirim pemain ke spawn"));
		if (a.rank) c.setItem(14, Gui.icon(Items.NAME_TAG, "&d&lRank", "&7Ganti rank pemain"));
		if (a.giveKey && isAdmin(viewer)) c.setItem(15, Gui.icon(Items.TRIPWIRE_HOOK, "&6&lBeri Key", "&7Khusus OP/admin"));
		if (a.ban && canBan(viewer)) c.setItem(16, Gui.icon(Items.BARRIER, "&4&lBan", "&7Perlu konfirmasi"));
		c.setItem(22, Gui.icon(Items.ARROW, "&7Kembali"));
		Gui.fillEmpty(c);

		UUID id = target.getUUID();
		LumoraMenu.open(viewer, title("Aksi " + Util.name(target)), 3, c, (p, slot, btn) -> {
			MinecraftServer server = LumoraMod.server();
			ServerPlayer t = server == null ? null : server.getPlayerList().getPlayer(id);
			if (slot == 22) {
				openPlayers(p, 0);
				return;
			}
			if (t == null) {
				Util.tell(p, "&cPemain sudah offline.");
				p.closeContainer();
				return;
			}
			switch (slot) {
				case 10 -> {
					if (a.teleport) {
						Console.run(fill(cfg().teleportCommand, p, t));
						p.closeContainer();
					}
				}
				case 11 -> {
					if (a.seen) {
						seen(p, t);
						p.closeContainer();
					}
				}
				case 12 -> {
					if (a.inventory) openInventory(p, t);
				}
				case 13 -> {
					if (a.spawn) {
						Console.run(fill(cfg().spawnCommand, p, t));
						Util.tell(p, "&aMengirim &f" + Util.name(t) + " &ake spawn.");
						p.closeContainer();
					}
				}
				case 14 -> {
					if (a.rank) openRanks(p, t);
				}
				case 15 -> {
					if (a.giveKey && isAdmin(p)) openKeys(p, t);
				}
				case 16 -> {
					if (a.ban && canBan(p)) openBanConfirm(p, t);
				}
				default -> {
				}
			}
		});
	}

	private static void seen(ServerPlayer viewer, ServerPlayer t) {
		Util.tell(viewer, "&e&lInfo &f" + Util.name(t));
		viewer.sendSystemMessage(Fmt.component("&7 Rank: " + Ranks.of(t).display));
		viewer.sendSystemMessage(Fmt.component("&7 Posisi: &f" + t.getBlockX() + " " + t.getBlockY() + " " + t.getBlockZ()));
		viewer.sendSystemMessage(Fmt.component("&7 Nyawa: &f" + Math.round(t.getHealth()) + " &7Lapar: &f" + t.getFoodData().getFoodLevel()));
		viewer.sendSystemMessage(Fmt.component("&7 UUID: &f" + t.getUUID()));
	}

	// ------------------------------------------------------------------ inventory

	public static void openInventory(ServerPlayer viewer, ServerPlayer target) {
		SimpleContainer c = new SimpleContainer(54);
		int n = Math.min(target.getInventory().getContainerSize(), 45);
		for (int i = 0; i < n; i++) {
			c.setItem(i, target.getInventory().getItem(i).copy());
		}
		c.setItem(49, Gui.icon(Items.ARROW, "&7Kembali"));
		UUID id = target.getUUID();
		LumoraMenu.open(viewer, title("Inventory " + Util.name(target)), 6, c, (p, slot, btn) -> {
			if (slot == 49) {
				MinecraftServer server = LumoraMod.server();
				ServerPlayer t = server == null ? null : server.getPlayerList().getPlayer(id);
				if (t != null) openActions(p, t); else p.closeContainer();
			}
		});
	}

	// ------------------------------------------------------------------ rank

	public static void openRanks(ServerPlayer viewer, ServerPlayer target) {
		List<LumoraConfig.Rank> list = new ArrayList<>(cfg().ranks);
		list.sort(Comparator.comparingInt((LumoraConfig.Rank r) -> r.weight).reversed());
		list.add(new LumoraConfig.Rank(cfg().defaultGroup, cfg().defaultDisplay, 0, false));

		SimpleContainer c = new SimpleContainer(54);
		for (int i = 0; i < list.size() && i < PAGE; i++) {
			LumoraConfig.Rank r = list.get(i);
			c.setItem(i, Gui.icon(Items.NAME_TAG, r.display, "&7Grup: &f" + r.group,
					r.opOnly ? "&cHanya OP/admin" : "&7Klik untuk set rank"));
		}
		c.setItem(49, Gui.icon(Items.ARROW, "&7Kembali"));
		Gui.fillEmpty(c);

		UUID id = target.getUUID();
		LumoraMenu.open(viewer, title("Rank " + Util.name(target)), 6, c, (p, slot, btn) -> {
			MinecraftServer server = LumoraMod.server();
			ServerPlayer t = server == null ? null : server.getPlayerList().getPlayer(id);
			if (t == null) {
				p.closeContainer();
				return;
			}
			if (slot == 49) {
				openActions(p, t);
			} else if (slot < PAGE && slot < list.size()) {
				LumoraConfig.Rank r = list.get(slot);
				if (r.opOnly && !isAdmin(p)) {
					Util.tell(p, "&cRank ini hanya bisa diberikan oleh OP/admin.");
					return;
				}
				Console.run(fill(cfg().rankSetCommand, p, t).replace("{group}", r.group));
				Util.tell(p, "&aRank &f" + Util.name(t) + " &adiubah ke " + r.display);
				p.closeContainer();
			}
		});
	}

	// ------------------------------------------------------------------ key

	public static void openKeys(ServerPlayer viewer, ServerPlayer target) {
		List<LumoraConfig.Key> keys = cfg().keys;
		SimpleContainer c = new SimpleContainer(54);
		for (int i = 0; i < keys.size() && i < PAGE; i++) {
			LumoraConfig.Key k = keys.get(i);
			String disp = k.display == null || k.display.isBlank() ? k.crate : k.display;
			c.setItem(i, Gui.icon(Items.TRIPWIRE_HOOK, disp, "&7Crate: &f" + k.crate,
					"&aKlik kiri: &f1 key", "&aKlik kanan: &f5 key"));
		}
		c.setItem(49, Gui.icon(Items.ARROW, "&7Kembali"));
		Gui.fillEmpty(c);

		UUID id = target.getUUID();
		LumoraMenu.open(viewer, title("Beri Key " + Util.name(target)), 6, c, (p, slot, btn) -> {
			MinecraftServer server = LumoraMod.server();
			ServerPlayer t = server == null ? null : server.getPlayerList().getPlayer(id);
			if (t == null) {
				p.closeContainer();
				return;
			}
			if (slot == 49) {
				openActions(p, t);
			} else if (slot < PAGE && slot < keys.size() && isAdmin(p)) {
				LumoraConfig.Key k = keys.get(slot);
				int amount = btn == 1 ? 5 : 1;
				Console.run(fill(cfg().keyGiveCommand, p, t)
						.replace("{crate}", k.crate).replace("{amount}", String.valueOf(amount)));
				Util.tell(p, "&aMemberi &f" + amount + "x " + k.crate + " &ake &f" + Util.name(t));
			}
		});
	}

	// ------------------------------------------------------------------ ban

	public static void openBanConfirm(ServerPlayer viewer, ServerPlayer target) {
		SimpleContainer c = new SimpleContainer(27);
		c.setItem(4, Gui.head(target, "&f" + Util.name(target)));
		c.setItem(11, Gui.icon(Items.LIME_CONCRETE, "&a&lYA, BAN", "&7" + Util.name(target)));
		c.setItem(15, Gui.icon(Items.RED_CONCRETE, "&c&lBATAL"));
		Gui.fillEmpty(c);

		UUID id = target.getUUID();
		LumoraMenu.open(viewer, title("Ban " + Util.name(target) + "?"), 3, c, (p, slot, btn) -> {
			MinecraftServer server = LumoraMod.server();
			ServerPlayer t = server == null ? null : server.getPlayerList().getPlayer(id);
			if (slot == 11 && canBan(p) && t != null) {
				Console.run(fill(cfg().banCommand, p, t));
				p.closeContainer();
			} else if (slot == 15 || t == null) {
				if (t != null) openActions(p, t); else p.closeContainer();
			}
		});
	}
}
