package id.lumora;

import id.lumora.util.Fmt;
import id.lumora.util.Util;
import me.lucko.fabric.api.permissions.v0.Permissions;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/** Format chat dengan prefix rank. Pesan dikirim ulang oleh server (tidak bertanda tangan). */
public final class ChatFormat {
	private ChatFormat() {
	}

	public static void send(ServerPlayer p, String text) {
		MinecraftServer server = LumoraMod.server();
		if (server == null) {
			return;
		}
		LumoraConfig cfg = LumoraMod.cfg();
		String fmt = cfg.fill(cfg.chatFormat)
				.replace("{rank}", Ranks.of(p).display)
				.replace("{player}", Util.name(p));

		String before = fmt;
		String after = "";
		int i = fmt.indexOf("{message}");
		if (i >= 0) {
			before = fmt.substring(0, i);
			after = fmt.substring(i + "{message}".length());
		}

		MutableComponent root = Fmt.component(before);
		if (Permissions.check(p, "lumora.chat.color", false)) {
			root.append(Fmt.component(cfg.chatMessageColor + text));
		} else {
			root.append(Fmt.plain(cfg.chatMessageColor, text));
		}
		if (!after.isEmpty()) {
			root.append(Fmt.component(after));
		}
		server.getPlayerList().broadcastSystemMessage((Component) root, false);
	}
}
