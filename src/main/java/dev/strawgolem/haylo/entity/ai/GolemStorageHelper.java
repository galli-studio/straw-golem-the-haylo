package dev.strawgolem.haylo.entity.ai;

import dev.strawgolem.haylo.entity.GolemFoodType;
import dev.strawgolem.haylo.entity.StrawGolemEntity;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.Set;

/**
 * High-efficiency Fabric Transfer API storage lookup helper.
 * Scans only loaded chunk BlockEntity maps (instead of iterating ~9,800 air/terrain blocks)
 * and resolves ItemStorage.SIDED at most once per candidate container.
 */
public final class GolemStorageHelper {
	private static final Direction[] QUERY_SIDES = {
			null, Direction.UP, Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST, Direction.DOWN
	};
	private static final GolemFoodType[] GOLDEN_FIRST_ORDER = {
			GolemFoodType.GOLDEN_APPLE, GolemFoodType.APPLE, GolemFoodType.WHEAT
	};
	private static final GolemFoodType[] NORMAL_FOOD_ORDER = {
			GolemFoodType.WHEAT, GolemFoodType.APPLE, GolemFoodType.GOLDEN_APPLE
	};

	private GolemStorageHelper() {
	}

	@Nullable
	public static Storage<ItemVariant> findStorage(Level level, BlockPos pos) {
		for (Direction side : QUERY_SIDES) {
			Storage<ItemVariant> storage = ItemStorage.SIDED.find(level, pos, side);
			if (storage != null) {
				return storage;
			}
		}
		return null;
	}

	public static boolean isEligibleContainer(StrawGolemEntity golem, Level level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		if (state.isAir() || !golem.isContainerAllowed(state.getBlock())) {
			return false;
		}
		Storage<ItemVariant> storage = findStorage(level, pos);
		return storage != null && (storage.supportsInsertion() || storage.supportsExtraction());
	}

	private static boolean canAcceptAnyCarriedItem(StrawGolemEntity golem, Storage<ItemVariant> storage) {
		if (!storage.supportsInsertion()) {
			return false;
		}
		try (Transaction tx = Transaction.openOuter()) {
			for (int i = 0; i < golem.getCarrySlotCount(); i++) {
				ItemStack stack = golem.getCarryStack(i);
				if (!stack.isEmpty()) {
					long simulated = storage.insert(ItemVariant.of(stack), stack.getCount(), tx);
					if (simulated > 0) {
						return true;
					}
				}
			}
		}
		return false;
	}

	public static int depositCarriedItems(StrawGolemEntity golem, Level level, BlockPos pos) {
		Storage<ItemVariant> storage = findStorage(level, pos);
		if (storage == null || !storage.supportsInsertion()) {
			return 0;
		}
		int slotCount = golem.getCarrySlotCount();
		int[] insertedPerSlot = new int[slotCount];
		int totalInserted = 0;
		try (Transaction tx = Transaction.openOuter()) {
			for (int i = 0; i < slotCount; i++) {
				ItemStack stack = golem.getCarryStack(i);
				if (stack.isEmpty()) {
					continue;
				}
				long inserted = storage.insert(ItemVariant.of(stack), stack.getCount(), tx);
				if (inserted > 0) {
					insertedPerSlot[i] = (int) inserted;
					totalInserted += (int) inserted;
				}
			}
			if (totalInserted > 0) {
				tx.commit();
			}
		}
		if (totalInserted > 0) {
			for (int i = 0; i < slotCount; i++) {
				int inserted = insertedPerSlot[i];
				if (inserted > 0) {
					ItemStack stack = golem.getCarryStack(i);
					stack.shrink(inserted);
					if (stack.isEmpty()) {
						golem.setCarryStack(i, ItemStack.EMPTY);
					}
				}
			}
			golem.syncCarriedItemVisual();
		}
		return totalInserted;
	}

	@Nullable
	private static GolemFoodType findAvailableFood(
			StrawGolemEntity golem,
			Storage<ItemVariant> storage,
			boolean preferGoldenApple
	) {
		if (!storage.supportsExtraction()) {
			return null;
		}
		boolean goldenAllowedFreely = preferGoldenApple || golem.isGoldenAppleOnlyDiet();
		GolemFoodType[] order = goldenAllowedFreely ? GOLDEN_FIRST_ORDER : NORMAL_FOOD_ORDER;

		try (Transaction tx = Transaction.openOuter()) {
			for (GolemFoodType food : order) {
				if (!golem.isFoodAllowed(food)) {
					continue;
				}
				if (food == GolemFoodType.GOLDEN_APPLE && !goldenAllowedFreely && golem.getHunger() > 4) {
					continue;
				}
				long extracted = storage.extract(ItemVariant.of(food.item()), 1, tx);
				if (extracted >= 1) {
					return food;
				}
			}
		}
		return null;
	}

