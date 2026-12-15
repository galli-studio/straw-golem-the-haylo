package dev.strawgolem.haylo.entity.ai;

import dev.strawgolem.haylo.entity.StrawGolemEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;

/**
 * When exposed to rain without a Golden/Radiant Haylo, the Straw Golem seeks nearby cover
 * (such as under a roof or tree) when it isn't busy eating or delivering harvest.
 */
public class StrawGolemShelterGoal extends Goal {
	private final StrawGolemEntity golem;
	@Nullable
	private Vec3 shelterTarget;
	private int searchCooldown = 0;

	public StrawGolemShelterGoal(StrawGolemEntity golem) {
		this.golem = golem;
		this.setFlags(EnumSet.of(Flag.MOVE));
	}

	@Override
	public boolean canUse() {
		if (this.golem.isInteractingWithPlayer() || !this.golem.isShivering() || this.golem.isPouting() || this.golem.isPowerMode()) {
			return false;
		}
		if (this.searchCooldown > 0) {
			this.searchCooldown--;
			return false;
		}
		this.shelterTarget = findNearbyShelter();
		if (this.shelterTarget == null) {
			this.searchCooldown = 40;
			return false;
		}
		return true;
	}

	@Override
	public boolean canContinueToUse() {
		return !this.golem.isInteractingWithPlayer()
				&& this.shelterTarget != null
				&& this.golem.isShivering()
				&& !this.golem.isPouting()
				&& !this.golem.getNavigation().isDone();
	}

	@Override
	public void start() {
		if (this.shelterTarget != null) {
			this.golem.getNavigation().moveTo(this.shelterTarget.x, this.shelterTarget.y, this.shelterTarget.z, 1.05);
		}
	}

	@Override
	public void stop() {
		this.shelterTarget = null;
	}

	@Nullable
	private Vec3 findNearbyShelter() {
		Level level = this.golem.level();
		BlockPos origin = this.golem.blockPosition();
		for (int attempt = 0; attempt < 16; attempt++) {
			BlockPos candidate = origin.offset(
					this.golem.getRandom().nextInt(15) - 7,
					this.golem.getRandom().nextInt(5) - 2,
					this.golem.getRandom().nextInt(15) - 7
			);
			if (!level.canSeeSky(candidate)
					&& level.getBlockState(candidate).isAir()
					&& level.getBlockState(candidate.below()).isSolidRender()) {
				return Vec3.atBottomCenterOf(candidate);
			}
		}
		return null;
	}
}
