package id.lumora.mixin;

import java.util.function.Function;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import id.lumora.LumoraMod;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;

/** Menyembunyikan pesan join/leave vanilla (diganti pesan kustom Lumora). */
@Mixin(PlayerList.class)
public abstract class PlayerListMixin {
	@Inject(method = "broadcastSystemMessage(Lnet/minecraft/network/chat/Component;Ljava/util/function/Function;Z)V",
			at = @At("HEAD"), cancellable = true, require = 0)
	private void lumora$hideVanillaJoinQuit(Component message, Function<ServerPlayer, Component> filter, boolean overlay, CallbackInfo ci) {
		if (!LumoraMod.suppressVanillaJoinQuit()) {
			return;
		}
		if (message.getContents() instanceof TranslatableContents tc) {
			String key = tc.getKey();
			if (key.startsWith("multiplayer.player.joined") || key.equals("multiplayer.player.left")) {
				ci.cancel();
			}
		}
	}
}
