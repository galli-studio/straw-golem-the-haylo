package dev.strawgolem.haylo.network;

import dev.strawgolem.haylo.entity.GolemFoodType;
import dev.strawgolem.haylo.entity.StrawGolemEntity;
import dev.strawgolem.haylo.menu.StrawGolemMenu;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

public final class ModNetworking {
	private ModNetworking() {
	}

	public static void initialize() {
		PayloadTypeRegistry.serverboundPlay().register(GolemTogglePayload.TYPE, GolemTogglePayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(GolemSyncPayload.TYPE, GolemSyncPayload.CODEC);

		ServerPlayNetworking.registerGlobalReceiver(GolemTogglePayload.TYPE, (payload, context) -> {
			ServerPlayer player = context.player();
			context.server().execute(() -> handleToggle(player, payload));
		});
	}

	public static void sendSync(ServerPlayer player, StrawGolemEntity golem) {
		ServerPlayNetworking.send(player, GolemSyncPayload.fromEntity(golem));
	}

	private static void handleToggle(ServerPlayer player, GolemTogglePayload payload) {
		// Security check: only accept toggles for a golem whose menu the player actually has open!
		if (!(player.containerMenu instanceof StrawGolemMenu openMenu)
				|| openMenu.getEntityId() != payload.entityId()) {
			return;
		}
		Entity entity = player.level().getEntity(payload.entityId());
		if (!(entity instanceof StrawGolemEntity golem) || !golem.isAlive() || !golem.canPlayerAccessMenu(player)) {
			return;
		}
		if (player.distanceToSqr(golem) > 64.0) {
			return;
		}

		switch (payload.category()) {
			case GolemTogglePayload.CATEGORY_FOOD -> {
				GolemFoodType food = switch (payload.key()) {
					case "wheat" -> GolemFoodType.WHEAT;
					case "apple" -> GolemFoodType.APPLE;
					case "golden_apple" -> GolemFoodType.GOLDEN_APPLE;
					default -> null;
				};
				if (food != null) {
					golem.setFoodAllowed(food, !golem.isFoodAllowed(food));
				}
			}
			case GolemTogglePayload.CATEGORY_CONTAINER -> {
				Identifier id = Identifier.tryParse(payload.key());
				if (id != null && BuiltInRegistries.BLOCK.containsKey(id)) {
					golem.toggleDisabledContainer(id);
				}
			}
			case GolemTogglePayload.CATEGORY_CROP -> {
				Identifier id = Identifier.tryParse(payload.key());
				if (id != null && BuiltInRegistries.BLOCK.containsKey(id)) {
					golem.toggleDisabledCrop(id);
				}
			}
			case GolemTogglePayload.CATEGORY_SET_HOME -> {
				golem.setHomePosWithFeedback(golem.blockPosition());
			}
			default -> {
				return;
			}
		}

		sendSync(player, golem);
	}
}
