package dev.strawgolem.haylo;

import dev.strawgolem.haylo.config.ModConfig;
import dev.strawgolem.haylo.entity.ai.GolemWorkCoordinator;
import dev.strawgolem.haylo.menu.ModMenus;
import dev.strawgolem.haylo.network.ModNetworking;
import dev.strawgolem.haylo.registry.GolemCompatRegistry;
import dev.strawgolem.haylo.registry.ModEntities;
import dev.strawgolem.haylo.registry.ModItems;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class StrawGolemHayloMod implements ModInitializer {
	public static final String MOD_ID = "strawgolem_haylo";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		ModConfig.load();
		ModEntities.initialize();
		ModItems.initialize();
		ModMenus.initialize();
		ModNetworking.initialize();

		ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
			GolemWorkCoordinator.clearAll();
			GolemCompatRegistry.clearCaches();
		});
		ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((server, resourceManager, success) ->
				GolemCompatRegistry.clearCaches()
		);

		LOGGER.info("Initialized Straw Golem: The Haylo ({})", MOD_ID);
	}
}
