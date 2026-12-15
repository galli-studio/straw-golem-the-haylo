package dev.strawgolem.haylo.registry;

import dev.strawgolem.haylo.StrawGolemHayloMod;
import dev.strawgolem.haylo.entity.StrawGolemEntity;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

public final class ModEntities {
	public static final ResourceKey<EntityType<?>> STRAW_GOLEM_KEY = ResourceKey.create(
			Registries.ENTITY_TYPE,
			Identifier.fromNamespaceAndPath(StrawGolemHayloMod.MOD_ID, "straw_golem")
	);

	public static final EntityType<StrawGolemEntity> STRAW_GOLEM = Registry.register(
			BuiltInRegistries.ENTITY_TYPE,
			STRAW_GOLEM_KEY,
			EntityType.Builder.of(StrawGolemEntity::new, MobCategory.MISC)
					.sized(0.6F, 0.95F)
					.eyeHeight(0.75F)
					.clientTrackingRange(8)
					.build(STRAW_GOLEM_KEY)
	);

	private ModEntities() {
	}

	public static void initialize() {
		FabricDefaultAttributeRegistry.register(STRAW_GOLEM, StrawGolemEntity.createAttributes());
	}
}
