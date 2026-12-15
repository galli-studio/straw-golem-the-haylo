package dev.strawgolem.haylo.entity.ai;

import dev.strawgolem.haylo.config.ModConfig;
import dev.strawgolem.haylo.entity.GolemIdleEmote;
import dev.strawgolem.haylo.entity.StrawGolemEntity;
import dev.strawgolem.haylo.registry.GolemSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.golem.AbstractGolem;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;

/**
 * Gives the Straw Golem cozy night-light resting (arranged in a personal-space circle around lights!),
 * respectful Iron Golem greetings, and harmless daytime idle antics (modifies 0 blocks!).
 */
public class StrawGolemIdlePersonalityGoal extends Goal {
	private final StrawGolemEntity golem;

	private GolemIdleEmote activeEmote = GolemIdleEmote.NONE;
	@Nullable
	private BlockPos targetWalkPos;
	@Nullable
	private BlockPos lookBlockPos;
	@Nullable
	private Entity waveTarget;

	private int cooldownTicks;
	private int emoteTicksRemaining = 0;
	private int walkTicks = 0;

	public StrawGolemIdlePersonalityGoal(StrawGolemEntity golem) {
		this.golem = golem;
		// Spread initial idle timing randomly so loaded herds never emote in unison!
		this.cooldownTicks = 25 + golem.getRandom().nextInt(140);
		this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	@Override
	public boolean canUse() {
		if (!ModConfig.get().idlePersonalityEnabled) {
			return false;
		}
		if (this.golem.isInteractingWithPlayer()
				|| this.golem.isPouting()
				|| this.golem.isShivering()
				|| this.golem.isLeashed()) {
			return false;
		}
		if (this.cooldownTicks > 0) {
			this.cooldownTicks--;
			return false;
		}

		// Even in Strawng Mode: share a friendly bro-nod with a nearby Iron Golem!
		if (this.golem.isPowerMode()) {
			IronGolem ironBuddy = findNearbyIronGolem();
			if (ironBuddy != null && this.golem.getRandom().nextFloat() < 0.5F) {
				this.activeEmote = GolemIdleEmote.WAVE;
				this.waveTarget = ironBuddy;
				this.emoteTicksRemaining = 50;
				return true;
			}
			this.cooldownTicks = 120;
			return false;
		}

		// Nighttime: strongly prefer cozy campfire seating around warm light sources (~75-85% of idle golems!)
		if (this.golem.level().isDarkOutside()) {
			List<BlockPos> lights = findNearbyCozyLights();
			for (BlockPos lightPos : lights) {
				BlockPos seatPos = findFreeSeatAround(lightPos);
				if (seatPos != null) {
					this.activeEmote = GolemIdleEmote.NAP_BY_LIGHT;
					this.targetWalkPos = seatPos;
					this.lookBlockPos = lightPos;
					this.emoteTicksRemaining = 420 + this.golem.getRandom().nextInt(380); // 21-40s cozy rest!
					return true;
				}
			}
			// If lights exist nearby but spots were temporarily busy, retry quickly instead of wandering away
			if (!lights.isEmpty()) {
				this.cooldownTicks = 40 + this.golem.getRandom().nextInt(40);
				return false;
			}
		}

		// Respectful salute to a nearby Iron Golem, or friendly wave to a player / fellow Straw Golem!
		LivingEntity nearbyFriend = findNearbyFriend();
		if (nearbyFriend != null && this.golem.getRandom().nextFloat() < 0.45F) {
			this.activeEmote = GolemIdleEmote.WAVE;
			this.waveTarget = nearbyFriend;
			this.emoteTicksRemaining = 65 + this.golem.getRandom().nextInt(35);
			return true;
		}

		// Admire a nearby flower or growing crop
		BlockPos flowerOrCrop = findNearbyFlowerOrCrop();
		if (flowerOrCrop != null && this.golem.getRandom().nextFloat() < 0.55F) {
			this.activeEmote = GolemIdleEmote.ADMIRE_PLANT;
			this.targetWalkPos = flowerOrCrop;
			this.lookBlockPos = flowerOrCrop;
			this.emoteTicksRemaining = 80 + this.golem.getRandom().nextInt(50);
			return true;
		}

		// Joyful little pirouette dance!
		this.activeEmote = GolemIdleEmote.PIROUETTE;
		this.emoteTicksRemaining = 60 + this.golem.getRandom().nextInt(30);
		return true;
	}

	@Override
	public boolean canContinueToUse() {
		if (!ModConfig.get().idlePersonalityEnabled
				|| this.golem.isInteractingWithPlayer()
				|| this.golem.isPouting()
				|| this.golem.isShivering()
				|| this.golem.isLeashed()) {
			return false;
		}
		if (this.golem.isPowerMode() && this.activeEmote != GolemIdleEmote.WAVE) {
			return false;
		}
		if (this.activeEmote == GolemIdleEmote.NAP_BY_LIGHT && !this.golem.level().isDarkOutside()) {
			return false;
		}
		return this.emoteTicksRemaining > 0 && this.walkTicks < 180;
	}

	@Override
	public void start() {
		this.walkTicks = 0;
		if (this.targetWalkPos != null) {
			this.golem.getNavigation().moveTo(
					this.targetWalkPos.getX() + 0.5,
					this.targetWalkPos.getY(),
					this.targetWalkPos.getZ() + 0.5,
					0.85
			);
		} else {
			this.golem.setIdleEmote(this.activeEmote);
			if (this.activeEmote == GolemIdleEmote.WAVE) {
				if (this.waveTarget instanceof StrawGolemEntity fellow) {
					fellow.triggerWaveBack(this.golem);
				} else if (this.waveTarget instanceof IronGolem ironGolem) {
					ironGolem.getLookControl().setLookAt(this.golem, 30.0F, 30.0F);
				}
			}
		}
	}

	@Override
	public void stop() {
		this.golem.setIdleEmote(GolemIdleEmote.NONE);
		this.golem.getNavigation().stop();
		this.activeEmote = GolemIdleEmote.NONE;
		this.targetWalkPos = null;
		this.lookBlockPos = null;
		this.waveTarget = null;
		this.cooldownTicks = this.golem.level().isDarkOutside()
				? 25 + this.golem.getRandom().nextInt(55)
				: 240 + this.golem.getRandom().nextInt(260);
	}

	@Override
	public void tick() {
		if (this.targetWalkPos != null) {
			Vec3 walkTarget = Vec3.atBottomCenterOf(this.targetWalkPos);
			double reachSq = this.activeEmote == GolemIdleEmote.NAP_BY_LIGHT ? 0.75 * 0.75 : 1.9 * 1.9;
			if (this.golem.distanceToSqr(walkTarget) > reachSq) {
				this.walkTicks++;
				Vec3 lookAt = this.lookBlockPos != null ? Vec3.atCenterOf(this.lookBlockPos) : walkTarget;
				this.golem.getLookControl().setLookAt(lookAt.x, lookAt.y, lookAt.z);
				if (this.walkTicks % 20 == 0 || this.golem.getNavigation().isDone()) {
					this.golem.getNavigation().moveTo(walkTarget.x, this.targetWalkPos.getY(), walkTarget.z, 0.85);
				}
				return;
			}
			// Arrived at our personal seat/flower!
			this.golem.getNavigation().stop();
			Vec3 lookAt = this.lookBlockPos != null ? Vec3.atCenterOf(this.lookBlockPos) : walkTarget;
			this.golem.getLookControl().setLookAt(lookAt.x, lookAt.y, lookAt.z);
			if (this.golem.getIdleEmote() != this.activeEmote) {
				this.golem.setIdleEmote(this.activeEmote);
			}
		} else {
			if (this.golem.getIdleEmote() != this.activeEmote) {
				this.golem.setIdleEmote(this.activeEmote);
			}
		}

		this.emoteTicksRemaining--;

		switch (this.activeEmote) {
			case WAVE -> {
				if (this.waveTarget != null && this.waveTarget.isAlive()) {
					this.golem.getLookControl().setLookAt(this.waveTarget, 30.0F, 30.0F);
					if (this.waveTarget instanceof IronGolem ironGolem) {
						ironGolem.getLookControl().setLookAt(this.golem, 20.0F, 20.0F);
					}
				}
				if (this.emoteTicksRemaining % 24 == 0 && this.golem.level() instanceof ServerLevel serverLevel) {
					serverLevel.sendParticles(
							ParticleTypes.HAPPY_VILLAGER,
							this.golem.getX(),
							this.golem.getY() + this.golem.getBbHeight() + 0.1,
							this.golem.getZ(),
							2,
							0.2,
							0.1,
							0.2,
							0.02
					);
				}
			}
			case PIROUETTE -> {
				if (this.emoteTicksRemaining % 25 == 0 && this.golem.level() instanceof ServerLevel serverLevel) {
					serverLevel.sendParticles(
							ParticleTypes.NOTE,
							this.golem.getX(),
							this.golem.getY() + this.golem.getBbHeight() + 0.25,
							this.golem.getZ(),
							1,
							0.15,
							0.05,
							0.15,
							0.0
					);
					this.golem.playSound(GolemSounds.grassStep(), 0.12F, 1.4F + this.golem.getRandom().nextFloat() * 0.25F);
				}
			}
			case ADMIRE_PLANT -> {
				if (this.emoteTicksRemaining % 30 == 0 && this.lookBlockPos != null && this.golem.level() instanceof ServerLevel serverLevel) {
					serverLevel.sendParticles(
							ParticleTypes.HAPPY_VILLAGER,
							this.lookBlockPos.getX() + 0.5,
							this.lookBlockPos.getY() + 0.4,
							this.lookBlockPos.getZ() + 0.5,
							2,
							0.15,
							0.1,
							0.15,
							0.01
					);
				}
			}
			case NAP_BY_LIGHT -> {
				if (this.emoteTicksRemaining % 45 == 0 && this.golem.level() instanceof ServerLevel serverLevel) {
					serverLevel.sendParticles(
							ParticleTypes.WAX_OFF,
							this.golem.getX(),
							this.golem.getY() + this.golem.getBbHeight() + 0.05,
							this.golem.getZ(),
							1,
							0.15,
							0.08,
							0.15,
							0.01
					);
				}
			}
			case NONE -> {
			}
		}
	}

	private List<BlockPos> findNearbyCozyLights() {
		Level level = this.golem.level();
		BlockPos center = this.golem.getHomePos() != null ? this.golem.getHomePos() : this.golem.blockPosition();
		BlockPos golemPos = this.golem.blockPosition();

		int minX = center.getX() - 10;
		int maxX = center.getX() + 10;
		int minY = Math.max(level.getMinY(), center.getY() - 2);
		int maxY = Math.min(level.getMaxY(), center.getY() + 3);
		int minZ = center.getZ() - 10;
		int maxZ = center.getZ() + 10;

		int minChunkX = SectionPos.blockToSectionCoord(minX);
		int maxChunkX = SectionPos.blockToSectionCoord(maxX);
		int minChunkZ = SectionPos.blockToSectionCoord(minZ);
		int maxChunkZ = SectionPos.blockToSectionCoord(maxZ);
		int minSecY = SectionPos.blockToSectionCoord(minY);
		int maxSecY = SectionPos.blockToSectionCoord(maxY);

		List<BlockPos> lights = new ArrayList<>();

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
						int ly = y & 15;
						for (int x = chunkMinX; x <= chunkMaxX; x++) {
							int lx = x & 15;
							for (int z = chunkMinZ; z <= chunkMaxZ; z++) {
								BlockState state = section.getBlockState(lx, ly, z & 15);
								if (state.getLightEmission() >= 10 && !isHazardousLight(state)) {
									lights.add(new BlockPos(x, y, z));
								}
							}
						}
					}
				}
			}
		}
		if (lights.size() > 1) {
			lights.sort(Comparator.comparingDouble(pos -> pos.distSqr(golemPos)));
			if (lights.size() > 4) {
				return lights.subList(0, 4);
			}
		}
		return lights;
	}

	private static boolean isHazardousLight(BlockState state) {
		return state.is(Blocks.LAVA)
				|| state.is(Blocks.FIRE)
				|| state.is(Blocks.SOUL_FIRE)
				|| state.is(Blocks.MAGMA_BLOCK);
	}

	private static boolean isHazardousFloor(BlockState state) {
		return isHazardousLight(state)
				|| state.is(Blocks.CAMPFIRE)
				|| state.is(Blocks.SOUL_CAMPFIRE)
				|| state.is(Blocks.CACTUS)
				|| state.is(Blocks.SWEET_BERRY_BUSH);
	}

	/**
	 * Picks an unoccupied walkable spot in concentric campfire rings (radius 1..4) around the light
	 * source so large herds of Straw Golems can comfortably gather & sit around torches at night!
	 */
	@Nullable
	private BlockPos findFreeSeatAround(BlockPos lightPos) {
		Level level = this.golem.level();
		int[][][] rings = {
				// Inner cozy ring (radius 1..2)
				{
						{1, 1}, {-1, 1}, {1, -1}, {-1, -1},
						{2, 0}, {-2, 0}, {0, 2}, {0, -2},
						{2, 1}, {-2, 1}, {2, -1}, {-2, -1},
						{1, 2}, {-1, 2}, {1, -2}, {-1, -2}
				},
				// Middle campfire ring (radius 2..3)
				{
						{3, 0}, {-3, 0}, {0, 3}, {0, -3},
						{2, 2}, {-2, 2}, {2, -2}, {-2, -2},
						{3, 1}, {-3, 1}, {3, -1}, {-3, -1},
						{1, 3}, {-1, 3}, {1, -3}, {-1, -3}
				},
				// Outer ring for large herds (radius 3..4)
				{
						{4, 0}, {-4, 0}, {0, 4}, {0, -4},
						{3, 2}, {-3, 2}, {3, -2}, {-3, -2},
						{2, 3}, {-2, 3}, {2, -3}, {-2, -3},
						{3, 3}, {-3, 3}, {3, -3}, {-3, -3}
				}
		};
		for (int[][] ringOffsets : rings) {
			int start = Math.floorMod(this.golem.getId() * 5 + this.golem.getRandom().nextInt(ringOffsets.length), ringOffsets.length);
			for (int i = 0; i < ringOffsets.length; i++) {
				int[] off = ringOffsets[(start + i) % ringOffsets.length];
				for (int dy = -1; dy <= 1; dy++) {
					BlockPos candidate = lightPos.offset(off[0], dy, off[1]);
					BlockState floor = level.getBlockState(candidate.below());
					if (!level.getBlockState(candidate).isAir()
							|| !level.getBlockState(candidate.above()).isAir()
							|| !floor.isSolidRender()
							|| isHazardousFloor(floor)) {
						continue;
					}
					// Cozy personal space (0.95 blocks) - fits many golems around one torch without overlapping!
					AABB spotBox = AABB.ofSize(Vec3.atCenterOf(candidate), 0.95, 1.4, 0.95);
					List<StrawGolemEntity> others = level.getEntitiesOfClass(
							StrawGolemEntity.class,
							spotBox,
							other -> other != this.golem && other.isAlive()
					);
					if (others.isEmpty()) {
						return candidate.immutable();
					}
				}
			}
		}
		return null;
	}

	@Nullable
	private BlockPos findNearbyFlowerOrCrop() {
		Level level = this.golem.level();
		BlockPos origin = this.golem.blockPosition();
		for (int attempt = 0; attempt < 16; attempt++) {
			BlockPos pos = origin.offset(
					this.golem.getRandom().nextInt(11) - 5,
					this.golem.getRandom().nextInt(3) - 1,
					this.golem.getRandom().nextInt(11) - 5
			);
			BlockState state = level.getBlockState(pos);
			if (state.is(BlockTags.FLOWERS) || state.getBlock() instanceof CropBlock) {
				return pos.immutable();
			}
		}
		return null;
	}

	@Nullable
	private IronGolem findNearbyIronGolem() {
		List<IronGolem> golems = this.golem.level().getEntitiesOfClass(
				IronGolem.class,
				this.golem.getBoundingBox().inflate(7.0),
				LivingEntity::isAlive
		);
		return golems.isEmpty() ? null : golems.get(0);
	}

	@Nullable
	private LivingEntity findNearbyFriend() {
		// Prioritize Iron Golems for that classic respectful interaction!
		IronGolem iron = findNearbyIronGolem();
		if (iron != null) {
			return iron;
		}
		List<LivingEntity> candidates = this.golem.level().getEntitiesOfClass(
				LivingEntity.class,
				this.golem.getBoundingBox().inflate(7.0),
				e -> e != this.golem && e.isAlive() && (e instanceof Player || e instanceof AbstractGolem)
		);
		if (candidates.isEmpty()) {
			return null;
		}
		return candidates.get(this.golem.getRandom().nextInt(candidates.size()));
	}
}
