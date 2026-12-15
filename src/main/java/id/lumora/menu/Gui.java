package id.lumora.menu;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;

import com.mojang.authlib.GameProfile;

import id.lumora.util.Fmt;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.component.ResolvableProfile;

/** Pembuat item untuk menu. */
public final class Gui {
	private Gui() {
	}

	public static ItemStack icon(Item item, String name, String... lore) {
		ItemStack stack = new ItemStack(item);
		stack.set(DataComponents.CUSTOM_NAME, Fmt.item(name));
		if (lore.length > 0) {
			List<Component> lines = new ArrayList<>();
			for (String l : lore) {
				lines.add(Fmt.item(l));
			}
			stack.set(DataComponents.LORE, new ItemLore(lines));
		}
		return stack;
	}

	public static ItemStack filler() {
		ItemStack stack = new ItemStack(Items.GRAY_STAINED_GLASS_PANE);
		stack.set(DataComponents.CUSTOM_NAME, Component.literal(" "));
		return stack;
	}

	public static void fillEmpty(SimpleContainer c) {
		for (int i = 0; i < c.getContainerSize(); i++) {
			if (c.getItem(i).isEmpty()) {
				c.setItem(i, filler());
			}
		}
	}

	public static ItemStack head(ServerPlayer target, String name, String... lore) {
		ItemStack stack = icon(Items.PLAYER_HEAD, name, lore);
		applySkin(stack, target);
		return stack;
	}

	/** Pasang skin kepala. Pakai refleksi berdasarkan tipe supaya tahan perubahan API; gagal = kepala polos. */
	private static void applySkin(ItemStack stack, ServerPlayer target) {
		try {
			GameProfile gp = target.getGameProfile();
			for (Method m : ResolvableProfile.class.getMethods()) {
				if (Modifier.isStatic(m.getModifiers()) && m.getParameterCount() == 1
						&& m.getParameterTypes()[0] == GameProfile.class
						&& ResolvableProfile.class.isAssignableFrom(m.getReturnType())) {
					stack.set(DataComponents.PROFILE, (ResolvableProfile) m.invoke(null, gp));
					return;
				}
			}
			for (Constructor<?> c : ResolvableProfile.class.getConstructors()) {
				if (c.getParameterCount() == 1 && c.getParameterTypes()[0] == GameProfile.class) {
					stack.set(DataComponents.PROFILE, (ResolvableProfile) c.newInstance(gp));
					return;
				}
			}
		} catch (Throwable ignored) {
			// kepala polos
		}
	}
}
