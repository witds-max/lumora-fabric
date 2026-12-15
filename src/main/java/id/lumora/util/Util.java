package id.lumora.util;

import id.lumora.LumoraMod;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

public final class Util {
	private Util() {
	}

	public static String name(ServerPlayer p) {
		return p.getName().getString();
	}

	/** Kirim pesan berawalan prefix server ke pemain. */
	public static void tell(ServerPlayer p, String text) {
		p.sendSystemMessage(Fmt.component(LumoraMod.cfg().fill(LumoraMod.cfg().prefix) + text));
	}

	/** @return true jika sekarang aktif */
	public static boolean toggleNightVision(ServerPlayer p) {
		if (p.hasEffect(MobEffects.NIGHT_VISION)) {
			p.removeEffect(MobEffects.NIGHT_VISION);
			return false;
		}
		p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, -1, 0, false, false));
		return true;
	}
}
