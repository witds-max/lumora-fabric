package id.lumora.menu;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;

/** Menu chest server-side: semua klik dibatalkan, lalu diteruskan ke handler. */
public final class LumoraMenu extends ChestMenu {
	@FunctionalInterface
	public interface Handler {
		void click(ServerPlayer player, int slot, int button);
	}

	private final Handler handler;
	private final int size;

	private LumoraMenu(MenuType<?> type, int id, Inventory inv, Container container, int rows, Handler handler) {
		super(type, id, inv, container, rows);
		this.handler = handler;
		this.size = rows * 9;
	}

	public static void open(ServerPlayer player, Component title, int rows, Container container, Handler handler) {
		MenuType<?> type = switch (rows) {
			case 1 -> MenuType.GENERIC_9x1;
			case 2 -> MenuType.GENERIC_9x2;
			case 3 -> MenuType.GENERIC_9x3;
			case 4 -> MenuType.GENERIC_9x4;
			case 5 -> MenuType.GENERIC_9x5;
			default -> MenuType.GENERIC_9x6;
		};
		int r = Math.min(Math.max(rows, 1), 6);
		player.openMenu(new SimpleMenuProvider((id, inv, p) -> new LumoraMenu(type, id, inv, container, r, handler), title));
	}

	@Override
	public void clicked(int slotId, int button, ClickType clickType, Player player) {
		if (slotId >= 0 && slotId < size && handler != null && player instanceof ServerPlayer sp) {
			handler.click(sp, slotId, button);
		}
		// Jangan panggil super: item tidak boleh dipindah. Sinkronkan ulang ke klien.
		this.sendAllDataToRemote();
	}

	@Override
	public ItemStack quickMoveStack(Player player, int index) {
		return ItemStack.EMPTY;
	}
}
