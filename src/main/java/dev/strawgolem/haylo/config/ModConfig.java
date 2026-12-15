package dev.strawgolem.haylo.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.InstanceCreator;
import dev.strawgolem.haylo.StrawGolemHayloMod;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

public final class ModConfig {
	// Explicit InstanceCreator guarantees Gson always initializes missing keys from defaults
	// when upgrading older config files, even if UnsafeAllocator would otherwise zero-fill fields.
	private static final Gson GSON = new GsonBuilder()
			.registerTypeAdapter(ModConfig.class, (InstanceCreator<ModConfig>) type -> new ModConfig())
			.setPrettyPrinting()
			.create();
	private static final Path CONFIG_PATH =
			FabricLoader.getInstance().getConfigDir().resolve(StrawGolemHayloMod.MOD_ID + ".json");

	private static ModConfig instance = new ModConfig();

	// Farming & Home range
	public int workRadiusHorizontal = 16;
	public int workRadiusVertical = 3;
	public int strollRadiusFromHome = 12;
	public int homeReturnDistance = 22;
	public int harvestBatchSize = 10;
	public int harvestDurationTicks = 10;
	public boolean plantEmptyFarmland = false;
	public boolean respectMobGriefing = true;

	// Survival & 8-wheat hunger balancing
	public float golemBaseMaxHealth = 12.0F;
	public boolean hungerEnabled = true;
	public float baseTicksPerHunger = 1780.0F;
	public boolean animalNibblingEnabled = true;
	public boolean rainShiverEnabled = true;

	// Equipment, Power Mode, Multiplayer & Personality
	public float hayloBlessingMultiplier = 1.0F;
	public boolean powerModeEnabled = true;
	public int powerModeDurationSeconds = 45;
	public float powerModeHealthBonus = 18.0F;
	public float powerModeAttackBonus = 12.0F;
	public boolean idlePersonalityEnabled = true;
	public boolean restrictMenuToOwner = false;

	private ModConfig() {
	}

	public static ModConfig get() {
		return instance;
	}

	public static void load() {
		if (Files.exists(CONFIG_PATH)) {
			try {
				String raw = Files.readString(CONFIG_PATH);
				ModConfig loaded = GSON.fromJson(raw, ModConfig.class);
				if (loaded != null) {
					loaded.sanitize();
					instance = loaded;
					String normalized = GSON.toJson(instance);
					if (!raw.trim().equals(normalized.trim())) {
						save();
					}
				} else {
					StrawGolemHayloMod.LOGGER.warn("Config {} is empty, using defaults without overwriting.", CONFIG_PATH);
					instance = new ModConfig();
				}
			} catch (Exception e) {
				StrawGolemHayloMod.LOGGER.warn(
						"Failed to parse config {} ({}). Using defaults in memory without overwriting the file.",
						CONFIG_PATH,
						e.getMessage()
				);
				instance = new ModConfig();
			}
		} else {
			instance = new ModConfig();
			save();
		}
	}

	public static void save() {
		try {
			Files.createDirectories(CONFIG_PATH.getParent());
			try (Writer writer = Files.newBufferedWriter(CONFIG_PATH)) {
				GSON.toJson(instance, writer);
			}
		} catch (IOException e) {
			StrawGolemHayloMod.LOGGER.warn("Failed to write config {}: {}", CONFIG_PATH, e.getMessage());
		}
	}

	private void sanitize() {
		this.workRadiusHorizontal = Math.clamp(this.workRadiusHorizontal, 4, 32);
		this.workRadiusVertical = Math.clamp(this.workRadiusVertical, 1, 8);
		this.strollRadiusFromHome = Math.clamp(this.strollRadiusFromHome, 4, this.workRadiusHorizontal);
		this.homeReturnDistance = Math.clamp(this.homeReturnDistance, this.workRadiusHorizontal + 4, 48);
		this.harvestBatchSize = Math.clamp(this.harvestBatchSize, 1, 64);
		this.harvestDurationTicks = Math.clamp(this.harvestDurationTicks, 2, 60);
		this.golemBaseMaxHealth = Math.clamp(this.golemBaseMaxHealth, 4.0F, 100.0F);
		this.baseTicksPerHunger = Math.clamp(this.baseTicksPerHunger, 200.0F, 24000.0F);
		this.hayloBlessingMultiplier = Math.clamp(this.hayloBlessingMultiplier, 0.0F, 5.0F);
		this.powerModeDurationSeconds = Math.clamp(this.powerModeDurationSeconds, 10, 300);
		this.powerModeHealthBonus = Math.clamp(this.powerModeHealthBonus, 0.0F, 88.0F);
		this.powerModeAttackBonus = Math.clamp(this.powerModeAttackBonus, 0.0F, 40.0F);
	}
}
