package id.lumora;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import me.lucko.fabric.api.permissions.v0.Permissions;
import net.minecraft.server.level.ServerPlayer;

/** Menentukan rank pemain lewat node "group.<nama>" (LuckPerms). */
public final class Ranks {
	private Ranks() {
	}

	public static LumoraConfig.Rank of(ServerPlayer p) {
		LumoraConfig c = LumoraMod.cfg();
		List<LumoraConfig.Rank> sorted = new ArrayList<>(c.ranks);
		sorted.sort(Comparator.comparingInt((LumoraConfig.Rank r) -> r.weight).reversed());
		for (LumoraConfig.Rank r : sorted) {
			if (Permissions.check(p, "group." + r.group, false)) {
				return r;
			}
		}
		return new LumoraConfig.Rank(c.defaultGroup, c.defaultDisplay, 0, false);
	}
}
