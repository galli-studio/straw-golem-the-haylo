package dev.strawgolem.haylo.entity;

import com.mojang.serialization.Codec;
import dev.strawgolem.haylo.StrawGolemHayloMod;
import dev.strawgolem.haylo.config.ModConfig;
import dev.strawgolem.haylo.entity.ai.GolemWorkCoordinator;
import dev.strawgolem.haylo.entity.ai.StrawGolemDeliverGoal;
import dev.strawgolem.haylo.entity.ai.StrawGolemEatGoal;
import dev.strawgolem.haylo.entity.ai.StrawGolemHarvestGoal;
import dev.strawgolem.haylo.entity.ai.StrawGolemIdlePersonalityGoal;
import dev.strawgolem.haylo.entity.ai.StrawGolemPlantGoal;
import dev.strawgolem.haylo.entity.ai.StrawGolemReturnHomeGoal;
import dev.strawgolem.haylo.entity.ai.StrawGolemShelterGoal;
import dev.strawgolem.haylo.item.HayloItem;
import dev.strawgolem.haylo.menu.StrawGolemMenu;
import dev.strawgolem.haylo.network.GolemSyncPayload;
import dev.strawgolem.haylo.network.ModNetworking;
import dev.strawgolem.haylo.registry.GolemCompatRegistry;
import dev.strawgolem.haylo.registry.GolemSounds;
import dev.strawgolem.haylo.registry.ModAdvancements;
import dev.strawgolem.haylo.registry.ModItems;
import dev.strawgolem.haylo.registry.ModTags;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.cow.AbstractCow;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.entity.animal.golem.AbstractGolem;
import net.minecraft.world.entity.animal.rabbit.Rabbit;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public class StrawGolemEntity extends AbstractGolem {
	public static final int MAX_HUNGER = 20;
	public static final int CARRY_SLOTS = 4;

	private static final EntityDimensions NORMAL_DIMENSIONS =
			EntityDimensions.scalable(0.6F, 0.95F).withEyeHeight(0.75F);
	private static final EntityDimensions STRAWNG_DIMENSIONS =
			EntityDimensions.scalable(0.95F, 1.95F).withEyeHeight(1.72F);

	private static final Identifier POWER_MODE_HEALTH_MODIFIER_ID =
			Identifier.fromNamespaceAndPath(StrawGolemHayloMod.MOD_ID, "power_mode_health");
	private static final Identifier POWER_MODE_ATTACK_MODIFIER_ID =
			Identifier.fromNamespaceAndPath(StrawGolemHayloMod.MOD_ID, "power_mode_attack");
	private static final Identifier POWER_MODE_KB_MODIFIER_ID =
			Identifier.fromNamespaceAndPath(StrawGolemHayloMod.MOD_ID, "power_mode_knockback_resistance");
	private static final Identifier HEART_CORE_SPEED_MODIFIER_ID =
			Identifier.fromNamespaceAndPath(StrawGolemHayloMod.MOD_ID, "heart_core_speed");
	private static final Identifier HEART_CORE_KB_MODIFIER_ID =
			Identifier.fromNamespaceAndPath(StrawGolemHayloMod.MOD_ID, "heart_core_knockback_resistance");

	private static final EntityDataAccessor<Integer> DATA_HUNGER =
			SynchedEntityData.defineId(StrawGolemEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Boolean> DATA_POUTING =
			SynchedEntityData.defineId(StrawGolemEntity.class, EntityDataSerializers.BOOLEAN);
	private static final EntityDataAccessor<Integer> DATA_POWER_MODE_TICKS =
			SynchedEntityData.defineId(StrawGolemEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Byte> DATA_HEART_CORE =
			SynchedEntityData.defineId(StrawGolemEntity.class, EntityDataSerializers.BYTE);
	private static final EntityDataAccessor<Byte> DATA_HAYLO_TIER =
			SynchedEntityData.defineId(StrawGolemEntity.class, EntityDataSerializers.BYTE);
	private static final EntityDataAccessor<ItemStack> DATA_CARRIED_ITEM =
			SynchedEntityData.defineId(StrawGolemEntity.class, EntityDataSerializers.ITEM_STACK);
	private static final EntityDataAccessor<Boolean> DATA_SHIVERING =
			SynchedEntityData.defineId(StrawGolemEntity.class, EntityDataSerializers.BOOLEAN);
	private static final EntityDataAccessor<Boolean> DATA_HARVESTING =
			SynchedEntityData.defineId(StrawGolemEntity.class, EntityDataSerializers.BOOLEAN);
	private static final EntityDataAccessor<Boolean> DATA_STORAGE_FULL =
			SynchedEntityData.defineId(StrawGolemEntity.class, EntityDataSerializers.BOOLEAN);
	private static final EntityDataAccessor<Integer> DATA_ATTACK_ANIM_TICKS =
			SynchedEntityData.defineId(StrawGolemEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<BlockPos> DATA_HOME_POS =
			SynchedEntityData.defineId(StrawGolemEntity.class, EntityDataSerializers.BLOCK_POS);
	private static final EntityDataAccessor<Boolean> DATA_HAS_HOME =
			SynchedEntityData.defineId(StrawGolemEntity.class, EntityDataSerializers.BOOLEAN);
	private static final EntityDataAccessor<Integer> DATA_CARRIED_COUNT =
			SynchedEntityData.defineId(StrawGolemEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Byte> DATA_IDLE_EMOTE =
			SynchedEntityData.defineId(StrawGolemEntity.class, EntityDataSerializers.BYTE);
	private static final EntityDataAccessor<Boolean> DATA_GLOWING_EYES =
			SynchedEntityData.defineId(StrawGolemEntity.class, EntityDataSerializers.BOOLEAN);

	private final NonNullList<ItemStack> carryInventory = NonNullList.withSize(CARRY_SLOTS, ItemStack.EMPTY);
	private final NonNullList<ItemStack> equipmentInventory = NonNullList.withSize(StrawGolemMenu.GOLEM_SLOT_COUNT, ItemStack.EMPTY);
	private final Set<Identifier> disabledCrops = new HashSet<>();
	private final Set<Identifier> disabledContainers = new HashSet<>();
	private final Set<Block> disabledCropBlocks = Collections.newSetFromMap(new IdentityHashMap<>());
	private final Set<Block> disabledContainerBlocks = Collections.newSetFromMap(new IdentityHashMap<>());

	private boolean allowWheat = true;
	private boolean allowApple = false;
	private boolean allowGoldenApple = false;

	private float hungerTickAccumulator = 0.0F;
	private int regenTickCounter = 0;
	private int animalNibbleCooldown;
	private boolean wasPowerMode = false;
	private boolean wasLeashed = false;
	private long lastNoCropFoundTick = -1000L;
	private long lastPowerModeEndTick = -1000L;

	private int waveBackTicks = 0;
	@Nullable
	private Vec3 waveBackLookTarget;

	@Nullable
	private Player interactingPlayer;
	@Nullable
	private UUID ownerUuid;

	public StrawGolemEntity(EntityType<? extends AbstractGolem> entityType, Level level) {
		super(entityType, level);
		this.animalNibbleCooldown = 80 + this.random.nextInt(200);
		this.setPathfindingMalus(PathType.WATER, 8.0F);
		this.setPathfindingMalus(PathType.WATER_BORDER, 2.0F);
		this.setPathfindingMalus(PathType.FIRE, 16.0F);
		this.setPathfindingMalus(PathType.FIRE_IN_NEIGHBOR, 8.0F);
		AttributeInstance maxHealthAttr = this.getAttribute(Attributes.MAX_HEALTH);
		if (maxHealthAttr != null) {
			maxHealthAttr.setBaseValue(ModConfig.get().golemBaseMaxHealth);
			this.setHealth(this.getMaxHealth());
		}
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Mob.createMobAttributes()
				.add(Attributes.MAX_HEALTH, 12.0)
				.add(Attributes.MOVEMENT_SPEED, 0.25)
				.add(Attributes.ATTACK_DAMAGE, 2.0)
				.add(Attributes.KNOCKBACK_RESISTANCE, 0.0)
				.add(Attributes.SCALE, 1.0)
				.add(Attributes.FOLLOW_RANGE, 32.0)
				.add(Attributes.TEMPT_RANGE, 10.0);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(DATA_HUNGER, MAX_HUNGER);
		builder.define(DATA_POUTING, false);
		builder.define(DATA_POWER_MODE_TICKS, 0);
		builder.define(DATA_HEART_CORE, (byte) HeartCoreType.NONE.id());
		builder.define(DATA_HAYLO_TIER, (byte) HayloTier.NONE.id());
		builder.define(DATA_CARRIED_ITEM, ItemStack.EMPTY);
		builder.define(DATA_SHIVERING, false);
		builder.define(DATA_HARVESTING, false);
		builder.define(DATA_STORAGE_FULL, false);
		builder.define(DATA_ATTACK_ANIM_TICKS, 0);
		builder.define(DATA_HOME_POS, BlockPos.ZERO);
		builder.define(DATA_HAS_HOME, false);
		builder.define(DATA_CARRIED_COUNT, 0);
		builder.define(DATA_IDLE_EMOTE, (byte) GolemIdleEmote.NONE.id());
		builder.define(DATA_GLOWING_EYES, false);
	}

	@Override
	protected EntityDimensions getDefaultDimensions(Pose pose) {
		return this.isPowerMode() ? STRAWNG_DIMENSIONS : NORMAL_DIMENSIONS;
	}

	@Override
	public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
		super.onSyncedDataUpdated(key);
		if (DATA_POWER_MODE_TICKS.equals(key)) {
			boolean nowPower = this.isPowerMode();
			if (nowPower != this.wasPowerMode) {
				this.wasPowerMode = nowPower;
				this.refreshDimensions();
			}
		}
	}

	@Override
	protected void registerGoals() {
		this.goalSelector.addGoal(0, new FloatGoal(this));

		// In Power Mode ("Strawng Golem"), fight back against monsters instead of fleeing!
		this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.2, true) {
			@Override
			public boolean canUse() {
				return !StrawGolemEntity.this.isInteractingWithPlayer()
						&& StrawGolemEntity.this.isPowerMode()
						&& super.canUse();
			}

			@Override
			public boolean canContinueToUse() {
				return !StrawGolemEntity.this.isInteractingWithPlayer()
						&& StrawGolemEntity.this.isPowerMode()
						&& super.canContinueToUse();
			}
		});

		// Normally shy: panic when hit & flee from nearby monsters
		this.goalSelector.addGoal(1, new PanicGoal(this, 1.35) {
			@Override
			public boolean canUse() {
				return !StrawGolemEntity.this.isInteractingWithPlayer()
						&& !StrawGolemEntity.this.isPowerMode()
						&& super.canUse();
			}

			@Override
			public boolean canContinueToUse() {
				return !StrawGolemEntity.this.isInteractingWithPlayer()
						&& !StrawGolemEntity.this.isPowerMode()
						&& super.canContinueToUse();
			}
		});
		this.goalSelector.addGoal(2, new AvoidEntityGoal<>(this, Monster.class, 7.0F, 1.0, 1.35) {
			@Override
			public boolean canUse() {
				return !StrawGolemEntity.this.isInteractingWithPlayer()
						&& !StrawGolemEntity.this.isPowerMode()
						&& super.canUse();
			}

			@Override
			public boolean canContinueToUse() {
				return !StrawGolemEntity.this.isInteractingWithPlayer()
						&& !StrawGolemEntity.this.isPowerMode()
						&& super.canContinueToUse();
			}
		});

		// Core survival & farming loop
		this.goalSelector.addGoal(2, new StrawGolemEatGoal(this));
		this.goalSelector.addGoal(3, new StrawGolemDeliverGoal(this));
		this.goalSelector.addGoal(4, new StrawGolemHarvestGoal(this));
		this.goalSelector.addGoal(5, new StrawGolemPlantGoal(this));
		this.goalSelector.addGoal(6, new StrawGolemReturnHomeGoal(this));
		this.goalSelector.addGoal(7, new StrawGolemShelterGoal(this));

		// Personality: loves players holding apples! (higher priority than idle emotes)
		this.goalSelector.addGoal(7, new TemptGoal(
				this,
				1.05,
				stack -> stack.is(Items.APPLE) || stack.is(Items.GOLDEN_APPLE),
				false
		) {
			@Override
			public boolean canUse() {
				return !StrawGolemEntity.this.isInteractingWithPlayer()
						&& !StrawGolemEntity.this.isPouting()
						&& super.canUse();
			}

			@Override
			public boolean canContinueToUse() {
				return !StrawGolemEntity.this.isInteractingWithPlayer()
						&& !StrawGolemEntity.this.isPouting()
						&& super.canContinueToUse();
			}
		});
		this.goalSelector.addGoal(8, new StrawGolemIdlePersonalityGoal(this));

		// Gentle local strolling - stays cozy near home instead of wandering across the map!
		this.goalSelector.addGoal(9, new WaterAvoidingRandomStrollGoal(this, 0.75, 0.004F) {
			@Override
			public boolean canUse() {
				return !StrawGolemEntity.this.isInteractingWithPlayer()
						&& !StrawGolemEntity.this.isPouting()
						&& super.canUse();
			}

			@Override
			public boolean canContinueToUse() {
				return !StrawGolemEntity.this.isInteractingWithPlayer()
						&& !StrawGolemEntity.this.isPouting()
						&& super.canContinueToUse();
			}

			@Nullable
			@Override
			protected Vec3 getPosition() {
				BlockPos home = StrawGolemEntity.this.getHomePos();
				if (home != null) {
					double maxDist = ModConfig.get().strollRadiusFromHome;
					Vec3 homeVec = Vec3.atBottomCenterOf(home);
					if (StrawGolemEntity.this.distanceToSqr(homeVec) > maxDist * maxDist) {
						return DefaultRandomPos.getPosTowards(StrawGolemEntity.this, 8, 3, homeVec, Math.PI / 2.0);
					}
					Vec3 candidate = super.getPosition();
					if (candidate != null && candidate.distanceToSqr(homeVec) <= maxDist * maxDist) {
						return candidate;
					}
					return DefaultRandomPos.getPosTowards(StrawGolemEntity.this, 6, 3, homeVec, Math.PI / 2.0);
				}
				return super.getPosition();
			}
		});
		this.goalSelector.addGoal(10, new LookAtPlayerGoal(this, Player.class, 6.0F));
		this.goalSelector.addGoal(11, new RandomLookAroundGoal(this) {
			@Override
			public boolean canUse() {
				return !StrawGolemEntity.this.isInteractingWithPlayer() && super.canUse();
			}
		});

		// Targets only active during Golden Apple Power Mode (never provoke Creepers or retaliate against Players!)
		this.targetSelector.addGoal(1, new HurtByTargetGoal(this) {
			@Override
			public boolean canUse() {
				LivingEntity attacker = StrawGolemEntity.this.getLastHurtByMob();
				return StrawGolemEntity.this.isPowerMode()
						&& !(attacker instanceof Creeper)
						&& !(attacker instanceof Player)
						&& super.canUse();
			}
		});
		this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(
				this,
				Monster.class,
				10,
				true,
				false,
				(target, level) -> StrawGolemEntity.this.isPowerMode() && !(target instanceof Creeper)
		));
	}

	@Override
	public void aiStep() {
		super.aiStep();

		if (!this.level().isClientSide()) {
			tickHomeAnchor();
			tickInteractingPlayer();
			tickPowerMode();
			tickAttackAnim();
			tickWaveBack();
			tickRainShiver();
			tickHungerAndRegen();
			tickAnimalNibbling();
		} else {
			tickClientParticles();
		}
	}

	private void tickHomeAnchor() {
		if (!this.entityData.get(DATA_HAS_HOME)) {
			this.setHomePos(this.blockPosition());
		}
		boolean leashedNow = this.isLeashed();
		if (this.wasLeashed && !leashedNow) {
			this.setHomePosWithFeedback(this.blockPosition());
		}
		this.wasLeashed = leashedNow;
	}

	@Nullable
	public BlockPos getHomePos() {
		return this.entityData.get(DATA_HAS_HOME) ? this.entityData.get(DATA_HOME_POS) : null;
	}

	public void setHomePos(BlockPos pos) {
		this.entityData.set(DATA_HOME_POS, pos.immutable());
		this.entityData.set(DATA_HAS_HOME, true);
	}

	public void setHomePosWithFeedback(BlockPos pos) {
		this.setHomePos(pos);
		if (this.level() instanceof ServerLevel serverLevel) {
			double cx = pos.getX() + 0.5;
			double cy = pos.getY() + 0.25;
			double cz = pos.getZ() + 0.5;
			for (int i = 0; i < 8; i++) {
				double angle = (Math.PI * 2.0 * i) / 8.0;
				serverLevel.sendParticles(
						ParticleTypes.HAPPY_VILLAGER,
						cx + Math.cos(angle) * 0.75,
						cy,
						cz + Math.sin(angle) * 0.75,
						1,
						0.0,
						0.04,
						0.0,
						0.0
				);
			}
		}
	}

	public void markNoCropFound() {
		this.lastNoCropFoundTick = this.level().getGameTime();
	}

	public boolean recentlyFoundNoCrops() {
		return (this.level().getGameTime() - this.lastNoCropFoundTick) < 40L;
	}

	private void tickWaveBack() {
		if (this.waveBackTicks > 0) {
			this.waveBackTicks--;
			if (this.waveBackLookTarget != null) {
				this.getLookControl().setLookAt(this.waveBackLookTarget.x, this.waveBackLookTarget.y, this.waveBackLookTarget.z);
			}
			if (this.waveBackTicks == 0) {
				this.waveBackLookTarget = null;
				if (this.getIdleEmote() == GolemIdleEmote.WAVE) {
					this.setIdleEmote(GolemIdleEmote.NONE);
				}
			}
		}
	}

	public void triggerWaveBack(Entity friend) {
		if (this.isInteractingWithPlayer() || this.isPouting() || this.isPowerMode() || this.isHarvesting()) {
			return;
		}
		if (this.getIdleEmote() == GolemIdleEmote.NONE) {
			this.waveBackLookTarget = friend.getEyePosition();
			this.waveBackTicks = 55;
			this.setIdleEmote(GolemIdleEmote.WAVE);
		}
	}

	/**
	 * Bell roll-call: when a village bell rings on the farm, all Straw Golems look up,
	 * wave cheerfully, and briefly glow so you can easily find them in tall wheat!
	 */
	public void respondToBell(BlockPos bellPos) {
		this.waveBackLookTarget = Vec3.atCenterOf(bellPos);
		this.waveBackTicks = 60;
		if (!this.isPowerMode() && !this.isPouting()) {
			this.setIdleEmote(GolemIdleEmote.WAVE);
		}
		this.addEffect(new MobEffectInstance(MobEffects.GLOWING, 80, 0, false, false));
		if (this.level() instanceof ServerLevel serverLevel) {
			serverLevel.sendParticles(
					ParticleTypes.NOTE,
					this.getX(),
					this.getY() + this.getBbHeight() + 0.25,
					this.getZ(),
					2,
					0.15,
					0.1,
					0.15,
					0.0
			);
		}
	}

	// Politely slip past fellow Straw Golems without shoving - only gently separate if literally overlapping!
	@Override
	protected void doPush(Entity other) {
		if (other instanceof StrawGolemEntity) {
			double dx = this.getX() - other.getX();
			double dz = this.getZ() - other.getZ();
			double distSq = dx * dx + dz * dz;
			if (distSq < 0.48 * 0.48) {
				if (distSq < 0.0001) {
					dx = (this.getId() % 2 == 0 ? 1.0 : -1.0) * 0.05;
					dz = (this.getId() % 3 == 0 ? 1.0 : -1.0) * 0.05;
					distSq = dx * dx + dz * dz;
				}
				double dist = Math.sqrt(distSq);
				double nudge = 0.022;
				this.push((dx / dist) * nudge, 0.0, (dz / dist) * nudge);
			}
			return;
		}
		super.doPush(other);
	}

	@Override
	public void push(Entity other) {
		if (other instanceof StrawGolemEntity) {
			return;
		}
		super.push(other);
	}

	@Override
	public void remove(RemovalReason reason) {
		if (!this.level().isClientSide()) {
			GolemWorkCoordinator.releaseAllForGolem(this.level(), this.getId());
		}
		super.remove(reason);
	}

	private void tickInteractingPlayer() {
		if (this.interactingPlayer != null) {
			boolean stillValid = this.interactingPlayer.isAlive()
					&& this.interactingPlayer.containerMenu instanceof StrawGolemMenu menu
					&& menu.getEntityId() == this.getId()
					&& this.distanceToSqr(this.interactingPlayer) <= 64.0;
			if (!stillValid) {
				this.interactingPlayer = null;
			} else {
				this.getNavigation().stop();
				this.getLookControl().setLookAt(this.interactingPlayer, 30.0F, 30.0F);
			}
		}
	}

	public boolean isInteractingWithPlayer() {
		return this.interactingPlayer != null;
	}

	public boolean isInteractingPlayer(Player player) {
		return this.interactingPlayer == player;
	}

	public void setInteractingPlayer(@Nullable Player player) {
		this.interactingPlayer = player;
		if (player != null) {
			this.getNavigation().stop();
		}
	}

	private void tickPowerMode() {
		int powerTicks = this.getPowerModeTicks();
		if (powerTicks > 0) {
			this.setPowerModeTicks(powerTicks - 1);
			if (powerTicks - 1 == 0) {
				this.lastPowerModeEndTick = this.level().getGameTime();
				this.setTarget(null);
				this.refreshDynamicAttributes();
				this.refreshDimensions();
				if (this.level() instanceof ServerLevel serverLevel) {
					serverLevel.sendParticles(
							ParticleTypes.POOF,
							this.getX(),
							this.getY() + this.getBbHeight() * 0.5,
							this.getZ(),
							16,
							0.5,
							0.8,
							0.5,
							0.03
					);
				}
				this.playSound(GolemSounds.grassStep(), 1.0F, 1.3F);
			}
		}
	}

	private void tickAttackAnim() {
		int anim = this.getAttackAnimTicks();
		if (anim > 0) {
			this.setAttackAnimTicks(anim - 1);
		}
	}

	@Override
	public boolean doHurtTarget(ServerLevel level, Entity target) {
		this.setAttackAnimTicks(10);
		boolean hit = super.doHurtTarget(level, target);
		if (hit && this.isPowerMode()) {
			target.setDeltaMovement(target.getDeltaMovement().add(0.0, 0.42, 0.0));
			this.playSound(SoundEvents.IRON_GOLEM_ATTACK, 1.0F, 0.95F);
		}
		return hit;
	}

	private void tickRainShiver() {
		// Stagger rain checks across golems (every 10 ticks) to avoid 20x/sec heightmap/biome queries
		if ((this.tickCount + this.getId()) % 10 != 0) {
			return;
		}
		boolean exposedToRain = ModConfig.get().rainShiverEnabled
				&& !this.getHayloTier().rainProtected()
				&& this.level().isRainingAt(this.blockPosition());
		if (this.isShivering() != exposedToRain) {
			this.setShivering(exposedToRain);
		}
	}

	private void tickHungerAndRegen() {
		ModConfig cfg = ModConfig.get();
		if (cfg.hungerEnabled && this.getHunger() > 0) {
			float drainRate = this.getHayloTier().hungerDrainMultiplier();
			if (this.isShivering()) {
				drainRate *= 1.5F;
			}
			this.hungerTickAccumulator += drainRate;
			if (this.hungerTickAccumulator >= cfg.baseTicksPerHunger) {
				this.hungerTickAccumulator -= cfg.baseTicksPerHunger;
				this.setHunger(this.getHunger() - 1);
			}
		} else if (!cfg.hungerEnabled && this.getHunger() < MAX_HUNGER) {
			this.setHunger(MAX_HUNGER);
			this.setPouting(false);
		}
		if ((this.getHunger() > 0 || this.isPowerMode()) && this.isPouting()) {
			this.setPouting(false);
		}

		int minRegenHunger = this.isPowerMode() ? 14 : 18;
		if (this.getHunger() >= minRegenHunger && this.getHealth() < this.getMaxHealth()) {
			this.regenTickCounter++;
			int regenInterval;
			if (this.isPowerMode()) {
				regenInterval = this.getHeartCore() == HeartCoreType.GOLD ? 18 : 25;
			} else {
				regenInterval = this.getHeartCore() == HeartCoreType.GOLD ? 35 : 60;
			}
			if (this.regenTickCounter >= regenInterval) {
				this.regenTickCounter = 0;
				this.heal(1.0F);
				if (cfg.hungerEnabled) {
					this.hungerTickAccumulator += this.isPowerMode() ? 140.0F : 220.0F;
				}
			}
		} else {
			this.regenTickCounter = 0;
		}
	}

	private void tickAnimalNibbling() {
		if (!ModConfig.get().animalNibblingEnabled
				|| this.getHeartCore().preventsAnimalNibbling()
				|| this.isPowerMode()
				|| this.isInteractingWithPlayer()) {
			return;
		}
		if (this.animalNibbleCooldown > 0) {
			this.animalNibbleCooldown--;
			return;
		}
		this.animalNibbleCooldown = 160 + this.random.nextInt(140);

		if (!(this.level() instanceof ServerLevel serverLevel)) {
			return;
		}
		List<Animal> nearbyGrazers = serverLevel.getEntitiesOfClass(
				Animal.class,
				this.getBoundingBox().inflate(1.6),
				animal -> isGrazingHerbivore(animal) && hasUnobstructedNibblePath(serverLevel, animal)
		);
		if (!nearbyGrazers.isEmpty()) {
			Animal nibbler = nearbyGrazers.get(this.random.nextInt(nearbyGrazers.size()));
			nibbler.getLookControl().setLookAt(this);
			this.hurtServer(serverLevel, this.damageSources().mobAttack(nibbler), 1.0F);
			nibbler.playSound(SoundEvents.GENERIC_EAT.value(), 0.7F, 1.0F);
		}
	}

	private boolean hasUnobstructedNibblePath(ServerLevel level, Animal animal) {
		Vec3 from = new Vec3(animal.getX(), animal.getY() + animal.getBbHeight() * 0.55, animal.getZ());
		Vec3 to = new Vec3(this.getX(), this.getY() + this.getBbHeight() * 0.55, this.getZ());
		return level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, animal)).getType()
				== HitResult.Type.MISS;
	}

	private static boolean isGrazingHerbivore(Animal animal) {
		if (!animal.isAlive() || animal.isBaby()) {
			return false;
		}
		return animal instanceof AbstractCow
				|| animal instanceof Sheep
				|| animal instanceof AbstractHorse
				|| animal instanceof Goat
				|| animal instanceof Rabbit;
	}

	private void tickClientParticles() {
		if (this.getHayloTier().glowing() && this.random.nextInt(8) == 0) {
			this.level().addParticle(
					ParticleTypes.END_ROD,
					this.getX() + (this.random.nextDouble() - 0.5) * 0.45,
					this.getY() + this.getBbHeight() + 0.15,
					this.getZ() + (this.random.nextDouble() - 0.5) * 0.45,
					0.0,
					0.015,
					0.0
			);
		} else if (this.isPowerMode() && this.random.nextInt(7) == 0) {
			this.level().addParticle(
					ParticleTypes.WAX_ON,
					this.getX() + (this.random.nextDouble() - 0.5) * this.getBbWidth(),
					this.getY() + this.random.nextDouble() * this.getBbHeight(),
					this.getZ() + (this.random.nextDouble() - 0.5) * this.getBbWidth(),
					0.0,
					0.03,
					0.0
			);
		} else if (this.isPouting() && this.random.nextInt(25) == 0) {
			this.level().addParticle(
					ParticleTypes.SMOKE,
					this.getX(),
					this.getY() + this.getBbHeight() + 0.05,
					this.getZ(),
					0.0,
					0.02,
					0.0
			);
		} else if (this.isStorageFull() && this.random.nextInt(30) == 0) {
			this.level().addParticle(
					ParticleTypes.CLOUD,
					this.getX(),
					this.getY() + this.getBbHeight() + 0.15,
					this.getZ(),
					0.0,
					0.02,
					0.0
			);
		}

		// Visual low-HP indicator: gentle straw crumbs flake off below 50% health
		if (this.getHealth() < this.getMaxHealth() * 0.5F && this.random.nextInt(14) == 0) {
			this.level().addParticle(
					new BlockParticleOption(ParticleTypes.BLOCK, Blocks.HAY_BLOCK.defaultBlockState()),
					this.getX() + (this.random.nextDouble() - 0.5) * 0.4,
					this.getY() + this.random.nextDouble() * this.getBbHeight() * 0.7,
					this.getZ() + (this.random.nextDouble() - 0.5) * 0.4,
					0.0,
					-0.02,
					0.0
			);
		}
	}

	@Override
	protected InteractionResult mobInteract(Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);

		// Allow standard Vanilla Name Tags and Leads to work cleanly!
		if (!player.isShiftKeyDown() && (stack.is(Items.NAME_TAG) || stack.is(Items.LEAD))) {
			return super.mobInteract(player, hand);
		}

		// Quick hand-feed shortcut when NOT sneaking
		if (!player.isShiftKeyDown()) {
			if (stack.is(Items.ENCHANTED_GOLDEN_APPLE)) {
				if (!this.level().isClientSide()) {
					this.eatEnchantedGoldenApple();
					if (!player.getAbilities().instabuild) {
						stack.shrink(1);
					}
				}
				return InteractionResult.SUCCESS;
			}
			GolemFoodType handFood = GolemFoodType.fromItem(stack.getItem());
			if (handFood != null) {
				boolean needsFood = handFood == GolemFoodType.GOLDEN_APPLE
						|| this.getHunger() < MAX_HUNGER
						|| this.getHealth() < this.getMaxHealth()
						|| this.isPouting();
				if (needsFood) {
					if (!this.level().isClientSide()) {
						this.eatFood(handFood);
						if (!player.getAbilities().instabuild) {
							stack.shrink(1);
						}
					}
					return InteractionResult.SUCCESS;
				}
			}
		}

		// Open the Straw Golem menu (single-player lock like Vanilla Villagers)
		if (!this.level().isClientSide() && player instanceof ServerPlayer serverPlayer) {
			if (!this.canPlayerAccessMenu(serverPlayer)) {
				serverPlayer.sendOverlayMessage(Component.translatable("message.strawgolem_haylo.not_owner"));
				return InteractionResult.CONSUME;
			}
			if (this.interactingPlayer != null && this.interactingPlayer != serverPlayer) {
				return InteractionResult.CONSUME;
			}
			openGolemMenu(serverPlayer);
		}
		return InteractionResult.SUCCESS;
	}

	@Nullable
	public UUID getOwnerUuid() {
		return this.ownerUuid;
	}

	public void setOwnerUuid(@Nullable UUID ownerUuid) {
		this.ownerUuid = ownerUuid;
	}

	public boolean canPlayerAccessMenu(Player player) {
		if (!ModConfig.get().restrictMenuToOwner || this.ownerUuid == null) {
			return true;
		}
		if (this.ownerUuid.equals(player.getUUID()) || player.isCreative()) {
			return true;
		}
		return player instanceof ServerPlayer serverPlayer
				&& serverPlayer.permissions().hasPermission(Permissions.COMMANDS_MODERATOR);
	}

	public void openGolemMenu(ServerPlayer player) {
		this.setInteractingPlayer(player);
		player.openMenu(new ExtendedMenuProvider<Integer>() {
			@Override
			public Integer getScreenOpeningData(ServerPlayer serverPlayer) {
				return StrawGolemEntity.this.getId();
			}

			@Override
			public Component getDisplayName() {
				return StrawGolemEntity.this.getDisplayName();
			}

			@Override
			public AbstractContainerMenu createMenu(int syncId, Inventory playerInventory, Player p) {
				return new StrawGolemMenu(syncId, playerInventory, StrawGolemEntity.this.getId());
			}
		});
		ModNetworking.sendSync(player, this);
	}

	public void applySyncPayload(GolemSyncPayload payload) {
		this.allowWheat = payload.allowWheat();
		this.allowApple = payload.allowApple();
		this.allowGoldenApple = payload.allowGoldenApple();
		this.disabledContainers.clear();
		this.disabledContainers.addAll(payload.disabledContainers());
		this.disabledCrops.clear();
		this.disabledCrops.addAll(payload.disabledCrops());
		this.rebuildBlockFilterCaches();
	}

	public boolean isGoldenAppleOnlyDiet() {
		return this.allowGoldenApple && !this.allowWheat && !this.allowApple;
	}

	public void eatEnchantedGoldenApple() {
		this.setHunger(MAX_HUNGER);
		this.setPouting(false);
		this.hungerTickAccumulator = 0.0F;
		this.heal(8.0F);
		this.addEffect(new MobEffectInstance(MobEffects.SPEED, 20 * 30, 0, false, false));
		this.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 20 * 20, 1));
		if (ModConfig.get().powerModeEnabled) {
			this.activatePowerMode(ModConfig.get().powerModeDurationSeconds * 20 * 3);
		} else {
			this.playSound(SoundEvents.GENERIC_EAT.value(), 0.9F, 1.15F);
		}
	}

	public void eatFood(GolemFoodType food) {
		this.setHunger(Math.min(MAX_HUNGER, this.getHunger() + food.hungerRestore()));
		this.setPouting(false);
		this.hungerTickAccumulator = 0.0F;

		if (food.instantHeal() > 0.0F) {
			this.heal(food.instantHeal());
		}
		if (food.speedBoostTicks() > 0) {
			this.addEffect(new MobEffectInstance(MobEffects.SPEED, food.speedBoostTicks(), 0, false, false));
		}
		if (food.triggersPowerMode() && ModConfig.get().powerModeEnabled) {
			this.activatePowerMode(ModConfig.get().powerModeDurationSeconds * 20);
		} else {
			this.playSound(SoundEvents.GENERIC_EAT.value(), 0.85F, 1.25F);
			if (this.level() instanceof ServerLevel serverLevel) {
				serverLevel.sendParticles(
						ParticleTypes.HAPPY_VILLAGER,
						this.getX(),
						this.getY() + this.getBbHeight() * 0.7,
						this.getZ(),
						5,
						0.25,
						0.25,
						0.25,
						0.02
				);
			}
		}
	}

	public void activatePowerMode(int durationTicks) {
		boolean alreadyPowerMode = this.isPowerMode();
		boolean quietRefresh = alreadyPowerMode
				|| (this.isGoldenAppleOnlyDiet() && (this.level().getGameTime() - this.lastPowerModeEndTick) <= 200L);

		// Add remaining buffer when refreshing early so Golden Apple duration is never wasted!
		int nextDuration = alreadyPowerMode
				? Math.min(durationTicks + 240, this.getPowerModeTicks() + durationTicks)
				: Math.max(this.getPowerModeTicks(), durationTicks);
		this.setPowerModeTicks(nextDuration);

		if (quietRefresh) {
			if (!alreadyPowerMode) {
				this.setIdleEmote(GolemIdleEmote.NONE);
				this.refreshDynamicAttributes();
				this.refreshDimensions();
				this.heal(ModConfig.get().powerModeHealthBonus);
			}
			// Seamless, quiet extension (no loud fanfare spam for permanent Golden-Apple Strawng Golems!)
			this.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 120, 0, false, false));
			this.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, nextDuration, 1, false, false));
			this.playSound(SoundEvents.GENERIC_EAT.value(), 0.35F, 1.05F);
			if (this.level() instanceof ServerLevel serverLevel) {
				serverLevel.sendParticles(
						ParticleTypes.WAX_ON,
						this.getX(),
						this.getY() + 1.2,
						this.getZ(),
						4,
						0.3,
						0.4,
						0.3,
						0.02
				);
			}
			return;
		}

		// Initial transformation into Strawng Golem
		this.setIdleEmote(GolemIdleEmote.NONE);
		this.refreshDynamicAttributes();
		this.refreshDimensions();
		this.heal(ModConfig.get().powerModeHealthBonus);
		this.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 1));
		this.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, durationTicks, 1));

		// Layered transformation sound
		this.playSound(SoundEvents.BEACON_POWER_SELECT, 0.8F, 0.78F);
		this.playSound(SoundEvents.IRON_GOLEM_REPAIR, 0.9F, 0.85F);
		this.playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.7F, 1.15F);

		if (this.level() instanceof ServerLevel serverLevel) {
			serverLevel.sendParticles(
					ParticleTypes.TOTEM_OF_UNDYING,
					this.getX(),
					this.getY() + 1.0,
					this.getZ(),
					22,
					0.5,
					0.8,
					0.5,
					0.12
			);
			ModAdvancements.awardNearby(serverLevel, this.position(), 16.0, ModAdvancements.STRAWNG_GOLEM);
		}
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
		if (this.isPowerMode() && source.is(DamageTypes.IN_WALL)) {
			return false;
		}
		HeartCoreType core = this.getHeartCore();
		// Made of hay: absorbs 80% of fall damage just like a Vanilla Hay Bale!
		float adjusted = source.is(DamageTypeTags.IS_FALL) ? amount * 0.2F : amount;
		float reducedAmount = adjusted * (1.0F - core.damageReduction());
		if (this.isPowerMode()) {
			reducedAmount *= 0.8F;
		}
		return super.hurtServer(level, source, reducedAmount);
	}

	public void refreshDynamicAttributes() {
		HeartCoreType core = this.getHeartCore();

		AttributeInstance maxHealthAttr = this.getAttribute(Attributes.MAX_HEALTH);
		if (maxHealthAttr != null) {
			double targetBase = ModConfig.get().golemBaseMaxHealth;
			if (Math.abs(maxHealthAttr.getBaseValue() - targetBase) > 0.01) {
				maxHealthAttr.setBaseValue(targetBase);
			}
			maxHealthAttr.removeModifier(POWER_MODE_HEALTH_MODIFIER_ID);
			if (this.isPowerMode() && ModConfig.get().powerModeHealthBonus > 0.0F) {
				maxHealthAttr.addTransientModifier(new AttributeModifier(
						POWER_MODE_HEALTH_MODIFIER_ID,
						ModConfig.get().powerModeHealthBonus,
						AttributeModifier.Operation.ADD_VALUE
				));
			}
			if (this.getHealth() > this.getMaxHealth()) {
				this.setHealth(this.getMaxHealth());
			}
		}

		AttributeInstance attackAttr = this.getAttribute(Attributes.ATTACK_DAMAGE);
		if (attackAttr != null) {
			attackAttr.removeModifier(POWER_MODE_ATTACK_MODIFIER_ID);
			if (this.isPowerMode()) {
				attackAttr.addTransientModifier(new AttributeModifier(
						POWER_MODE_ATTACK_MODIFIER_ID,
						ModConfig.get().powerModeAttackBonus,
						AttributeModifier.Operation.ADD_VALUE
				));
			}
		}

		AttributeInstance kbAttr = this.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
		if (kbAttr != null) {
			kbAttr.removeModifier(HEART_CORE_KB_MODIFIER_ID);
			kbAttr.removeModifier(POWER_MODE_KB_MODIFIER_ID);
			if (core.knockbackResistance() > 0.0F) {
				kbAttr.addTransientModifier(new AttributeModifier(
						HEART_CORE_KB_MODIFIER_ID,
						core.knockbackResistance(),
						AttributeModifier.Operation.ADD_VALUE
				));
			}
			if (this.isPowerMode()) {
				kbAttr.addTransientModifier(new AttributeModifier(
						POWER_MODE_KB_MODIFIER_ID,
						0.85,
						AttributeModifier.Operation.ADD_VALUE
				));
			}
		}

		AttributeInstance speedAttr = this.getAttribute(Attributes.MOVEMENT_SPEED);
		if (speedAttr != null) {
			speedAttr.removeModifier(HEART_CORE_SPEED_MODIFIER_ID);
			if (core.speedBonus() > 0.0F) {
				speedAttr.addTransientModifier(new AttributeModifier(
						HEART_CORE_SPEED_MODIFIER_ID,
						core.speedBonus(),
						AttributeModifier.Operation.ADD_VALUE
				));
			}
		}
	}

	// --- Equipment inventory (real ItemStacks preserving custom names & components!) ---

	public ItemStack getEquipmentStack(int slot) {
		if (slot < 0 || slot >= this.equipmentInventory.size()) {
			return ItemStack.EMPTY;
		}
		return this.equipmentInventory.get(slot);
	}

	public void setEquipmentStack(int slot, ItemStack stack) {
		if (slot < 0 || slot >= this.equipmentInventory.size()) {
			return;
		}
		ItemStack clean = stack.isEmpty() ? ItemStack.EMPTY : stack.copyWithCount(1);
		this.equipmentInventory.set(slot, clean);

		if (slot == StrawGolemMenu.SLOT_HEART_CORE) {
			HeartCoreType next = clean.isEmpty() ? HeartCoreType.NONE : HeartCoreType.fromItem(clean.getItem());
			if (next != this.getHeartCore()) {
				this.setHeartCore(next);
				if (!this.level().isClientSide() && next != HeartCoreType.NONE) {
					this.playSound(SoundEvents.ARMOR_EQUIP_IRON.value(), 0.85F, 1.2F);
					if (this.level() instanceof ServerLevel serverLevel) {
						ModAdvancements.awardNearby(serverLevel, this.position(), 10.0, ModAdvancements.HEART_OF_METAL);
					}
				}
			}
		} else if (slot == StrawGolemMenu.SLOT_HAYLO) {
			HayloTier next = (clean.getItem() instanceof HayloItem hi) ? hi.getTier() : HayloTier.NONE;
			if (next != this.getHayloTier()) {
				this.setHayloTier(next);
				if (!this.level().isClientSide() && next != HayloTier.NONE) {
					this.playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.85F, 1.25F);
				}
			}
		}
	}

	// --- Carry inventory helpers ---

	public int getCarrySlotCount() {
		return this.carryInventory.size();
	}

	public ItemStack getCarryStack(int slot) {
		return this.carryInventory.get(slot);
	}

	public void setCarryStack(int slot, ItemStack stack) {
		this.carryInventory.set(slot, stack);
	}

	public boolean hasCarriedItems() {
		for (ItemStack stack : this.carryInventory) {
			if (!stack.isEmpty()) {
				return true;
			}
		}
		return false;
	}

	public int getTotalCarriedCount() {
		int total = 0;
		for (ItemStack stack : this.carryInventory) {
			total += stack.getCount();
		}
		return total;
	}

	public boolean isCarryInventoryFull() {
		for (ItemStack stack : this.carryInventory) {
			if (stack.isEmpty()) {
				return false;
			}
		}
		return true;
	}

	public ItemStack addToCarryInventory(ItemStack incoming) {
		if (incoming.isEmpty()) {
			return ItemStack.EMPTY;
		}
		ItemStack remaining = incoming.copy();

		for (int i = 0; i < this.carryInventory.size() && !remaining.isEmpty(); i++) {
			ItemStack existing = this.carryInventory.get(i);
			if (!existing.isEmpty() && ItemStack.isSameItemSameComponents(existing, remaining)) {
				int maxTransfer = Math.min(remaining.getCount(), existing.getMaxStackSize() - existing.getCount());
				if (maxTransfer > 0) {
					existing.grow(maxTransfer);
					remaining.shrink(maxTransfer);
				}
			}
		}

		for (int i = 0; i < this.carryInventory.size() && !remaining.isEmpty(); i++) {
			if (this.carryInventory.get(i).isEmpty()) {
				int maxStack = remaining.getMaxStackSize();
				this.carryInventory.set(i, remaining.split(maxStack));
			}
		}

		this.syncCarriedItemVisual();
		return remaining;
	}

	public boolean hasItemInCarry(Item item) {
		for (ItemStack stack : this.carryInventory) {
			if (!stack.isEmpty() && stack.is(item)) {
				return true;
			}
		}
		return false;
	}

	public boolean hasAllowedFoodInCarry(boolean preferGoldenApple) {
		boolean goldenAllowedFreely = preferGoldenApple || this.isGoldenAppleOnlyDiet();
		GolemFoodType[] order = goldenAllowedFreely
				? new GolemFoodType[]{GolemFoodType.GOLDEN_APPLE, GolemFoodType.WHEAT, GolemFoodType.APPLE}
				: new GolemFoodType[]{GolemFoodType.WHEAT, GolemFoodType.APPLE, GolemFoodType.GOLDEN_APPLE};

		for (GolemFoodType food : order) {
			if (!this.isFoodAllowed(food)) {
				continue;
			}
			if (food == GolemFoodType.GOLDEN_APPLE && !goldenAllowedFreely && this.getHunger() > 4) {
				continue;
			}
			if (this.hasItemInCarry(food.item())) {
				return true;
			}
		}
		return false;
	}

	@Nullable
	public GolemFoodType consumeAllowedFoodFromCarry(boolean preferGoldenApple) {
		boolean goldenAllowedFreely = preferGoldenApple || this.isGoldenAppleOnlyDiet();
		GolemFoodType[] order = goldenAllowedFreely
				? new GolemFoodType[]{GolemFoodType.GOLDEN_APPLE, GolemFoodType.WHEAT, GolemFoodType.APPLE}
				: new GolemFoodType[]{GolemFoodType.WHEAT, GolemFoodType.APPLE, GolemFoodType.GOLDEN_APPLE};

		for (GolemFoodType food : order) {
			if (!this.isFoodAllowed(food)) {
				continue;
			}
			if (food == GolemFoodType.GOLDEN_APPLE && !goldenAllowedFreely && this.getHunger() > 4) {
				continue;
			}
			for (int i = 0; i < this.carryInventory.size(); i++) {
				ItemStack stack = this.carryInventory.get(i);
				if (!stack.isEmpty() && stack.is(food.item())) {
					stack.shrink(1);
					if (stack.isEmpty()) {
						this.carryInventory.set(i, ItemStack.EMPTY);
					}
					this.syncCarriedItemVisual();
					return food;
				}
			}
		}
		return null;
	}

	public boolean consumeItemFromCarry(Item item) {
		for (int i = 0; i < this.carryInventory.size(); i++) {
			ItemStack stack = this.carryInventory.get(i);
			if (!stack.isEmpty() && stack.is(item)) {
				stack.shrink(1);
				if (stack.isEmpty()) {
					this.carryInventory.set(i, ItemStack.EMPTY);
				}
				this.syncCarriedItemVisual();
				return true;
			}
		}
		return false;
	}

	public void syncCarriedItemVisual() {
		ItemStack display = ItemStack.EMPTY;
		int totalCount = 0;
		for (ItemStack stack : this.carryInventory) {
			if (!stack.isEmpty()) {
				totalCount += stack.getCount();
				if (display.isEmpty()) {
					display = stack.copyWithCount(1);
				}
			}
		}
		this.entityData.set(DATA_CARRIED_ITEM, display);
		this.entityData.set(DATA_CARRIED_COUNT, totalCount);
		if (display.isEmpty()) {
			this.setStorageFull(false);
		}
	}

	public int getSyncedCarriedCount() {
		return this.entityData.get(DATA_CARRIED_COUNT);
	}

	public ItemStack getDisplayedCarriedItem() {
		return this.entityData.get(DATA_CARRIED_ITEM);
	}

	// --- Per-Golem preferences & filters ---

	public boolean isFoodAllowed(GolemFoodType food) {
		return switch (food) {
			case WHEAT -> this.allowWheat;
			case APPLE -> this.allowApple;
			case GOLDEN_APPLE -> this.allowGoldenApple;
		};
	}

	public void setFoodAllowed(GolemFoodType food, boolean allowed) {
		switch (food) {
			case WHEAT -> this.allowWheat = allowed;
			case APPLE -> this.allowApple = allowed;
			case GOLDEN_APPLE -> this.allowGoldenApple = allowed;
		}
	}

	public boolean isCropDisabled(Block block) {
		return !this.disabledCropBlocks.isEmpty() && this.disabledCropBlocks.contains(block);
	}

	public boolean isCropAllowed(Block block) {
		if (this.isCropDisabled(block)) {
			return false;
		}
		return GolemCompatRegistry.isKnownCrop(block)
				|| block.defaultBlockState().is(ModTags.HARVESTABLE_CROPS);
	}

	public boolean isContainerAllowed(Block block) {
		if (!this.disabledContainerBlocks.isEmpty() && this.disabledContainerBlocks.contains(block)) {
			return false;
		}
		return block.defaultBlockState().is(ModTags.ALLOWED_CONTAINERS)
				|| GolemCompatRegistry.isDiscoveredContainer(block);
	}

	public void toggleDisabledCrop(Identifier id) {
		if (!this.disabledCrops.remove(id)) {
			this.disabledCrops.add(id);
		}
		this.rebuildBlockFilterCaches();
	}

	public void toggleDisabledContainer(Identifier id) {
		if (!this.disabledContainers.remove(id)) {
			this.disabledContainers.add(id);
		}
		this.rebuildBlockFilterCaches();
	}

	private void rebuildBlockFilterCaches() {
		this.disabledCropBlocks.clear();
		for (Identifier id : this.disabledCrops) {
			BuiltInRegistries.BLOCK.getOptional(id).ifPresent(this.disabledCropBlocks::add);
		}
		this.disabledContainerBlocks.clear();
		for (Identifier id : this.disabledContainers) {
			BuiltInRegistries.BLOCK.getOptional(id).ifPresent(this.disabledContainerBlocks::add);
		}
	}

	public Set<Identifier> getDisabledCrops() {
		return this.disabledCrops;
	}

	public Set<Identifier> getDisabledContainers() {
		return this.disabledContainers;
	}

	// --- Persistence ---

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putInt("Hunger", this.getHunger());
		output.putFloat("HungerAccum", this.hungerTickAccumulator);
		output.putBoolean("Pouting", this.isPouting());
		output.putInt("PowerModeTicks", this.getPowerModeTicks());
		output.putByte("HeartCore", (byte) this.getHeartCore().id());
		output.putByte("HayloTier", (byte) this.getHayloTier().id());
		output.putBoolean("AllowWheat", this.allowWheat);
		output.putBoolean("AllowApple", this.allowApple);
		output.putBoolean("AllowGoldenApple", this.allowGoldenApple);
		output.putBoolean("GlowingEyes", this.hasGlowingEyes());
		if (this.ownerUuid != null) {
			output.putString("OwnerUuid", this.ownerUuid.toString());
		}

		if (this.entityData.get(DATA_HAS_HOME)) {
			BlockPos home = this.entityData.get(DATA_HOME_POS);
			output.putInt("HomeX", home.getX());
			output.putInt("HomeY", home.getY());
			output.putInt("HomeZ", home.getZ());
		}

		ContainerHelper.saveAllItems(output, this.carryInventory, true);
		ContainerHelper.saveAllItems(output.child("Equipment"), this.equipmentInventory, true);

		if (!this.disabledCrops.isEmpty()) {
			output.store("DisabledCrops", Identifier.CODEC.listOf(), new ArrayList<>(this.disabledCrops));
		}
		if (!this.disabledContainers.isEmpty()) {
			output.store("DisabledContainers", Identifier.CODEC.listOf(), new ArrayList<>(this.disabledContainers));
		}
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		this.setHunger(input.getIntOr("Hunger", MAX_HUNGER));
		this.hungerTickAccumulator = input.getFloatOr("HungerAccum", 0.0F);
		this.setPouting(input.getBooleanOr("Pouting", false));
		this.setPowerModeTicks(input.getIntOr("PowerModeTicks", 0));

		HeartCoreType savedCore = HeartCoreType.byId(input.getByteOr("HeartCore", (byte) 0));
		HayloTier savedHaylo = HayloTier.byId(input.getByteOr("HayloTier", (byte) 0));

		// Load real equipment stacks (with backwards-compatible fallback for older saves)
		for (int i = 0; i < this.equipmentInventory.size(); i++) {
			this.equipmentInventory.set(i, ItemStack.EMPTY);
		}
		input.child("Equipment").ifPresent(eq -> ContainerHelper.loadAllItems(eq, this.equipmentInventory));
		if (this.equipmentInventory.get(StrawGolemMenu.SLOT_HEART_CORE).isEmpty() && savedCore.item() != null) {
			this.equipmentInventory.set(StrawGolemMenu.SLOT_HEART_CORE, new ItemStack(savedCore.item()));
		}
		if (this.equipmentInventory.get(StrawGolemMenu.SLOT_HAYLO).isEmpty()) {
			Item fallbackHaylo = getItemForHayloTier(savedHaylo);
			if (fallbackHaylo != null) {
				this.equipmentInventory.set(StrawGolemMenu.SLOT_HAYLO, new ItemStack(fallbackHaylo));
			}
		}

		ItemStack coreStack = this.equipmentInventory.get(StrawGolemMenu.SLOT_HEART_CORE);
		this.setHeartCore(coreStack.isEmpty() ? HeartCoreType.NONE : HeartCoreType.fromItem(coreStack.getItem()));
		ItemStack hayloStack = this.equipmentInventory.get(StrawGolemMenu.SLOT_HAYLO);
		this.setHayloTier(hayloStack.getItem() instanceof HayloItem hi ? hi.getTier() : HayloTier.NONE);

		this.allowWheat = input.getBooleanOr("AllowWheat", true);
		this.allowApple = input.getBooleanOr("AllowApple", false);
		this.allowGoldenApple = input.getBooleanOr("AllowGoldenApple", false);
		this.setGlowingEyes(input.getBooleanOr("GlowingEyes", false));
		this.ownerUuid = null;
		input.getString("OwnerUuid").ifPresent(rawUuid -> {
			try {
				this.ownerUuid = UUID.fromString(rawUuid);
			} catch (IllegalArgumentException ignored) {
				this.ownerUuid = null;
			}
		});

		if (input.getInt("HomeX").isPresent()) {
			this.setHomePos(new BlockPos(
					input.getIntOr("HomeX", 0),
					input.getIntOr("HomeY", 64),
					input.getIntOr("HomeZ", 0)
			));
		}

		for (int i = 0; i < this.carryInventory.size(); i++) {
			this.carryInventory.set(i, ItemStack.EMPTY);
		}
		ContainerHelper.loadAllItems(input, this.carryInventory);
		this.syncCarriedItemVisual();

		this.disabledCrops.clear();
		input.read("DisabledCrops", Codec.list(Identifier.CODEC)).ifPresent(this.disabledCrops::addAll);
		this.disabledContainers.clear();
		input.read("DisabledContainers", Codec.list(Identifier.CODEC)).ifPresent(this.disabledContainers::addAll);
		this.rebuildBlockFilterCaches();

		this.wasPowerMode = this.isPowerMode();
		this.refreshDynamicAttributes();
		this.refreshDimensions();
		float savedHealth = input.getFloatOr("Health", -1.0F);
		if (savedHealth > 0.0F) {
			this.setHealth(Math.min(savedHealth, this.getMaxHealth()));
		}
	}

	// --- Synced state getters/setters ---

	public int getHunger() {
		return this.entityData.get(DATA_HUNGER);
	}

	public void setHunger(int hunger) {
		this.entityData.set(DATA_HUNGER, Math.clamp(hunger, 0, MAX_HUNGER));
	}

	public boolean isPouting() {
		return this.entityData.get(DATA_POUTING);
	}

	public void setPouting(boolean pouting) {
		this.entityData.set(DATA_POUTING, pouting);
	}

	public boolean isShivering() {
		return this.entityData.get(DATA_SHIVERING);
	}

	public void setShivering(boolean shivering) {
		this.entityData.set(DATA_SHIVERING, shivering);
	}

	public boolean isHarvesting() {
		return this.entityData.get(DATA_HARVESTING);
	}

	public void setHarvesting(boolean harvesting) {
		this.entityData.set(DATA_HARVESTING, harvesting);
	}

	public boolean isStorageFull() {
		return this.entityData.get(DATA_STORAGE_FULL);
	}

	public void setStorageFull(boolean storageFull) {
		this.entityData.set(DATA_STORAGE_FULL, storageFull);
	}

	public int getAttackAnimTicks() {
		return this.entityData.get(DATA_ATTACK_ANIM_TICKS);
	}

	public void setAttackAnimTicks(int ticks) {
		this.entityData.set(DATA_ATTACK_ANIM_TICKS, Math.max(0, ticks));
	}

	public int getPowerModeTicks() {
		return this.entityData.get(DATA_POWER_MODE_TICKS);
	}

	public GolemIdleEmote getIdleEmote() {
		return GolemIdleEmote.byId(this.entityData.get(DATA_IDLE_EMOTE));
	}

	public void setIdleEmote(GolemIdleEmote emote) {
		this.entityData.set(DATA_IDLE_EMOTE, (byte) emote.id());
	}

	public boolean hasGlowingEyes() {
		return this.entityData.get(DATA_GLOWING_EYES);
	}

	public void setGlowingEyes(boolean glowing) {
		this.entityData.set(DATA_GLOWING_EYES, glowing);
	}

	public void setPowerModeTicks(int ticks) {
		this.entityData.set(DATA_POWER_MODE_TICKS, Math.max(0, ticks));
	}

	public boolean isPowerMode() {
		return this.getPowerModeTicks() > 0;
	}

	public HeartCoreType getHeartCore() {
		return HeartCoreType.byId(this.entityData.get(DATA_HEART_CORE));
	}

	public void setHeartCore(HeartCoreType core) {
		this.entityData.set(DATA_HEART_CORE, (byte) core.id());
		this.refreshDynamicAttributes();
	}

	public HayloTier getHayloTier() {
		return HayloTier.byId(this.entityData.get(DATA_HAYLO_TIER));
	}

	public void setHayloTier(HayloTier tier) {
		this.entityData.set(DATA_HAYLO_TIER, (byte) tier.id());
	}

	@Nullable
	public static Item getItemForHayloTier(HayloTier tier) {
		return switch (tier) {
			case STRAW -> ModItems.STRAW_HAYLO;
			case GOLDEN -> ModItems.GOLDEN_HAYLO;
			case RADIANT -> ModItems.RADIANT_HAYLO;
			case NONE -> null;
		};
	}

	@Override
	protected void dropEquipment(ServerLevel level) {
		super.dropEquipment(level);
		for (int i = 0; i < this.equipmentInventory.size(); i++) {
			ItemStack stack = this.equipmentInventory.get(i);
			if (!stack.isEmpty()) {
				this.spawnAtLocation(level, stack);
				this.equipmentInventory.set(i, ItemStack.EMPTY);
			}
		}
		for (int i = 0; i < this.carryInventory.size(); i++) {
			ItemStack stack = this.carryInventory.get(i);
			if (!stack.isEmpty()) {
				this.spawnAtLocation(level, stack);
				this.carryInventory.set(i, ItemStack.EMPTY);
			}
		}
		this.syncCarriedItemVisual();
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return GolemSounds.grassHit();
	}

	@Override
	protected SoundEvent getDeathSound() {
		return GolemSounds.grassBreak();
	}

	@Override
	protected void playStepSound(BlockPos pos, BlockState state) {
		this.playSound(GolemSounds.grassStep(), 0.35F, this.isPowerMode() ? 0.65F : 1.25F);
	}
}
