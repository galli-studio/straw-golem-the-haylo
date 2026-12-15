package dev.strawgolem.haylo.menu;

import dev.strawgolem.haylo.StrawGolemHayloMod;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuType;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.MenuType;

public final class ModMenus {
	public static final MenuType<StrawGolemMenu> STRAW_GOLEM_MENU = Registry.register(
			BuiltInRegistries.MENU,
			Identifier.fromNamespaceAndPath(StrawGolemHayloMod.MOD_ID, "straw_golem"),
			new ExtendedMenuType<>(StrawGolemMenu::new, ByteBufCodecs.VAR_INT)
	);

	private ModMenus() {
	}

	public static void initialize() {
		// Triggers static registration
	}
}
