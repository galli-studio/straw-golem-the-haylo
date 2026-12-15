package dev.strawgolem.haylo.entity.ai;

import dev.strawgolem.haylo.config.ModConfig;
import dev.strawgolem.haylo.entity.StrawGolemEntity;
import dev.strawgolem.haylo.registry.GolemCompatRegistry;
import dev.strawgolem.haylo.registry.ModTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AttachedStemBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;
import java.util.List;

public class StrawGolemHarvestGoal extends Goal {
	private static final double REACH_DIST_SQ = 2.0 * 2.0;
	private static final int FAST_LOCAL_RADIUS = 8;

	private final StrawGolemEntity golem;
	private final GolemGoalUtil.ProgressiveLongIgnore ignoredCrops = new GolemGoalUtil.ProgressiveLongIgnore();

	@Nullable
	private BlockPos targetCrop;
	private int searchCooldown = 0;
	private int harvestTimer = 0;
	private int stuckTicks = 0;

	public StrawGolemHarvestGoal(StrawGolemEntity golem) {
		this.golem = golem;
		this.searchCooldown = golem.getRandom().nextInt(25);
		this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	@Override
	public boolean canUse() {
		if (this.golem.isInteractingWithPlayer()
				|| this.golem.isPouting()
				|| this.golem.isCarryInventoryFull()
				|| !GolemGoalUtil.canModifyWorld(this.golem.level())) {
			return false;
		}
		if (this.searchCooldown > 0) {
			this.searchCooldown--;
			return false;
		}

		pruneIgnored();
		BlockPos found = findNearestMatureCrop();
		if (found != null) {
			this.targetCrop = found;
			return true;
		}

		this.golem.markNoCropFound();
		this.searchCooldown = 25;
		return false;
	}

	@Override
	public boolean canContinueToUse() {
		return !this.golem.isInteractingWithPlayer()
				&& this.targetCrop != null
				&& !this.golem.isPouting()
				&& !this.golem.isCarryInventoryFull()
				&& this.stuckTicks < 120
				&& isMatureAllowedCrop(this.golem, this.golem.level(), this.targetCrop);
	}

	@Override
	public void start() {
		this.harvestTimer = 0;
		this.stuckTicks = 0;
		this.golem.setHarvesting(false);
		if (this.targetCrop != null) {
			if (!GolemWorkCoordinator.claimCrop(this.golem.level(), this.targetCrop, this.golem.getId()) || !tryMoveToCrop()) {
				GolemWorkCoordinator.releaseCrop(this.golem.level(), this.targetCrop, this.golem.getId());
				ignoreTemporarily(this.targetCrop);
				this.targetCrop = null;
			}
		}
	}

	@Override
	public void stop() {
		if (this.targetCrop != null) {
			GolemWorkCoordinator.releaseCrop(this.golem.level(), this.targetCrop, this.golem.getId());
			if (this.stuckTicks >= 120) {
				ignoreTemporarily(this.targetCrop);
			}
		}
		this.targetCrop = null;
		this.harvestTimer = 0;
		this.stuckTicks = 0;
		this.golem.setHarvesting(false);
		this.golem.getNavigation().stop();
	}

	@Override
	public void tick() {
		if (this.targetCrop == null) {
			return;
		}

		Vec3 center = Vec3.atCenterOf(this.targetCrop);
		this.golem.getLookControl().setLookAt(center.x, center.y, center.z);

		double distSq = this.golem.distanceToSqr(center);
		if (distSq <= REACH_DIST_SQ) {
			this.golem.getNavigation().stop();
			this.golem.setHarvesting(true);
			GolemWorkCoordinator.refreshClaim(this.golem.level(), this.targetCrop, this.golem.getId());
			this.harvestTimer++;
			int baseTicks = ModConfig.get().harvestDurationTicks;
			int requiredTicks = this.golem.isPowerMode() ? Math.max(2, (baseTicks * 2) / 5) : baseTicks;
			if (this.harvestTimer >= requiredTicks) {
				if (this.golem.level() instanceof ServerLevel serverLevel) {
					performHarvest(serverLevel, this.targetCrop);
				}
				GolemWorkCoordinator.releaseCrop(this.golem.level(), this.targetCrop, this.golem.getId());
				this.golem.setHarvesting(false);
				this.targetCrop = null;
				this.searchCooldown = 5;
			}
			return;
		}

		this.golem.setHarvesting(false);
		this.stuckTicks++;
		if (this.stuckTicks % 20 == 0 || this.golem.getNavigation().isDone()) {
			GolemWorkCoordinator.refreshClaim(this.golem.level(), this.targetCrop, this.golem.getId());
			if (!tryMoveToCrop()) {
				GolemWorkCoordinator.releaseCrop(this.golem.level(), this.targetCrop, this.golem.getId());
				ignoreTemporarily(this.targetCrop);
				this.targetCrop = null;
			}
		}
	}

	private boolean tryMoveToCrop() {
		if (this.targetCrop == null) {
			return false;
		}
		if (this.golem.distanceToSqr(Vec3.atCenterOf(this.targetCrop)) <= REACH_DIST_SQ) {
			return true;
		}
		Path path = this.golem.getNavigation().createPath(this.targetCrop, 1);
		if (path == null) {
			return false;
		}
		double speed = this.golem.isShivering() ? 0.8 : (this.golem.isPowerMode() ? 1.25 : 1.0);
		return this.golem.getNavigation().moveTo(path, speed);
	}

	@Nullable
	private BlockPos findNearestMatureCrop() {
		int fullRadius = ModConfig.get().workRadiusHorizontal;
		int v = ModConfig.get().workRadiusVertical;
		BlockPos golemPos = this.golem.blockPosition();

		// Stage 1: fast local 8-block scan around golem (~4x faster on busy servers!)
		if (fullRadius > FAST_LOCAL_RADIUS) {
			BlockPos local = scanCrops(golemPos, golemPos, FAST_LOCAL_RADIUS, v);
			if (local != null) {
				return local;
			}
		}

		// Stage 2: full home farm scan (anchored strictly to homePos when set so neighboring farms are untouched)
		BlockPos searchCenter = this.golem.getHomePos() != null ? this.golem.getHomePos() : golemPos;
		return scanCrops(searchCenter, golemPos, fullRadius, v);
	}

	@Nullable
	private BlockPos scanCrops(BlockPos searchCenter, BlockPos golemPos, int h, int v) {
		Level level = this.golem.level();
		int golemId = this.golem.getId();
		int fullH = ModConfig.get().workRadiusHorizontal;
		int fullV = ModConfig.get().workRadiusVertical;
		int gx = golemPos.getX();
		int gy = golemPos.getY();
		int gz = golemPos.getZ();

		int minX = searchCenter.getX() - h;
		int maxX = searchCenter.getX() + h;
		int minY = Math.max(level.getMinY(), searchCenter.getY() - v);
		int maxY = Math.min(level.getMaxY(), searchCenter.getY() + v);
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
		BlockPos.MutableBlockPos stemCheckPos = new BlockPos.MutableBlockPos();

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
						int dy = y - gy;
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
								BlockState state = section.getBlockState(lx, ly, z & 15);
								if (state.isAir()) {
									continue;
								}
								if (!GolemGoalUtil.isWithinHomeWorkRadius(this.golem, x, y, z, fullH, fullV)) {
									continue;
								}
								if (!isMatureAllowedCropFast(this.golem, level, state, x, y, z, stemCheckPos)) {
									continue;
								}
								long packedPos = BlockPos.asLong(x, y, z);
								if (this.ignoredCrops.isIgnored(packedPos)
										|| GolemWorkCoordinator.isClaimedByOther(level, packedPos, golemId)) {
									continue;
								}
								bestX = x;
								bestY = y;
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

	private static boolean isMatureAllowedCropFast(
			StrawGolemEntity golem,
			Level level,
			BlockState state,
			int x,
			int y,
			int z,
			BlockPos.MutableBlockPos scratchPos
	) {
		Block block = state.getBlock();
		if (golem.isCropDisabled(block)) {
			return false;
		}
		if (block instanceof CropBlock crop) {
			return crop.isMaxAge(state)
					&& (GolemCompatRegistry.isKnownCrop(block) || state.is(ModTags.HARVESTABLE_CROPS));
		}
		if (block instanceof NetherWartBlock) {
			return state.getValue(NetherWartBlock.AGE) >= NetherWartBlock.MAX_AGE
					&& (GolemCompatRegistry.isKnownCrop(block) || state.is(ModTags.HARVESTABLE_CROPS));
		}
		if (block == Blocks.PUMPKIN || block == Blocks.MELON) {
			scratchPos.set(x, y, z);
			return hasAdjacentAttachedStem(level, scratchPos);
		}
		return state.is(ModTags.HARVESTABLE_CROPS) && isCustomTagCropMature(state);
	}

	private static boolean isMatureAllowedCrop(StrawGolemEntity golem, Level level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		if (state.isAir()) {
			return false;
		}
		Block block = state.getBlock();
		if (golem.isCropDisabled(block)) {
			return false;
		}
		if (block instanceof CropBlock crop) {
			return crop.isMaxAge(state)
					&& (GolemCompatRegistry.isKnownCrop(block) || state.is(ModTags.HARVESTABLE_CROPS));
		}
		if (block instanceof NetherWartBlock) {
			return state.getValue(NetherWartBlock.AGE) >= NetherWartBlock.MAX_AGE
					&& (GolemCompatRegistry.isKnownCrop(block) || state.is(ModTags.HARVESTABLE_CROPS));
		}
		if (block == Blocks.PUMPKIN || block == Blocks.MELON) {
			return hasAdjacentAttachedStem(level, pos);
		}
		return state.is(ModTags.HARVESTABLE_CROPS) && isCustomTagCropMature(state);
	}

	@Nullable
	private static IntegerProperty findAgeProperty(BlockState state) {
		for (Property<?> prop : state.getProperties()) {
			if (prop instanceof IntegerProperty intProp && "age".equals(intProp.getName())) {
				return intProp;
			}
		}
		return null;
	}

	private static boolean isCustomTagCropMature(BlockState state) {
		IntegerProperty ageProp = findAgeProperty(state);
		if (ageProp != null) {
			int max = ageProp.getPossibleValues().stream().mapToInt(Integer::intValue).max().orElse(0);
			return state.getValue(ageProp) >= max;
		}
		return true;
	}

	private static boolean hasAdjacentAttachedStem(Level level, BlockPos pos) {
		for (Direction dir : Direction.Plane.HORIZONTAL) {
			BlockState stemState = level.getBlockState(pos.relative(dir));
			if (stemState.getBlock() instanceof AttachedStemBlock
					&& stemState.hasProperty(AttachedStemBlock.FACING)
					&& stemState.getValue(AttachedStemBlock.FACING) == dir.getOpposite()) {
				return true;
			}
		}
		return false;
	}

	private void performHarvest(ServerLevel level, BlockPos pos) {
		if (!GolemGoalUtil.canModifyWorld(level)) {
			return;
		}
		BlockState state = level.getBlockState(pos);
		Block block = state.getBlock();
		if (!isMatureAllowedCrop(this.golem, level, pos)) {
			return;
		}

		List<ItemStack> drops = Block.getDrops(state, level, pos, level.getBlockEntity(pos), this.golem, ItemStack.EMPTY);

		if (block instanceof CropBlock crop) {
			boolean replanted = consumeSeedForReplant(drops, crop);
			if (replanted) {
				int blessedAge = GolemGoalUtil.rollHayloBlessingAge(this.golem, crop.getMaxAge());
				level.setBlock(pos, crop.getStateForAge(blessedAge), Block.UPDATE_ALL);
				if (blessedAge > 0) {
					GolemGoalUtil.spawnBlessingParticles(level, pos);
				}
			} else {
				level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
			}
		} else if (block instanceof NetherWartBlock) {
			boolean replanted = consumeExactItem(drops, Items.NETHER_WART);
			if (replanted) {
				int blessedAge = GolemGoalUtil.rollHayloBlessingAge(this.golem, NetherWartBlock.MAX_AGE);
				level.setBlock(pos, state.setValue(NetherWartBlock.AGE, blessedAge), Block.UPDATE_ALL);
				if (blessedAge > 0) {
					GolemGoalUtil.spawnBlessingParticles(level, pos);
				}
			} else {
				level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
			}
		} else if (block == Blocks.PUMPKIN || block == Blocks.MELON) {
			// Pumpkin / Melon - break fruit only, Vanilla AttachedStemBlock.updateShape reverts stem automatically
			level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
		} else {
			// Custom tag crop: if it exposes an integer "age" property, reset age non-destructively instead of breaking
			IntegerProperty ageProp = findAgeProperty(state);
			if (ageProp != null) {
				int minAge = ageProp.getPossibleValues().stream().mapToInt(Integer::intValue).min().orElse(0);
				int maxAge = ageProp.getPossibleValues().stream().mapToInt(Integer::intValue).max().orElse(minAge);
				int blessedBonus = GolemGoalUtil.rollHayloBlessingAge(this.golem, maxAge - minAge);
				int resetAge = Math.min(maxAge - 1, minAge + blessedBonus);
				if (resetAge < minAge) {
					resetAge = minAge;
				}
				level.setBlock(pos, state.setValue(ageProp, resetAge), Block.UPDATE_ALL);
				if (blessedBonus > 0) {
					GolemGoalUtil.spawnBlessingParticles(level, pos);
				}
			} else {
				level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
			}
		}

		level.levelEvent(2001, pos, Block.getId(state));
		this.golem.playSound(SoundEvents.CROP_BREAK, 0.7F, 1.1F);

		// Collect drops into carry inventory; drop any rare overflow safely on the ground
		for (ItemStack drop : drops) {
			if (drop.isEmpty()) {
				continue;
			}
			ItemStack leftover = this.golem.addToCarryInventory(drop);
			if (!leftover.isEmpty()) {
				Block.popResource(level, pos, leftover);
			}
		}
	}

	private boolean consumeSeedForReplant(List<ItemStack> drops, Block cropBlock) {
		for (ItemStack stack : drops) {
			if (stack.isEmpty()) {
				continue;
			}
			if (stack.getItem() instanceof BlockItem blockItem && blockItem.getBlock() == cropBlock) {
				stack.shrink(1);
				return true;
			}
		}
		// Fallback: if a crop randomly dropped 0 seeds, use 1 seed from the golem's own carry inventory!
		Item seedItem = cropBlock.asItem();
		if (seedItem != Items.AIR && this.golem.consumeItemFromCarry(seedItem)) {
			return true;
		}
		return false;
	}

	private boolean consumeExactItem(List<ItemStack> drops, Item item) {
		for (ItemStack stack : drops) {
			if (!stack.isEmpty() && stack.is(item)) {
				stack.shrink(1);
				return true;
			}
		}
		return this.golem.consumeItemFromCarry(item);
	}

	private void ignoreTemporarily(BlockPos pos) {
		this.ignoredCrops.ignore(pos.asLong(), this.golem.level().getGameTime());
	}

	private void pruneIgnored() {
		this.ignoredCrops.prune(this.golem.level().getGameTime());
	}
}
