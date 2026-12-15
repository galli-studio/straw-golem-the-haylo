package dev.strawgolem.haylo.client;

import dev.strawgolem.haylo.StrawGolemHayloMod;
import dev.strawgolem.haylo.client.model.StrawGolemModel;
import dev.strawgolem.haylo.client.model.StrawngGolemModel;
import dev.strawgolem.haylo.client.renderer.StrawGolemRenderer;
import dev.strawgolem.haylo.client.screen.StrawGolemScreen;
import dev.strawgolem.haylo.entity.HayloTier;
import dev.strawgolem.haylo.entity.StrawGolemEntity;
import dev.strawgolem.haylo.item.HayloItem;
import dev.strawgolem.haylo.menu.ModMenus;
import dev.strawgolem.haylo.network.GolemSyncPayload;
import dev.strawgolem.haylo.registry.GolemCompatRegistry;
import dev.strawgolem.haylo.registry.ModEntities;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.minecraft.ChatFormatting;
//? if >=26.4 {
/*import dev.strawgolem.haylo.menu.StrawGolemMenu;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;*/
//?}
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;

public class StrawGolemHayloClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		ModelLayerRegistry.registerModelLayer(StrawGolemModel.LAYER_LOCATION, StrawGolemModel::createBodyLayer);
		ModelLayerRegistry.registerModelLayer(StrawngGolemModel.LAYER_LOCATION, StrawngGolemModel::createBodyLayer);
		//? if >=26.4 {
		/*EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, ModEntities.STRAW_GOLEM, StrawGolemRenderer::new);
		Registry.register(
				BuiltInClientRegistries.MENU_SCREEN,
				BuiltInRegistries.MENU.getKey(ModMenus.STRAW_GOLEM_MENU),
				(MenuScreens.ScreenConstructor<StrawGolemMenu, StrawGolemScreen>) StrawGolemScreen::new
		);*/
		//?} else {
		EntityRenderers.register(ModEntities.STRAW_GOLEM, StrawGolemRenderer::new);
		MenuScreens.register(ModMenus.STRAW_GOLEM_MENU, StrawGolemScreen::new);
		//?}

		// Clean, non-deprecated Fabric client tooltip registration for all 3 Haylo tiers
		ItemTooltipCallback.EVENT.register((stack, context, flag, lines) -> {
			if (stack.getItem() instanceof HayloItem hayloItem) {
				HayloTier tier = hayloItem.getTier();
				int blessingPct = Math.round(tier.harvestBlessingChance() * 100.0F);
				int hungerReductionPct = Math.round((1.0F - tier.hungerDrainMultiplier()) * 100.0F);

				lines.add(Component.translatable("tooltip.strawgolem_haylo.haylo.blessing", blessingPct)
						.withStyle(ChatFormatting.GOLD));
				lines.add(Component.translatable("tooltip.strawgolem_haylo.haylo.hunger", hungerReductionPct)
						.withStyle(ChatFormatting.GREEN));
				if (tier.rainProtected()) {
					lines.add(Component.translatable("tooltip.strawgolem_haylo.haylo.rain")
							.withStyle(ChatFormatting.AQUA));
				}
				if (tier.glowing()) {
					lines.add(Component.translatable("tooltip.strawgolem_haylo.haylo.glow")
							.withStyle(ChatFormatting.YELLOW));
				}
			}
		});

		ClientPlayNetworking.registerGlobalReceiver(GolemSyncPayload.TYPE, (payload, context) ->
				context.client().execute(() -> {
					if (context.client().level == null) {
						return;
					}
					Entity entity = context.client().level.getEntity(payload.entityId());
					if (entity instanceof StrawGolemEntity golem) {
						golem.applySyncPayload(payload);
					}
				})
		);

		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> GolemCompatRegistry.clearCaches());

		StrawGolemHayloMod.LOGGER.info("Initialized Straw Golem: The Haylo client");
	}
}
