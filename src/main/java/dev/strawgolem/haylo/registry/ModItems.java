package dev.strawgolem.haylo.registry;

import dev.strawgolem.haylo.StrawGolemHayloMod;
import dev.strawgolem.haylo.entity.HayloTier;
import dev.strawgolem.haylo.item.HayloItem;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SpawnEggItem;

import java.util.function.Function;

public final class ModItems {
	public static final Item STRAW_HAYLO = register(
			"straw_haylo",
			props -> new HayloItem(HayloTier.STRAW, props.stacksTo(16))
	);

	public static final Item GOLDEN_HAYLO = register(
			"golden_haylo",
			props -> new HayloItem(HayloTier.GOLDEN, props.stacksTo(16).rarity(Rarity.UNCOMMON))
	);

	public static final Item RADIANT_HAYLO = register(
			"radiant_haylo",
			props -> new HayloItem(HayloTier.RADIANT, props.stacksTo(16).rarity(Rarity.RARE))
	);

	public static final Item STRAW_GOLEM_SPAWN_EGG = register(
			"straw_golem_spawn_egg",
			//? if >=26.4 {
			/*props -> new SpawnEggItem(props.spawns(ModEntities.STRAW_GOLEM))*/
			//?} else {
			props -> new SpawnEggItem(props.spawnEgg(ModEntities.STRAW_GOLEM))
			//?}
	);

	private ModItems() {
	}

	private static Item register(String name, Function<Item.Properties, Item> factory) {
		ResourceKey<Item> key = ResourceKey.create(
				Registries.ITEM,
				Identifier.fromNamespaceAndPath(StrawGolemHayloMod.MOD_ID, name)
		);
		Item.Properties properties = new Item.Properties().setId(key);
		return Registry.register(BuiltInRegistries.ITEM, key, factory.apply(properties));
	}

	public static void initialize() {
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(output -> {
			output.accept(STRAW_HAYLO);
			output.accept(GOLDEN_HAYLO);
			output.accept(RADIANT_HAYLO);
		});
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.SPAWN_EGGS).register(output ->
				output.accept(STRAW_GOLEM_SPAWN_EGG)
		);
	}
}
