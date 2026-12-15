package dev.strawgolem.haylo.entity.ai;

import dev.strawgolem.haylo.config.ModConfig;
import dev.strawgolem.haylo.entity.StrawGolemEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;

/**
 * Optional empty-farmland planting goal (disabled by default via config: plantEmptyFarmland = false).
 * When enabled, golems plant allowed crops onto nearby empty farmland / soul sand using seeds
 * they already carry or fetched in small batches from allowed containers.
 */
public class StrawGolemPlantGoal extends Goal {
	private static final double REACH_DIST_SQ = 2.2 * 2.2;
	private static final int IGNORE_CONTAINER_TICKS = 100;
	private static final int FAST_LOCAL_RADIUS = 8;

	private final StrawGolemEntity golem;
	private final GolemGoalUtil.ProgressiveLongIgnore ignoredSpots = new GolemGoalUtil.ProgressiveLongIgnore();
	private final Map<BlockPos, Long> ignoredContainers = new HashMap<>();

	@Nullable
	private BlockPos targetPlantPos;
	@Nullable
	private BlockPos seedContainerPos;
	@Nullable
	private Item plannedSeedItem;
	@Nullable
	private Block plannedCropBlock;

	private int searchCooldown = 0;
	private int stuckTicks = 0;

	public StrawGolemPlantGoal(StrawGolemEntity golem) {
		this.golem = golem;
		this.searchCooldown = 20 + golem.getRandom().nextInt(30);
		this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	@Override
	public boolean canUse() {
		if (!ModConfig.get().plantEmptyFarmland || !GolemGoalUtil.canModifyWorld(this.golem.level())) {
			return false;
		}
		if (this.golem.isInteractingWithPlayer() || this.golem.isPouting() || this.golem.isShivering()) {
			return false;
		}
		if (this.searchCooldown > 0) {
			this.searchCooldown--;
			return false;
		}

		pruneIgnored();

		// 1. Check if we already carry an allowed plantable seed
		ItemStack carriedSeed = findAllowedSeedInCarry();
		if (!carriedSeed.isEmpty() && carriedSeed.getItem() instanceof BlockItem blockItem) {
			Block cropBlock = blockItem.getBlock();
			boolean needsSoulSand = cropBlock instanceof NetherWartBlock;
			BlockPos emptySpot = findNearestEmptySoil(needsSoulSand);
			if (emptySpot != null) {
				this.targetPlantPos = emptySpot;
				this.seedContainerPos = null;
				this.plannedSeedItem = carriedSeed.getItem();
				this.plannedCropBlock = cropBlock;
				return true;
			}
			this.searchCooldown = 45;
			return false;
		}

		// 2. Otherwise, if there is empty farmland nearby and we have carry room, fetch a small batch of seeds
		if (!this.golem.isCarryInventoryFull()) {
			BlockPos emptyFarmland = findNearestEmptySoil(false);
			BlockPos emptySoil = emptyFarmland != null ? emptyFarmland : findNearestEmptySoil(true);
			if (emptySoil != null) {
				BlockPos chest = GolemStorageHelper.findNearestContainerWithSeed(
						this.golem,
						ModConfig.get().workRadiusHorizontal,
						ModConfig.get().workRadiusVertical + 1,
						this.ignoredContainers.keySet()
				);
				if (chest != null) {
					this.seedContainerPos = chest;
					this.targetPlantPos = null;
					this.plannedSeedItem = null;
					this.plannedCropBlock = null;
					return true;
				}
			}
		}

		this.searchCooldown = 50;
		return false;
	}

	@Override
	public boolean canContinueToUse() {
		if (!ModConfig.get().plantEmptyFarmland
				|| this.golem.isInteractingWithPlayer()
				|| this.golem.isPouting()
				|| this.golem.isShivering()
				|| this.stuckTicks >= 100) {
			return false;
		}
		if (this.seedContainerPos != null) {
			return !this.golem.isCarryInventoryFull()
					&& GolemStorageHelper.isEligibleContainer(this.golem, this.golem.level(), this.seedContainerPos);
		}
		return this.targetPlantPos != null
				&& this.plannedCropBlock != null
				&& this.plannedSeedItem != null
				&& isValidPlantSpot(this.golem.level(), this.targetPlantPos, this.plannedCropBlock instanceof NetherWartBlock);
	}

	@Override
	public void start() {
		this.stuckTicks = 0;
		if (this.seedContainerPos != null) {
			if (!tryMoveTo(this.seedContainerPos)) {
				ignoreContainer(this.seedContainerPos);
				this.seedContainerPos = null;
			}
		} else if (this.targetPlantPos != null) {
			if (!GolemWorkCoordinator.claimCrop(this.golem.level(), this.targetPlantPos, this.golem.getId())
					|| !tryMoveTo(this.targetPlantPos)) {
				GolemWorkCoordinator.releaseCrop(this.golem.level(), this.targetPlantPos, this.golem.getId());
				ignoreSpot(this.targetPlantPos);
				this.targetPlantPos = null;
			}
		}
	}

	@Override
	public void stop() {
		if (this.targetPlantPos != null) {
			GolemWorkCoordinator.releaseCrop(this.golem.level(), this.targetPlantPos, this.golem.getId());
			if (this.stuckTicks >= 100) {
				ignoreSpot(this.targetPlantPos);
			}
		}
		if (this.seedContainerPos != null && this.stuckTicks >= 100) {
			ignoreContainer(this.seedContainerPos);
		}
		this.targetPlantPos = null;
		this.seedContainerPos = null;
		this.plannedSeedItem = null;
		this.plannedCropBlock = null;
		this.stuckTicks = 0;
		this.golem.getNavigation().stop();
	}

	@Override
	public void tick() {
		if (this.seedContainerPos != null) {
			tickFetchSeeds();
		} else if (this.targetPlantPos != null) {
			tickPlantCrop();
		}
	}

	private void tickFetchSeeds() {
		BlockPos chest = this.seedContainerPos;
		if (chest == null) {
			return;
		}
		Vec3 center = Vec3.atCenterOf(chest);
		this.golem.getLookControl().setLookAt(center.x, center.y, center.z);

		if (this.golem.distanceToSqr(center) <= REACH_DIST_SQ) {
			this.golem.getNavigation().stop();
			ItemStack seeds = GolemStorageHelper.extractAllowedSeeds(this.golem, this.golem.level(), chest, 8);
			if (!seeds.isEmpty()) {
				ItemStack leftover = this.golem.addToCarryInventory(seeds);
				if (!leftover.isEmpty()) {
					Block.popResource(this.golem.level(), chest, leftover);
				}
				this.golem.playSound(SoundEvents.BARREL_CLOSE, 0.45F, 1.25F);
			} else {
				ignoreContainer(chest);
			}
			this.seedContainerPos = null;
			this.searchCooldown = 5;
			return;
		}

		this.stuckTicks++;
		if (this.stuckTicks % 20 == 0 || this.golem.getNavigation().isDone()) {
			if (!tryMoveTo(chest)) {
				ignoreContainer(chest);
				this.seedContainerPos = null;
			}
		}
	}

	private void tickPlantCrop() {
		BlockPos pos = this.targetPlantPos;
		if (pos == null || this.plannedCropBlock == null || this.plannedSeedItem == null) {
			return;
		}
		Vec3 center = Vec3.atCenterOf(pos);
		this.golem.getLookControl().setLookAt(center.x, center.y, center.z);

		if (this.golem.distanceToSqr(center) <= REACH_DIST_SQ) {
			this.golem.getNavigation().stop();
			Level level = this.golem.level();
			boolean isWart = this.plannedCropBlock instanceof NetherWartBlock;
			if (GolemGoalUtil.canModifyWorld(level)
					&& isValidPlantSpot(level, pos, isWart)
					&& this.golem.hasItemInCarry(this.plannedSeedItem)) {
				BlockState plantedState;
				int blessedAge = 0;
				if (this.plannedCropBlock instanceof CropBlock crop) {
					blessedAge = GolemGoalUtil.rollHayloBlessingAge(this.golem, crop.getMaxAge());
					plantedState = crop.getStateForAge(blessedAge);
				} else {
					blessedAge = GolemGoalUtil.rollHayloBlessingAge(this.golem, NetherWartBlock.MAX_AGE);
					plantedState = this.plannedCropBlock.defaultBlockState().setValue(NetherWartBlock.AGE, blessedAge);
				}
				if (level.setBlock(pos, plantedState, Block.UPDATE_ALL)) {
					this.golem.consumeItemFromCarry(this.plannedSeedItem);
					this.golem.playSound(isWart ? SoundEvents.NETHER_WART_PLANTED : SoundEvents.CROP_PLANTED, 0.7F, 1.1F);
					if (blessedAge > 0 && level instanceof ServerLevel serverLevel) {
						GolemGoalUtil.spawnBlessingParticles(serverLevel, pos);
					}
				}
			}
			GolemWorkCoordinator.releaseCrop(level, pos, this.golem.getId());
			this.targetPlantPos = null;
			this.searchCooldown = 6;
			return;
		}

		this.stuckTicks++;
		if (this.stuckTicks % 20 == 0 || this.golem.getNavigation().isDone()) {
			GolemWorkCoordinator.refreshClaim(this.golem.level(), pos, this.golem.getId());
			if (!tryMoveTo(pos)) {
				GolemWorkCoordinator.releaseCrop(this.golem.level(), pos, this.golem.getId());
				ignoreSpot(pos);
				this.targetPlantPos = null;
			}
		}
	}

	private ItemStack findAllowedSeedInCarry() {
		for (int i = 0; i < this.golem.getCarrySlotCount(); i++) {
			ItemStack stack = this.golem.getCarryStack(i);
			if (GolemStorageHelper.isAllowedPlantableSeed(this.golem, stack)) {
				return stack;
			}
		}
		return ItemStack.EMPTY;
	}

	@Nullable
	private BlockPos findNearestEmptySoil(boolean soulSand) {
		int fullRadius = ModConfig.get().workRadiusHorizontal;
		int v = ModConfig.get().workRadiusVertical;
		BlockPos golemPos = this.golem.blockPosition();

		if (fullRadius > FAST_LOCAL_RADIUS) {
			BlockPos near = scanEmptySoil(golemPos, golemPos, FAST_LOCAL_RADIUS, v, soulSand);
			if (near != null) {
				return near;
			}
		}
		BlockPos center = this.golem.getHomePos() != null ? this.golem.getHomePos() : golemPos;
		return scanEmptySoil(center, golemPos, fullRadius, v, soulSand);
	}

	@Nullable
	private BlockPos scanEmptySoil(BlockPos searchCenter, BlockPos golemPos, int h, int v, boolean soulSand) {
		Level level = this.golem.level();
		int golemId = this.golem.getId();
		int fullH = ModConfig.get().workRadiusHorizontal;
		int fullV = ModConfig.get().workRadiusVertical;
		Block targetSoil = soulSand ? Blocks.SOUL_SAND : Blocks.FARMLAND;

		int gx = golemPos.getX();
		int gy = golemPos.getY();
		int gz = golemPos.getZ();

		int minX = searchCenter.getX() - h;
		int maxX = searchCenter.getX() + h;
		int minY = Math.max(level.getMinY(), searchCenter.getY() - v - 1);
		int maxY = Math.min(level.getMaxY() - 1, searchCenter.getY() + v);
		int minZ = searchCenter.getZ() - h;
		int maxZ = searchCenter.getZ() + h;

		int minChunkX = SectionPos.blockToSectionCoord(minX);
		int maxChunkX = SectionPos.blockToSectionCoord(maxX);
		int minChunkZ = SectionPos.blockToSectionCoord(minZ);
		int maxChunkZ = SectionPos.blockToSectionCoord(maxZ);
		int minSecY = SectionPos.blockToSectionCoord(minY);
		int maxSecY = SectionPos.blockToSectionCoord(maxY);

		int bestX = 0;
		int bestY = 0;
		int bestZ = 0;
		int bestDistSq = Integer.MAX_VALUE;
		boolean found = false;
		BlockPos.MutableBlockPos abovePos = new BlockPos.MutableBlockPos();

		for (int cx = minChunkX; cx <= maxChunkX; cx++) {
			int chunkMinX = Math.max(minX, SectionPos.sectionToBlockCoord(cx));
			int chunkMaxX = Math.min(maxX, SectionPos.sectionToBlockCoord(cx) + 15);
			for (int cz = minChunkZ; cz <= maxChunkZ; cz++) {
				LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
				if (chunk == null) {
					continue;
				}
				int chunkMinZ = Math.max(minZ, SectionPos.sectionToBlockCoord(cz));
				int chunkMaxZ = Math.min(maxZ, SectionPos.sectionToBlockCoord(cz) + 15);

				for (int sy = minSecY; sy <= maxSecY; sy++) {
					int sectionIdx = chunk.getSectionIndexFromSectionY(sy);
					if (sectionIdx < 0 || sectionIdx >= chunk.getSectionsCount()) {
						continue;
					}
					LevelChunkSection section = chunk.getSection(sectionIdx);
					if (section.hasOnlyAir()) {
						continue;
					}
					int secMinY = Math.max(minY, SectionPos.sectionToBlockCoord(sy));
					int secMaxY = Math.min(maxY, SectionPos.sectionToBlockCoord(sy) + 15);
					for (int y = secMinY; y <= secMaxY; y++) {
						int plantY = y + 1;
						int dy = plantY - gy;
						int dySq = dy * dy;
						if (dySq >= bestDistSq) {
							continue;
						}
						int ly = y & 15;
						for (int x = chunkMinX; x <= chunkMaxX; x++) {
							int dx = x - gx;
							int dxdySq = dx * dx + dySq;
							if (dxdySq >= bestDistSq) {
								continue;
							}
							int lx = x & 15;
							for (int z = chunkMinZ; z <= chunkMaxZ; z++) {
								int dz = z - gz;
								int distSq = dxdySq + dz * dz;
								if (distSq >= bestDistSq) {
									continue;
								}
								if (section.getBlockState(lx, ly, z & 15).getBlock() != targetSoil) {
									continue;
								}
								if (!GolemGoalUtil.isWithinHomeWorkRadius(this.golem, x, plantY, z, fullH, fullV)) {
									continue;
								}
								abovePos.set(x, plantY, z);
								if (!chunk.getBlockState(abovePos).isAir()) {
									continue;
								}
								long packedPos = BlockPos.asLong(x, plantY, z);
								if (this.ignoredSpots.isIgnored(packedPos)
										|| GolemWorkCoordinator.isClaimedByOther(level, packedPos, golemId)) {
									continue;
								}
								bestX = x;
								bestY = plantY;
								bestZ = z;
								bestDistSq = distSq;
								found = true;
							}
						}
					}
				}
			}
		}
		return found ? new BlockPos(bestX, bestY, bestZ) : null;
	}

	private static boolean isValidPlantSpot(Level level, BlockPos plantPos, boolean soulSand) {
		return level.getBlockState(plantPos).isAir()
				&& level.getBlockState(plantPos.below()).is(soulSand ? Blocks.SOUL_SAND : Blocks.FARMLAND);
	}

	private boolean tryMoveTo(BlockPos target) {
		if (this.golem.distanceToSqr(Vec3.atCenterOf(target)) <= REACH_DIST_SQ) {
			return true;
		}
		Path path = this.golem.getNavigation().createPath(target, 1);
		if (path == null) {
			return false;
		}
		double speed = this.golem.isPowerMode() ? 1.2 : 1.0;
		return this.golem.getNavigation().moveTo(path, speed);
	}

	private void ignoreSpot(BlockPos pos) {
		this.ignoredSpots.ignore(pos.asLong(), this.golem.level().getGameTime());
	}

	private void ignoreContainer(BlockPos pos) {
		this.ignoredContainers.put(pos.immutable(), this.golem.level().getGameTime() + IGNORE_CONTAINER_TICKS);
	}

	private void pruneIgnored() {
		long now = this.golem.level().getGameTime();
		this.ignoredSpots.prune(now);
		if (!this.ignoredContainers.isEmpty()) {
			this.ignoredContainers.entrySet().removeIf(entry -> entry.getValue() <= now);
		}
	}
}
