package dev.strawgolem.haylo.entity.ai;

import dev.strawgolem.haylo.config.ModConfig;
import dev.strawgolem.haylo.entity.HayloTier;
import dev.strawgolem.haylo.entity.StrawGolemEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gamerules.GameRules;

import java.util.HashMap;
import java.util.Map;

/**
 * Shared AI utilities for Straw Golem goals:
 * - Centralized Haylo harvest/replant blessing calculation
 * - World-modification permission check (mobGriefing)
 * - Home work-radius boundary check
 * - Progressive ignore backoff for unreachable blocks/containers
 */
public final class GolemGoalUtil {
	private static final int[] BACKOFF_TICKS = {100, 300, 900}; // 5s -> 15s -> 45s

	private GolemGoalUtil() {
	}

	public static boolean canModifyWorld(Level level) {
		if (!ModConfig.get().respectMobGriefing) {
			return true;
		}
		if (level instanceof ServerLevel serverLevel) {
			return Boolean.TRUE.equals(serverLevel.getGameRules().get(GameRules.MOB_GRIEFING));
		}
		return true;
	}

	public static boolean isWithinHomeWorkRadius(StrawGolemEntity golem, int x, int y, int z, int horizontalRadius, int verticalRadius) {
		BlockPos home = golem.getHomePos();
		if (home == null) {
			return true;
		}
		return Math.abs(x - home.getX()) <= horizontalRadius
				&& Math.abs(z - home.getZ()) <= horizontalRadius
				&& Math.abs(y - home.getY()) <= verticalRadius;
	}

	public static int rollHayloBlessingAge(StrawGolemEntity golem, int maxAge) {
		HayloTier tier = golem.getHayloTier();
		float multiplier = ModConfig.get().hayloBlessingMultiplier;
		if (tier == HayloTier.NONE || maxAge <= 1 || multiplier <= 0.0F) {
			return 0;
		}
		float effectiveChance = Math.min(1.0F, tier.harvestBlessingChance() * multiplier);
		if (golem.getRandom().nextFloat() >= effectiveChance) {
			return 0;
		}
		int maxBonus = (tier == HayloTier.STRAW) ? 1 : 2;
		int bonus = 1 + (maxBonus > 1 && golem.getRandom().nextBoolean() ? 1 : 0);
		return Math.min(bonus, maxAge - 1);
	}

	public static void spawnBlessingParticles(ServerLevel level, BlockPos pos) {
		level.sendParticles(
				ParticleTypes.HAPPY_VILLAGER,
				pos.getX() + 0.5,
				pos.getY() + 0.35,
				pos.getZ() + 0.5,
				6,
				0.25,
				0.15,
				0.25,
				0.02
		);
	}

	/**
	 * Tracks temporarily ignored packed block positions with progressive backoff
	 * so golems do not pace endlessly against fenced-off crops or spots.
	 */
	public static final class ProgressiveLongIgnore {
		private final Map<Long, Long> expiry = new HashMap<>();
		private final Map<Long, Integer> strikes = new HashMap<>();

		public void ignore(long packedPos, long now) {
			int strike = Math.min(this.strikes.getOrDefault(packedPos, 0), BACKOFF_TICKS.length - 1);
			this.expiry.put(packedPos, now + BACKOFF_TICKS[strike]);
			this.strikes.put(packedPos, strike + 1);
		}

		public boolean isIgnored(long packedPos) {
			return !this.expiry.isEmpty() && this.expiry.containsKey(packedPos);
		}

		public void prune(long now) {
			if (this.expiry.isEmpty()) {
				return;
			}
			this.expiry.entrySet().removeIf(entry -> entry.getValue() <= now);
			if (this.strikes.size() > 64) {
				this.strikes.keySet().retainAll(this.expiry.keySet());
			}
		}
	}
}