	@Nullable
	public static GolemFoodType extractFood(StrawGolemEntity golem, Level level, BlockPos pos, boolean preferGoldenApple) {
		Storage<ItemVariant> storage = findStorage(level, pos);
		if (storage == null || !storage.supportsExtraction()) {
			return null;
		}
		boolean goldenAllowedFreely = preferGoldenApple || golem.isGoldenAppleOnlyDiet();
		GolemFoodType[] order = goldenAllowedFreely ? GOLDEN_FIRST_ORDER : NORMAL_FOOD_ORDER;

		try (Transaction tx = Transaction.openOuter()) {
			for (GolemFoodType food : order) {
				if (!golem.isFoodAllowed(food)) {
					continue;
				}
				if (food == GolemFoodType.GOLDEN_APPLE && !goldenAllowedFreely && golem.getHunger() > 4) {
					continue;
				}
				long extracted = storage.extract(ItemVariant.of(food.item()), 1, tx);
				if (extracted >= 1) {
					tx.commit();
					return food;
				}
			}
		}
		return null;
	}

	public static boolean isAllowedPlantableSeed(StrawGolemEntity golem, ItemStack stack) {
		if (stack.isEmpty() || !(stack.getItem() instanceof BlockItem blockItem)) {
			return false;
		}
		Block block = blockItem.getBlock();
		return (block instanceof CropBlock || block instanceof NetherWartBlock) && golem.isCropAllowed(block);
	}

	private static boolean hasAllowedSeed(StrawGolemEntity golem, Storage<ItemVariant> storage) {
		if (!storage.supportsExtraction()) {
			return false;
		}
		for (StorageView<ItemVariant> view : storage) {
			if (view.isResourceBlank() || view.getAmount() <= 0) {
				continue;
			}
			ItemVariant variant = view.getResource();
			if (variant.getItem() instanceof BlockItem blockItem) {
				Block block = blockItem.getBlock();
				if ((block instanceof CropBlock || block instanceof NetherWartBlock) && golem.isCropAllowed(block)) {
					return true;
				}
			}
		}
		return false;
	}

	public static ItemStack extractAllowedSeeds(StrawGolemEntity golem, Level level, BlockPos pos, int maxAmount) {
		Storage<ItemVariant> storage = findStorage(level, pos);
		if (storage == null || !storage.supportsExtraction()) {
			return ItemStack.EMPTY;
		}
		try (Transaction tx = Transaction.openOuter()) {
			for (StorageView<ItemVariant> view : storage) {
				if (view.isResourceBlank() || view.getAmount() <= 0) {
					continue;
				}
				ItemVariant variant = view.getResource();
				if (variant.getItem() instanceof BlockItem blockItem) {
					Block block = blockItem.getBlock();
					if ((block instanceof CropBlock || block instanceof NetherWartBlock) && golem.isCropAllowed(block)) {
						long extracted = storage.extract(variant, maxAmount, tx);
						if (extracted > 0) {
							tx.commit();
							return variant.toStack((int) extracted);
						}
					}
				}
			}
		}
		return ItemStack.EMPTY;
	}

	@Nullable
	public static BlockPos findNearestContainerWithSeed(
			StrawGolemEntity golem,
			int horizontalRadius,
			int verticalRadius,
			Set<BlockPos> ignored
	) {
		Level level = golem.level();
		BlockPos searchCenter = golem.getHomePos() != null ? golem.getHomePos() : golem.blockPosition();
		BlockPos golemPos = golem.blockPosition();
		int ox = searchCenter.getX();
		int oy = searchCenter.getY();
		int oz = searchCenter.getZ();
		int gx = golemPos.getX();
		int gy = golemPos.getY();
		int gz = golemPos.getZ();

		int minChunkX = SectionPos.blockToSectionCoord(ox - horizontalRadius);
		int maxChunkX = SectionPos.blockToSectionCoord(ox + horizontalRadius);
		int minChunkZ = SectionPos.blockToSectionCoord(oz - horizontalRadius);
		int maxChunkZ = SectionPos.blockToSectionCoord(oz + horizontalRadius);

		BlockPos best = null;
		int bestDistSq = Integer.MAX_VALUE;

		for (int cx = minChunkX; cx <= maxChunkX; cx++) {
			for (int cz = minChunkZ; cz <= maxChunkZ; cz++) {
				LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
				if (chunk == null) {
					continue;
				}
				Map<BlockPos, BlockEntity> blockEntities = chunk.getBlockEntities();
				if (blockEntities.isEmpty()) {
					continue;
				}
				for (Map.Entry<BlockPos, BlockEntity> entry : blockEntities.entrySet()) {
					BlockPos pos = entry.getKey();
					if (Math.abs(pos.getX() - ox) > horizontalRadius
							|| Math.abs(pos.getY() - oy) > verticalRadius
							|| Math.abs(pos.getZ() - oz) > horizontalRadius) {
						continue;
					}
					int dx = pos.getX() - gx;
					int dy = pos.getY() - gy;
					int dz = pos.getZ() - gz;
					int distSq = dx * dx + dy * dy + dz * dz;
					if (distSq >= bestDistSq) {
						continue;
					}
					if (!ignored.isEmpty() && ignored.contains(pos)) {
						continue;
					}
					BlockEntity be = entry.getValue();
					if (be.isRemoved()) {
						continue;
					}
					BlockState state = be.getBlockState();
					if (state.isAir() || !golem.isContainerAllowed(state.getBlock())) {
						continue;
					}
					Storage<ItemVariant> storage = findStorage(level, pos);
					if (storage != null && hasAllowedSeed(golem, storage)) {
						best = pos.immutable();
						bestDistSq = distSq;
					}
				}
			}
		}
		return best;
	}

