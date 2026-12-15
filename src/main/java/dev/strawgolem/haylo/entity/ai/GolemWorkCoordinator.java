package dev.strawgolem.haylo.entity.ai;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Lightweight per-dimension coordinator using packed long BlockPos keys so multiple Straw Golems
 * working on the same farm divide ripe crops cleanly with minimal GC and map overhead.
 */
public final class GolemWorkCoordinator {
	private static final long CLAIM_TTL_TICKS = 160L;

	private record Claim(int golemId, long expiresAtTick) {
	}

	private static final Map<ResourceKey<Level>, Map<Long, Claim>> CROP_CLAIMS = new ConcurrentHashMap<>();

	private GolemWorkCoordinator() {
	}

	public static boolean isClaimedByOther(Level level, BlockPos pos, int golemId) {
		return isClaimedByOther(level, pos.asLong(), golemId);
	}

	public static boolean isClaimedByOther(Level level, long packedPos, int golemId) {
		Map<Long, Claim> dimClaims = CROP_CLAIMS.get(level.dimension());
		if (dimClaims == null || dimClaims.isEmpty()) {
			return false;
		}
		Claim existing = dimClaims.get(packedPos);
		if (existing == null) {
			return false;
		}
		long now = level.getGameTime();
		if (existing.expiresAtTick() <= now) {
			dimClaims.remove(packedPos, existing);
			return false;
		}
		return existing.golemId() != golemId;
	}

	public static boolean claimCrop(Level level, BlockPos pos, int golemId) {
		Map<Long, Claim> dimClaims = CROP_CLAIMS.computeIfAbsent(level.dimension(), k -> new ConcurrentHashMap<>());
		long now = level.getGameTime();
		long key = pos.asLong();

		Claim existing = dimClaims.get(key);
		if (existing != null && existing.expiresAtTick() > now && existing.golemId() != golemId) {
			return false;
		}
		dimClaims.put(key, new Claim(golemId, now + CLAIM_TTL_TICKS));
		return true;
	}

	public static void refreshClaim(Level level, BlockPos pos, int golemId) {
		Map<Long, Claim> dimClaims = CROP_CLAIMS.get(level.dimension());
		if (dimClaims == null || dimClaims.isEmpty()) {
			return;
		}
		long key = pos.asLong();
		Claim existing = dimClaims.get(key);
		if (existing != null && existing.golemId() == golemId) {
			dimClaims.put(key, new Claim(golemId, level.getGameTime() + CLAIM_TTL_TICKS));
		}
	}

	public static void releaseCrop(Level level, BlockPos pos, int golemId) {
		Map<Long, Claim> dimClaims = CROP_CLAIMS.get(level.dimension());
		if (dimClaims == null || dimClaims.isEmpty()) {
			return;
		}
		long key = pos.asLong();
		Claim existing = dimClaims.get(key);
		if (existing != null && existing.golemId() == golemId) {
			dimClaims.remove(key, existing);
		}
	}

	public static void releaseAllForGolem(Level level, int golemId) {
		Map<Long, Claim> dimClaims = CROP_CLAIMS.get(level.dimension());
		if (dimClaims == null || dimClaims.isEmpty()) {
			return;
		}
		dimClaims.entrySet().removeIf(entry -> entry.getValue().golemId() == golemId);
	}

	public static void clearAll() {
		CROP_CLAIMS.clear();
	}
}
