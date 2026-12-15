package id.lumora;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import id.lumora.command.LumoraCommands;
import id.lumora.util.Fmt;
import id.lumora.util.Teleports;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.message.v1.ServerMessageEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

public final class LumoraMod implements ModInitializer {
	public static final String MOD_ID = "lumora";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	private static LumoraConfig config;
	private static PlayerStore players;
	private static DataStore data;
	private static MinecraftServer server;

	public static LumoraConfig cfg() {
		return config;
	}

	public static PlayerStore players() {
		return players;
	}

	public static DataStore data() {
		return data;
	}

	public static MinecraftServer server() {
		return server;
	}

	/** Dipakai mixin: true = pesan join/leave vanilla disembunyikan. */
	public static boolean suppressVanillaJoinQuit() {
		return config != null && config.features.joinQuitMessage;
	}

	public static String version() {
		return FabricLoader.getInstance().getModContainer(MOD_ID)
				.map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse("?");
	}

	public static void reload() {
		config = LumoraConfig.load();
		ClearLag.reset();
	}

	@Override
	public void onInitialize() {
		config = LumoraConfig.load();
		players = PlayerStore.load();
		data = DataStore.load();
		ClearLag.reset();

		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> LumoraCommands.register(dispatcher));

		ServerLifecycleEvents.SERVER_STARTING.register(s -> server = s);
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> server = null);

		ServerPlayConnectionEvents.JOIN.register((handler, sender, s) -> {
			ServerPlayer p = handler.getPlayer();
			String name = p.getName().getString();
			boolean isNew = players.record(p.getUUID().toString(), name);
			if (isNew && config.features.essentials && config.spawnOnFirstJoin && data.spawn != null) {
				Teleports.go(p, data.spawn, false);
			}
			if (config.features.joinQuitMessage && !config.joinMessage.isBlank()) {
				String text = config.fill(config.joinMessage).replace("{player}", name);
				s.getPlayerList().broadcastSystemMessage(Fmt.component(text), false);
			}
		});

		ServerPlayConnectionEvents.DISCONNECT.register((handler, s) -> {
			ServerPlayer p = handler.getPlayer();
			String name = p.getName().getString();
			players.record(p.getUUID().toString(), name);
			Teleports.forget(p);
			if (config.features.joinQuitMessage && !config.quitMessage.isBlank()) {
				String text = config.fill(config.quitMessage).replace("{player}", name);
				s.getPlayerList().broadcastSystemMessage(Fmt.component(text), false);
			}
		});

		ServerTickEvents.END_SERVER_TICK.register(ClearLag::tick);

		ServerMessageEvents.ALLOW_CHAT_MESSAGE.register((message, sender, params) -> {
			if (!config.features.chat) {
				return true;
			}
			ChatFormat.send(sender, message.signedContent());
			return false;
		});

		if (config.features.banner) {
			LOGGER.info("=== LUMORA v{} AKTIF (Fabric) ===", version());
		}
	}
}
