package dev.strawgolem.haylo.entity.ai;

import dev.strawgolem.haylo.config.ModConfig;
import dev.strawgolem.haylo.entity.GolemFoodType;
import dev.strawgolem.haylo.entity.StrawGolemEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;

public class StrawGolemEatGoal extends Goal {
	private static final double REACH_DIST_SQ = 2.4 * 2.4;
	private static final int IGNORE_DURATION_TICKS = 100;
	private static final int BITE_INTERVAL_TICKS = 14;

	private final StrawGolemEntity golem;
	private final Map<BlockPos, Long> ignoredContainers = new HashMap<>();

	@Nullable
	private BlockPos targetContainer;
	private boolean eatFromCarry = false;
	private boolean preferGoldenApple;
	private int searchCooldown = 0;
	private int stuckTicks = 0;
	private int biteCooldown = 0;
	private double lastDistSqToTarget = Double.MAX_VALUE;

	public StrawGolemEatGoal(StrawGolemEntity golem) {
		this.golem = golem;
		this.searchCooldown = golem.getRandom().nextInt(25);
		this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	private boolean hasAnyAllowedFood() {
		return this.golem.isFoodAllowed(GolemFoodType.WHEAT)
				|| this.golem.isFoodAllowed(GolemFoodType.APPLE)
				|| this.golem.isFoodAllowed(GolemFoodType.GOLDEN_APPLE);
	}

	private boolean wantsGoldenAppleMaintainOrEmergency() {
		if (!ModConfig.get().powerModeEnabled || !this.golem.isFoodAllowed(GolemFoodType.GOLDEN_APPLE)) {
			return false;
		}
		// Endgame Golden-Apple-only diet: head to the pantry well ahead of time (~12s lead) so Strawng Mode never lapses!
		if (this.golem.isGoldenAppleOnlyDiet()) {
			int refreshLeadTicks = Math.min(240, Math.max(100, (ModConfig.get().powerModeDurationSeconds * 20) / 3));
			if (this.golem.getPowerModeTicks() <= refreshLeadTicks) {
				return true;
			}
		}
		// Emergency defense when hurt below 50% HP
		return !this.golem.isPowerMode() && this.golem.getHealth() <= this.golem.getMaxHealth() * 0.5F;
	}

	private int hungryEatThreshold() {
		if (this.golem.isFoodAllowed(GolemFoodType.WHEAT)) {
			return StrawGolemEntity.MAX_HUNGER - GolemFoodType.WHEAT.hungerRestore(); // 16
		}
		if (this.golem.isFoodAllowed(GolemFoodType.APPLE)) {
			return StrawGolemEntity.MAX_HUNGER - GolemFoodType.APPLE.hungerRestore(); // 12
		}
		return StrawGolemEntity.MAX_HUNGER - GolemFoodType.GOLDEN_APPLE.hungerRestore(); // 10
	}

	private boolean wantsToEat() {
		if (wantsGoldenAppleMaintainOrEmergency()) {
			return true;
		}
		if (this.golem.isPouting() || this.golem.getHunger() <= hungryEatThreshold()) {
			return true;
		}
		return this.golem.getHealth() < this.golem.getMaxHealth()
				&& this.golem.getHunger() < StrawGolemEntity.MAX_HUNGER;
	}

	@Override
	public boolean canUse() {
		if (this.golem.isInteractingWithPlayer()) {
			return false;
		}
		if (this.searchCooldown > 0) {
			this.searchCooldown--;
			return false;
		}
		if (!wantsToEat()) {
			return false;
		}

		if (!hasAnyAllowedFood()) {
			if (this.golem.getHunger() <= 0 && !this.golem.isPowerMode()) {
				this.golem.setPouting(true);
			}
			this.searchCooldown = 40;
			return false;
		}

		this.preferGoldenApple = wantsGoldenAppleMaintainOrEmergency();

		// 1. Check own carry inventory first (e.g. freshly harvested wheat) without mutating state in canUse()
		if (this.golem.hasAllowedFoodInCarry(this.preferGoldenApple)) {
			this.eatFromCarry = true;
			this.targetContainer = null;
			return true;
		}
		this.eatFromCarry = false;

		// 2. Otherwise look for nearest reachable allowed container with food
		pruneIgnored();
		BlockPos found = GolemStorageHelper.findNearestContainerWithFood(
				this.golem,
				ModConfig.get().workRadiusHorizontal,
				ModConfig.get().workRadiusVertical + 1,
				this.preferGoldenApple,
				this.ignoredContainers.keySet()
		);

		if (found != null) {
			this.targetContainer = found;
			return true;
		}

		// No food found anywhere nearby
		if (this.golem.getHunger() <= 0 && !this.golem.isPowerMode()) {
			this.golem.setPouting(true);
		}
		this.searchCooldown = 50;
		return false;
	}

	@Override
	public boolean canContinueToUse() {
		if (this.eatFromCarry) {
			return false;
		}
		return !this.golem.isInteractingWithPlayer()
				&& this.targetContainer != null
				&& this.stuckTicks < 160
				&& hasAnyAllowedFood()
				&& wantsToEat()
				&& GolemStorageHelper.isEligibleContainer(this.golem, this.golem.level(), this.targetContainer);
	}

	@Override
	public void start() {
		this.stuckTicks = 0;
		this.biteCooldown = 0;
		this.lastDistSqToTarget = Double.MAX_VALUE;
		// Stand up immediately when heading to food (never butt-slide while sitting!)
		this.golem.setPouting(false);
		if (this.eatFromCarry) {
			GolemFoodType carriedFood = this.golem.consumeAllowedFoodFromCarry(this.preferGoldenApple);
			if (carriedFood != null) {
				this.golem.eatFood(carriedFood);
			}
			this.searchCooldown = 15;
			return;
		}
		if (this.targetContainer != null && !tryMoveToContainer()) {
			ignoreTemporarily(this.targetContainer);
			this.targetContainer = null;
		}
	}

	@Override
	public void stop() {
		if (this.targetContainer != null && this.stuckTicks >= 160) {
			ignoreTemporarily(this.targetContainer);
		}
		this.eatFromCarry = false;
		this.targetContainer = null;
		this.stuckTicks = 0;
		this.biteCooldown = 0;
		this.lastDistSqToTarget = Double.MAX_VALUE;
		this.golem.getNavigation().stop();
		// If we couldn't eat and are still starving, sit back down and pout
		if (this.golem.getHunger() <= 0 && !this.golem.isPowerMode()) {
			this.golem.setPouting(true);
		}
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
			if (this.biteCooldown > 0) {
				this.biteCooldown--;
				return;
			}
			this.preferGoldenApple = wantsGoldenAppleMaintainOrEmergency();
			GolemFoodType food = GolemStorageHelper.extractFood(
					this.golem,
					this.golem.level(),
					this.targetContainer,
					this.preferGoldenApple
			);
			if (food != null) {
				this.golem.eatFood(food);
				this.stuckTicks = 0;
				// Stay right by the pantry for a full meal if still hungry!
				if (wantsToEat()) {
					this.biteCooldown = BITE_INTERVAL_TICKS;
					return;
				}
			} else {
				// Chest ran out of allowed food - try another container next cycle
				ignoreTemporarily(this.targetContainer);
			}
			this.targetContainer = null;
			this.searchCooldown = 20;
			return;
		}

		// Reset stuck counter whenever making steady progress toward a distant home pantry!
		if (distSq + 4.0 < this.lastDistSqToTarget) {
			this.lastDistSqToTarget = distSq;
			this.stuckTicks = 0;
		} else {
			this.stuckTicks++;
		}
		if (this.stuckTicks % 20 == 0 || this.golem.getNavigation().isDone()) {
			if (!tryMoveToContainer()) {
				ignoreTemporarily(this.targetContainer);
				this.targetContainer = null;
			}
		}
	}

	private boolean tryMoveToContainer() {
		if (this.targetContainer == null) {
			return false;
		}
		Vec3 targetVec = Vec3.atCenterOf(this.targetContainer);
		double distSq = this.golem.distanceToSqr(targetVec);
		if (distSq <= REACH_DIST_SQ) {
			return true;
		}
		double speed = this.golem.isShivering() ? 0.85 : (this.golem.isPowerMode() ? 1.2 : 1.05);
		if (distSq <= 24.0 * 24.0) {
			Path path = this.golem.getNavigation().createPath(this.targetContainer, 1);
			if (path != null) {
				return this.golem.getNavigation().moveTo(path, speed);
			}
		}
		// Multi-hop stepping so a hungry golem far from home walks all the way back to its home pantry!
		Vec3 step = DefaultRandomPos.getPosTowards(this.golem, 14, 6, targetVec, Math.PI / 3.0);
		if (step != null && this.golem.getNavigation().moveTo(step.x, step.y, step.z, speed)) {
			return true;
		}
		Path fallback = this.golem.getNavigation().createPath(this.targetContainer, 1);
		return fallback != null && this.golem.getNavigation().moveTo(fallback, speed);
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