	@Nullable
	public static BlockPos findNearestContainerForDeposit(
			StrawGolemEntity golem,
			int horizontalRadius,
			int verticalRadius,
			Set<BlockPos> ignored
	) {
		BlockPos home = golem.getHomePos();
		if (home != null) {
			if (home.distSqr(golem.blockPosition()) > 64.0 * 64.0) {
				return null;
			}
			return scanChunkBlockEntities(golem, home, horizontalRadius, verticalRadius, ignored, false, false);
		}
		return scanChunkBlockEntities(golem, golem.blockPosition(), horizontalRadius, verticalRadius, ignored, false, false);
	}

	@Nullable
	public static BlockPos findNearestContainerWithFood(
			StrawGolemEntity golem,
			int horizontalRadius,
			int verticalRadius,
			boolean preferGoldenApple,
			Set<BlockPos> ignored
	) {
		BlockPos home = golem.getHomePos();
		if (home != null) {
			if (home.distSqr(golem.blockPosition()) > 64.0 * 64.0) {
				return null;
			}
			return scanChunkBlockEntities(golem, home, horizontalRadius, verticalRadius, ignored, true, preferGoldenApple);
		}
		return scanChunkBlockEntities(golem, golem.blockPosition(), horizontalRadius, verticalRadius, ignored, true, preferGoldenApple);
	}

	/**
	 * Scans ONLY the BlockEntity maps of loaded overlapping chunks around searchCenter - typically ~10-30 entries
	 * total instead of ~9,800 block positions - and queries ItemStorage.SIDED at most once per container.
	 */
	@Nullable
	private static BlockPos scanChunkBlockEntities(
			StrawGolemEntity golem,
			BlockPos searchCenter,
			int horizontalRadius,
			int verticalRadius,
			Set<BlockPos> ignored,
			boolean forFood,
			boolean preferGoldenApple
	) {
		Level level = golem.level();
		int cxOrigin = searchCenter.getX();
		int cyOrigin = searchCenter.getY();
		int czOrigin = searchCenter.getZ();

		BlockPos golemPos = golem.blockPosition();
		int gx = golemPos.getX();
		int gy = golemPos.getY();
		int gz = golemPos.getZ();

		int minChunkX = SectionPos.blockToSectionCoord(cxOrigin - horizontalRadius);
		int maxChunkX = SectionPos.blockToSectionCoord(cxOrigin + horizontalRadius);
		int minChunkZ = SectionPos.blockToSectionCoord(czOrigin - horizontalRadius);
		int maxChunkZ = SectionPos.blockToSectionCoord(czOrigin + horizontalRadius);

		BlockPos best = null;
		int bestDistSq = Integer.MAX_VALUE;

		for (int cx = minChunkX; cx <= maxChunkX; cx++) {
			for (int cz = minChunkZ; cz <= maxChunkZ; cz++) {
				LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
				if (chunk == null) {
					continue;
				}
				Map<BlockPos, BlockEntity> blockEntities = chunk.getBlockEntities();
				if (blockEntities.isEmpty()) {
					continue;
				}
				for (Map.Entry<BlockPos, BlockEntity> entry : blockEntities.entrySet()) {
					BlockPos pos = entry.getKey();
					if (Math.abs(pos.getX() - cxOrigin) > horizontalRadius
							|| Math.abs(pos.getY() - cyOrigin) > verticalRadius
							|| Math.abs(pos.getZ() - czOrigin) > horizontalRadius) {
						continue;
					}
					int dx = pos.getX() - gx;
					int dy = pos.getY() - gy;
					int dz = pos.getZ() - gz;
					int distSq = dx * dx + dy * dy + dz * dz;
					if (distSq >= bestDistSq) {
						continue;
					}
					if (!ignored.isEmpty() && ignored.contains(pos)) {
						continue;
					}
					BlockEntity be = entry.getValue();
					if (be.isRemoved()) {
						continue;
					}
					BlockState state = be.getBlockState();
					if (state.isAir() || !golem.isContainerAllowed(state.getBlock())) {
						continue;
					}
					Storage<ItemVariant> storage = findStorage(level, pos);
					if (storage == null) {
						continue;
					}
					boolean matches = forFood
							? findAvailableFood(golem, storage, preferGoldenApple) != null
							: canAcceptAnyCarriedItem(golem, storage);
					if (matches) {
						best = pos.immutable();
						bestDistSq = distSq;
					}
				}
			}
		}
		return best;
	}
}
