package dev.strawgolem.haylo.registry;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.NetherWartBlock;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Dynamically discovers Vanilla and installed-mod crops and storage containers.
 * Results are cached after first discovery so opening Golem UIs or checking blocks in AI ticks
 * never re-scans the block registry.
 */
public final class GolemCompatRegistry {
	public record FilterEntry(Identifier blockId, Block block, ItemStack icon, Component label, boolean modded) {
	}

	private static final List<Block> CORE_VANILLA_CROPS = List.of(
			Blocks.WHEAT,
			Blocks.CARROTS,
			Blocks.POTATOES,
			Blocks.BEETROOTS,
			Blocks.NETHER_WART,
			Blocks.PUMPKIN,
			Blocks.MELON
	);

	private static final List<Block> CORE_VANILLA_CONTAINERS = List.of(
			Blocks.CHEST,
			Blocks.TRAPPED_CHEST,
			Blocks.BARREL,
			Blocks.HOPPER
	);

	private static final String[] MOD_CONTAINER_KEYWORDS = {
			"chest", "barrel", "crate", "hopper", "drawer", "cabinet",
			"pantry", "storage", "basket", "sack", "bin", "depot", "vault", "chute", "shulker"
	};

	private static volatile List<FilterEntry> cachedCrops;
	private static volatile List<FilterEntry> cachedContainers;
	private static volatile Set<Block> cachedKnownCrops;
	private static volatile Set<Block> cachedDiscoveredContainers;

	private GolemCompatRegistry() {
	}

	/**
	 * Clears cached tag-based crop and container discovery results (called on /reload or server disconnect).
	 */
	public static void clearCaches() {
		cachedCrops = null;
		cachedContainers = null;
		cachedKnownCrops = null;
		cachedDiscoveredContainers = null;
	}

	public static List<FilterEntry> discoverCrops() {
		List<FilterEntry> cached = cachedCrops;
		if (cached != null) {
			return cached;
		}
		Set<Block> ordered = new LinkedHashSet<>(CORE_VANILLA_CROPS);

		List<Block> modded = new ArrayList<>();
		for (Block block : BuiltInRegistries.BLOCK) {
			if (ordered.contains(block)) {
				continue;
			}
			Identifier id = BuiltInRegistries.BLOCK.getKey(block);
			boolean isTagCrop = block.defaultBlockState().is(ModTags.HARVESTABLE_CROPS);
			boolean isStandardCrop = block instanceof CropBlock || block instanceof NetherWartBlock;
			if (isTagCrop || (!id.getNamespace().equals("minecraft") && isStandardCrop)) {
				modded.add(block);
			}
		}
		modded.sort(Comparator.comparing(b -> BuiltInRegistries.BLOCK.getKey(b).toString()));
		ordered.addAll(modded);

		List<FilterEntry> result = new ArrayList<>(ordered.size());
		for (Block block : ordered) {
			Identifier id = BuiltInRegistries.BLOCK.getKey(block);
			result.add(new FilterEntry(
					id,
					block,
					iconForCrop(block),
					block.getName(),
					!id.getNamespace().equals("minecraft")
			));
		}
		List<FilterEntry> immutable = List.copyOf(result);
		cachedCrops = immutable;
		return immutable;
	}

	public static List<FilterEntry> discoverContainers() {
		List<FilterEntry> cached = cachedContainers;
		if (cached != null) {
			return cached;
		}
		Set<Block> ordered = new LinkedHashSet<>(CORE_VANILLA_CONTAINERS);

		List<Block> modded = new ArrayList<>();
		for (Block block : BuiltInRegistries.BLOCK) {
			if (ordered.contains(block)) {
				continue;
			}
			Identifier id = BuiltInRegistries.BLOCK.getKey(block);
			boolean inTag = block.defaultBlockState().is(ModTags.ALLOWED_CONTAINERS);
			boolean looksLikeModContainer = !id.getNamespace().equals("minecraft")
					&& block instanceof EntityBlock
					&& matchesContainerKeyword(id.getPath());
			if (inTag || looksLikeModContainer) {
				modded.add(block);
			}
		}
		modded.sort(Comparator.comparing(b -> BuiltInRegistries.BLOCK.getKey(b).toString()));
		ordered.addAll(modded);

		List<FilterEntry> result = new ArrayList<>(ordered.size());
		for (Block block : ordered) {
			Identifier id = BuiltInRegistries.BLOCK.getKey(block);
			Item item = block.asItem();
			ItemStack icon = item != Items.AIR ? new ItemStack(item) : new ItemStack(Items.CHEST);
			result.add(new FilterEntry(
					id,
					block,
					icon,
					block.getName(),
					!id.getNamespace().equals("minecraft")
			));
		}
		List<FilterEntry> immutable = List.copyOf(result);
		cachedContainers = immutable;
		return immutable;
	}

	/**
	 * O(1) identity check whether a block is a known harvestable crop (matching the UI crop filter list).
	 * Excludes decorative Vanilla CropBlocks like Torchflower unless explicitly added via the crop tag.
	 */
	public static boolean isKnownCrop(Block block) {
		Set<Block> known = cachedKnownCrops;
		if (known == null) {
			Set<Block> set = Collections.newSetFromMap(new IdentityHashMap<>());
			for (FilterEntry entry : discoverCrops()) {
				set.add(entry.block());
			}
			cachedKnownCrops = set;
			known = set;
		}
		return known.contains(block);
	}

	/**
	 * O(1) identity check whether a block is an eligible storage container (matching the UI storage filter list).
	 * Prevents golems from depositing crops into arbitrary modded machines, furnaces, or graves.
	 */
	public static boolean isDiscoveredContainer(Block block) {
		Set<Block> containers = cachedDiscoveredContainers;
		if (containers == null) {
			Set<Block> set = Collections.newSetFromMap(new IdentityHashMap<>());
			for (FilterEntry entry : discoverContainers()) {
				set.add(entry.block());
			}
			cachedDiscoveredContainers = set;
			containers = set;
		}
		return containers.contains(block);
	}

	private static boolean matchesContainerKeyword(String path) {
		String lower = path.toLowerCase(Locale.ROOT);
		for (String keyword : MOD_CONTAINER_KEYWORDS) {
			if (lower.contains(keyword)) {
				return true;
			}
		}
		return false;
	}

	private static ItemStack iconForCrop(Block block) {
		if (block == Blocks.WHEAT) {
			return new ItemStack(Items.WHEAT);
		}
		if (block == Blocks.CARROTS) {
			return new ItemStack(Items.CARROT);
		}
		if (block == Blocks.POTATOES) {
			return new ItemStack(Items.POTATO);
		}
		if (block == Blocks.BEETROOTS) {
			return new ItemStack(Items.BEETROOT);
		}
		if (block == Blocks.NETHER_WART) {
			return new ItemStack(Items.NETHER_WART);
		}
		Item item = block.asItem();
		if (item != Items.AIR) {
			return new ItemStack(item);
		}
		return new ItemStack(Items.WHEAT_SEEDS);
	}
}
