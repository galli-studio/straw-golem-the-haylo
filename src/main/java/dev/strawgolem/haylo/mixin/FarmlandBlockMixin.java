package dev.strawgolem.haylo.mixin;

import dev.strawgolem.haylo.entity.StrawGolemEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FarmlandBlock.class)
public abstract class FarmlandBlockMixin {
	@Inject(method = "fallOn", at = @At("HEAD"), cancellable = true)
	private void strawgolemHaylo$preventFarmlandTrample(
			Level level,
			BlockState state,
			BlockPos pos,
			Entity entity,
			double fallDistance,
			CallbackInfo ci
	) {
		if (entity instanceof StrawGolemEntity) {
			ci.cancel();
		}
	}
}
