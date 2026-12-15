package id.lumora.util;

import id.lumora.LumoraMod;
import net.minecraft.server.MinecraftServer;

/** Menjalankan command sebagai console (tanpa output ke log). */
public final class Console {
	private Console() {
	}

	public static void run(String command) {
		MinecraftServer server = LumoraMod.server();
		if (server == null || command == null || command.isBlank()) {
			return;
		}
		String cmd = command.startsWith("/") ? command.substring(1) : command;
		try {
			server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), cmd);
		} catch (Exception e) {
			LumoraMod.LOGGER.warn("Gagal menjalankan command '{}': {}", cmd, e.toString());
		}
	}
}
