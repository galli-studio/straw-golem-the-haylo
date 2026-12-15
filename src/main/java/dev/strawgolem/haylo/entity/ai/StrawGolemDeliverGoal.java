package dev.strawgolem.haylo.entity.ai;

import dev.strawgolem.haylo.config.ModConfig;
import dev.strawgolem.haylo.entity.StrawGolemEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;

public class StrawGolemDeliverGoal extends Goal {
	private static final double REACH_DIST_SQ = 2.4 * 2.4;
	private static final int IGNORE_DURATION_TICKS = 100;

	private final StrawGolemEntity golem;
	private final Map<BlockPos, Long> ignoredContainers = new HashMap<>();

	@Nullable
	private BlockPos targetContainer;
	private int searchCooldown = 0;
	private int stuckTicks = 0;

	public StrawGolemDeliverGoal(StrawGolemEntity golem) {
		this.golem = golem;
		this.searchCooldown = golem.getRandom().nextInt(25);
		this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	@Override
	public boolean canUse() {
		if (this.golem.isInteractingWithPlayer() || this.golem.isPouting() || !this.golem.hasCarriedItems()) {
			return false;
		}
		if (this.searchCooldown > 0) {
			this.searchCooldown--;
			return false;
		}

		// Batch harvests smoothly: deliver immediately when carry slots are full or >= batchSize,
		// OR when HarvestGoal recently saw no mature crops left (zero redundant 7,600-block scans!)
		boolean batchReady = this.golem.isCarryInventoryFull()
				|| this.golem.getTotalCarriedCount() >= ModConfig.get().harvestBatchSize
				|| this.golem.recentlyFoundNoCrops();
		if (!batchReady) {
			this.searchCooldown = 15;
			return false;
		}

		pruneIgnored();

		BlockPos found = GolemStorageHelper.findNearestContainerForDeposit(
				this.golem,
				ModConfig.get().workRadiusHorizontal,
				ModConfig.get().workRadiusVertical + 1,
				this.ignoredContainers.keySet()
		);
		if (found != null) {
			this.golem.setStorageFull(false);
			this.targetContainer = found;
			return true;
		}

		this.golem.setStorageFull(true);
		this.searchCooldown = 40;
		return false;
	}

	@Override
	public boolean canContinueToUse() {
		return !this.golem.isInteractingWithPlayer()
				&& this.targetContainer != null
				&& !this.golem.isPouting()
				&& this.golem.hasCarriedItems()
				&& this.stuckTicks < 120
				&& GolemStorageHelper.isEligibleContainer(this.golem, this.golem.level(), this.targetContainer);
	}

	@Override
	public void start() {
		this.stuckTicks = 0;
		if (this.targetContainer != null && !tryMoveToTarget()) {
			ignoreTemporarily(this.targetContainer);
			this.targetContainer = null;
		}
	}

	@Override
	public void stop() {
		if (this.targetContainer != null && this.stuckTicks >= 120) {
			ignoreTemporarily(this.targetContainer);
		}
		this.targetContainer = null;
		this.stuckTicks = 0;
		this.golem.getNavigation().stop();
	}

	@Override
	public void tick() {
		if (this.targetContainer == null) {
			return;
		}

		Vec3 center = Vec3.atCenterOf(this.targetContainer);
		this.golem.getLookControl().setLookAt(center.x, center.y, center.z);

		double distSq = this.golem.distanceToSqr(center);
		if (distSq <= REACH_DIST_SQ) {
			this.golem.getNavigation().stop();
			int deposited = GolemStorageHelper.depositCarriedItems(this.golem, this.golem.level(), this.targetContainer);
			if (deposited > 0) {
				this.golem.playSound(SoundEvents.BARREL_CLOSE, 0.5F, 1.2F);
				if (this.golem.level() instanceof ServerLevel serverLevel) {
					serverLevel.sendParticles(
							ParticleTypes.POOF,
							center.x,
							center.y + 0.55,
							center.z,
							4,
							0.2,
							0.1,
							0.2,
							0.01
					);
				}
			} else {
				// Container became full before we arrived; try the next nearest one!
				ignoreTemporarily(this.targetContainer);
			}
			this.targetContainer = null;
			this.searchCooldown = 5;
			return;
		}

		this.stuckTicks++;
		if (this.stuckTicks % 20 == 0 || this.golem.getNavigation().isDone()) {
			if (!tryMoveToTarget()) {
				ignoreTemporarily(this.targetContainer);
				this.targetContainer = null;
			}
		}
	}

	private boolean tryMoveToTarget() {
		if (this.targetContainer == null) {
			return false;
		}
		if (this.golem.distanceToSqr(Vec3.atCenterOf(this.targetContainer)) <= REACH_DIST_SQ) {
			return true;
		}
		Path path = this.golem.getNavigation().createPath(this.targetContainer, 1);
		if (path == null) {
			return false;
		}
		double speed = this.golem.isShivering() ? 0.8 : (this.golem.isPowerMode() ? 1.25 : 1.0);
		return this.golem.getNavigation().moveTo(path, speed);
	}

	private void ignoreTemporarily(BlockPos pos) {
		this.ignoredContainers.put(pos.immutable(), this.golem.level().getGameTime() + IGNORE_DURATION_TICKS);
	}

	private void pruneIgnored() {
		if (this.ignoredContainers.isEmpty()) {
			return;
		}
		long now = this.golem.level().getGameTime();
		this.ignoredContainers.entrySet().removeIf(entry -> entry.getValue() <= now);
	}
}
