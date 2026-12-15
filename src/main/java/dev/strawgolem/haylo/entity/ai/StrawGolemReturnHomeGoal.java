package dev.strawgolem.haylo.entity.ai;

import dev.strawgolem.haylo.config.ModConfig;
import dev.strawgolem.haylo.entity.StrawGolemEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/**
 * Keeps the Straw Golem reliably anchored to its home farm area.
 * Uses multi-hop pathing toward home so even golems pushed or scared 40+ blocks away
 * steadily walk all the way back to their farm instead of getting stuck outside follow range.
 */
public class StrawGolemReturnHomeGoal extends Goal {
	private static final double HOME_ARRIVAL_DIST = 5.0;

	private final StrawGolemEntity golem;
	private int repathCooldown = 0;

	public StrawGolemReturnHomeGoal(StrawGolemEntity golem) {
		this.golem = golem;
		this.setFlags(EnumSet.of(Flag.MOVE));
	}

	@Override
	public boolean canUse() {
		if (this.golem.isInteractingWithPlayer() || this.golem.isPouting() || this.golem.isLeashed()) {
			return false;
		}
		BlockPos home = this.golem.getHomePos();
		if (home == null) {
			return false;
		}
		ModConfig cfg = ModConfig.get();
		double distSq = this.golem.distanceToSqr(Vec3.atCenterOf(home));
		double hardTrigger = cfg.homeReturnDistance;
		if (distSq > hardTrigger * hardTrigger) {
			return true;
		}
		// If idle (nothing to harvest locally) and drifted outside stroll radius, gently head back home
		double softTrigger = cfg.strollRadiusFromHome + 4.0;
		return this.golem.recentlyFoundNoCrops() && distSq > softTrigger * softTrigger;
	}

	@Override
	public boolean canContinueToUse() {
		if (this.golem.isInteractingWithPlayer() || this.golem.isPouting() || this.golem.isLeashed()) {
			return false;
		}
		BlockPos home = this.golem.getHomePos();
		if (home == null) {
			return false;
		}
		return this.golem.distanceToSqr(Vec3.atCenterOf(home)) > HOME_ARRIVAL_DIST * HOME_ARRIVAL_DIST;
	}

	@Override
	public void start() {
		this.repathCooldown = 0;
		moveTowardHome();
	}

	@Override
	public void stop() {
		this.golem.getNavigation().stop();
	}

	@Override
	public void tick() {
		if (this.repathCooldown > 0) {
			this.repathCooldown--;
		}
		if (this.repathCooldown <= 0 || this.golem.getNavigation().isDone()) {
			moveTowardHome();
			this.repathCooldown = 25;
		}
	}

	private void moveTowardHome() {
		BlockPos home = this.golem.getHomePos();
		if (home == null) {
			return;
		}
		double speed = this.golem.isPowerMode() ? 1.15 : 1.05;
		// Try direct path first when reasonably close
		Vec3 homeVec = Vec3.atBottomCenterOf(home);
		if (this.golem.distanceToSqr(homeVec) <= 24.0 * 24.0
				&& this.golem.getNavigation().moveTo(home.getX() + 0.5, home.getY(), home.getZ() + 0.5, speed)) {
			return;
		}
		// Multi-hop waypoint stepping for far-away golems (works reliably even 50+ blocks from home!)
		Vec3 step = DefaultRandomPos.getPosTowards(this.golem, 14, 6, homeVec, Math.PI / 3.0);
		if (step != null && this.golem.getNavigation().moveTo(step.x, step.y, step.z, speed)) {
			return;
		}
		Vec3 widerStep = DefaultRandomPos.getPosTowards(this.golem, 12, 8, homeVec, Math.PI / 1.5);
		if (widerStep != null) {
			this.golem.getNavigation().moveTo(widerStep.x, widerStep.y, widerStep.z, speed);
		}
	}
}
