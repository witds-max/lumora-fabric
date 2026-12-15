package id.lumora;

import java.util.List;

import id.lumora.util.Console;
import id.lumora.util.Fmt;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;

/** Menghapus item di tanah secara berkala dengan hitung mundur. */
public final class ClearLag {
	private static int tickCounter = 0;
	private static int remaining = 600;

	private ClearLag() {
	}

	public static void reset() {
		tickCounter = 0;
		remaining = LumoraMod.cfg().clearlag.intervalSeconds;
	}

	public static void tick(MinecraftServer server) {
		if (++tickCounter < 20) {
			return;
		}
		tickCounter = 0;

		LumoraConfig cfg = LumoraMod.cfg();
		LumoraConfig.ClearLag c = cfg.clearlag;
		if (!c.enabled) {
			return;
		}
		if (c.skipWhenEmpty && server.getPlayerList().getPlayers().isEmpty()) {
			remaining = c.intervalSeconds;
			return;
		}

		remaining--;
		if (remaining <= 0) {
			int count = clear(server, c);
			announceDone(server, cfg, count);
			remaining = c.intervalSeconds;
			return;
		}

		if (c.chat.enabled && c.chatTimes.contains(remaining)) {
			String text = cfg.fill(c.chat.warn).replace("{time}", String.valueOf(remaining));
			server.getPlayerList().broadcastSystemMessage(Fmt.component(text), false);
		}
		if (c.title.enabled && c.titleTimes.contains(remaining)) {
			String t = remaining <= c.title.finalSeconds ? c.title.finalTitle : c.title.title;
			title(server, c, cfg.fill(t).replace("{time}", String.valueOf(remaining)), cfg.fill(c.title.subtitle));
		}
		if ((c.chat.enabled && c.chatTimes.contains(remaining)) || (c.title.enabled && c.titleTimes.contains(remaining))) {
			sound(server, c, c.sound.warn, c.sound.warnPitch);
		}
	}

	/** Hapus item; return jumlah item (jumlah tumpukan dijumlahkan). */
	public static int clear(MinecraftServer server, LumoraConfig.ClearLag c) {
		int count = 0;
		for (ServerLevel level : server.getAllLevels()) {
			String dim = level.dimension().identifier().toString();
			boolean skip = false;
			for (String ex : c.excludeWorlds) {
				if (!ex.isBlank() && dim.contains(ex)) {
					skip = true;
					break;
				}
			}
			if (skip) {
				continue;
			}
			List<? extends ItemEntity> items = level.getEntities(EntityType.ITEM, e -> true);
			for (ItemEntity item : items) {
				count += item.getItem().getCount();
				item.discard();
			}
		}
		return count;
	}

	private static void announceDone(MinecraftServer server, LumoraConfig cfg, int count) {
		LumoraConfig.ClearLag c = cfg.clearlag;
		if (c.chat.enabled) {
			String text = cfg.fill(c.chat.done).replace("{count}", String.valueOf(count));
			server.getPlayerList().broadcastSystemMessage(Fmt.component(text), false);
		}
		if (c.title.enabled && c.title.showDone) {
			title(server, c, cfg.fill(c.title.doneTitle), cfg.fill(c.title.doneSubtitle));
		}
		sound(server, c, c.sound.done, c.sound.donePitch);
	}

	private static void title(MinecraftServer server, LumoraConfig.ClearLag c, String title, String subtitle) {
		Console.run("title @a times " + c.title.fadeIn + " " + c.title.stay + " " + c.title.fadeOut);
		Console.run("title @a subtitle " + Fmt.json(subtitle));
		Console.run("title @a title " + Fmt.json(title));
	}

	private static void sound(MinecraftServer server, LumoraConfig.ClearLag c, String id, double pitch) {
		if (!c.sound.enabled || id == null || id.isBlank()) {
			return;
		}
		Console.run("execute as @a at @s run playsound " + id + " master @s ~ ~ ~ " + c.sound.volume + " " + pitch);
	}
}
