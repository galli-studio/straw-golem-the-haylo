package dev.strawgolem.haylo.registry;

import dev.strawgolem.haylo.StrawGolemHayloMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;

public final class ModTags {
	public static final TagKey<Block> HARVESTABLE_CROPS = TagKey.create(
			Registries.BLOCK,
			Identifier.fromNamespaceAndPath(StrawGolemHayloMod.MOD_ID, "harvestable_crops")
	);

	public static final TagKey<Block> ALLOWED_CONTAINERS = TagKey.create(
			Registries.BLOCK,
			Identifier.fromNamespaceAndPath(StrawGolemHayloMod.MOD_ID, "allowed_containers")
	);

	private ModTags() {
	}
}
