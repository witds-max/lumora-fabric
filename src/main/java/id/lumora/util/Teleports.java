package id.lumora.util;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import id.lumora.Loc;
import net.minecraft.server.level.ServerPlayer;

/** Teleport lewat command vanilla (/execute + /tp) supaya tahan perubahan API. */
public final class Teleports {
	private static final Map<UUID, Loc> BACK = new HashMap<>();

	private Teleports() {
	}

	public static Loc here(ServerPlayer p) {
		return new Loc(p.level().dimension().identifier().toString(),
				p.getX(), p.getY(), p.getZ(), p.getYRot(), p.getXRot());
	}

	public static Loc backOf(ServerPlayer p) {
		return BACK.get(p.getUUID());
	}

	public static void forget(ServerPlayer p) {
		BACK.remove(p.getUUID());
	}

	/** Teleport ke titik; posisi lama disimpan untuk /back. */
	public static void go(ServerPlayer p, Loc to, boolean rememberBack) {
		if (rememberBack) {
			BACK.put(p.getUUID(), here(p));
		}
		Console.run(String.format(Locale.ROOT, "execute as %s in %s run tp @s %.3f %.3f %.3f %.2f %.2f",
				p.getUUID(), to.dim, to.x, to.y, to.z, to.yaw, to.pitch));
	}

	public static void go(ServerPlayer p, Loc to) {
		go(p, to, true);
	}

	public static void goToPlayer(ServerPlayer p, ServerPlayer target) {
		BACK.put(p.getUUID(), here(p));
		Console.run("tp " + p.getUUID() + " " + target.getUUID());
	}
}
