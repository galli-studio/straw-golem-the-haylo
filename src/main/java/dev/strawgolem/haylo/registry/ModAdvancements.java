package dev.strawgolem.haylo.registry;

import dev.strawgolem.haylo.StrawGolemHayloMod;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class ModAdvancements {
	public static final Identifier ROOT =
			Identifier.fromNamespaceAndPath(StrawGolemHayloMod.MOD_ID, "root");
	public static final Identifier HEART_OF_METAL =
			Identifier.fromNamespaceAndPath(StrawGolemHayloMod.MOD_ID, "heart_of_metal");
	public static final Identifier STRAWNG_GOLEM =
			Identifier.fromNamespaceAndPath(StrawGolemHayloMod.MOD_ID, "strawng_golem");

	private ModAdvancements() {
	}

	public static void award(ServerPlayer player, Identifier advancementId) {
		var server = player.level().getServer();
		if (server == null) {
			return;
		}
		AdvancementHolder holder = server.getAdvancements().get(advancementId);
		if (holder != null) {
			player.getAdvancements().award(holder, "triggered");
		}
	}

	public static void awardNearby(ServerLevel level, Vec3 center, double radius, Identifier advancementId) {
		AABB box = AABB.ofSize(center, radius * 2.0, radius * 2.0, radius * 2.0);
		for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, box)) {
			award(player, advancementId);
		}
	}
}
