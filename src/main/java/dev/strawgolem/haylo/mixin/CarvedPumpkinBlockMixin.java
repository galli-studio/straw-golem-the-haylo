package dev.strawgolem.haylo.mixin;

import dev.strawgolem.haylo.entity.StrawGolemEntity;
import dev.strawgolem.haylo.registry.GolemSounds;
import dev.strawgolem.haylo.registry.ModAdvancements;
import dev.strawgolem.haylo.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CarvedPumpkinBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(CarvedPumpkinBlock.class)
public abstract class CarvedPumpkinBlockMixin {
	@Inject(method = "canSpawnGolem", at = @At("RETURN"), cancellable = true)
	private void strawgolemHaylo$canSpawnOnHayBale(LevelReader level, BlockPos pumpkinPos, CallbackInfoReturnable<Boolean> cir) {
		if (!Boolean.TRUE.equals(cir.getReturnValue()) && level.getBlockState(pumpkinPos.below()).is(Blocks.HAY_BLOCK)) {
			cir.setReturnValue(true);
		}
	}
	@Inject(method = "trySpawnGolem", at = @At("TAIL"))
	private void strawgolemHaylo$trySpawnStrawGolem(Level level, BlockPos pumpkinPos, CallbackInfo ci) {
		if (level.isClientSide()) {
			return;
		}
		BlockState pumpkinState = level.getBlockState(pumpkinPos);
		if (!pumpkinState.is(Blocks.CARVED_PUMPKIN) && !pumpkinState.is(Blocks.JACK_O_LANTERN)) {
			return;
		}

		BlockPos hayPos = pumpkinPos.below();
		BlockState hayState = level.getBlockState(hayPos);
		if (!hayState.is(Blocks.HAY_BLOCK)) {
			return;
		}

		// Clear both blocks and spawn our Straw Golem
		level.setBlock(pumpkinPos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
		level.setBlock(hayPos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
		level.levelEvent(2001, pumpkinPos, Block.getId(pumpkinState));
		level.levelEvent(2001, hayPos, Block.getId(hayState));

		StrawGolemEntity golem = ModEntities.STRAW_GOLEM.create(level, EntitySpawnReason.TRIGGERED);
		if (golem != null) {
			float yaw = pumpkinState.hasProperty(CarvedPumpkinBlock.FACING)
					? pumpkinState.getValue(CarvedPumpkinBlock.FACING).toYRot()
					: 0.0F;
			golem.setGlowingEyes(pumpkinState.is(Blocks.JACK_O_LANTERN));
			Player builder = level.getNearestPlayer(hayPos.getX() + 0.5, hayPos.getY() + 0.5, hayPos.getZ() + 0.5, 8.0, false);
			if (builder != null) {
				golem.setOwnerUuid(builder.getUUID());
			}
			golem.snapTo(hayPos.getX() + 0.5, hayPos.getY() + 0.05, hayPos.getZ() + 0.5, yaw, 0.0F);
			level.addFreshEntity(golem);

			if (level instanceof ServerLevel serverLevel) {
				serverLevel.sendParticles(
						new BlockParticleOption(ParticleTypes.BLOCK, hayState),
						hayPos.getX() + 0.5,
						hayPos.getY() + 0.5,
						hayPos.getZ() + 0.5,
						16,
						0.3,
						0.3,
						0.3,
						0.05
				);
				ModAdvancements.awardNearby(serverLevel, golem.position(), 12.0, ModAdvancements.ROOT);
			}
			level.playSound(null, hayPos, GolemSounds.grassPlace(), SoundSource.BLOCKS, 1.0F, 1.1F);
		}
	}
}
