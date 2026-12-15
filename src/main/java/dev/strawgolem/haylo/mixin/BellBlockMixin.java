package dev.strawgolem.haylo.mixin;

import dev.strawgolem.haylo.entity.StrawGolemEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BellBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BellBlock.class)
public abstract class BellBlockMixin {
	@Inject(
			method = "attemptToRing(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;)Z",
			at = @At("RETURN")
	)
	private void strawgolemHaylo$onBellRung(
			@Nullable Entity entity,
			Level level,
			BlockPos pos,
			@Nullable Direction direction,
			CallbackInfoReturnable<Boolean> cir
	) {
		if (level.isClientSide() || !Boolean.TRUE.equals(cir.getReturnValue())) {
			return;
		}
		AABB searchBox = AABB.ofSize(Vec3.atCenterOf(pos), 48.0, 24.0, 48.0);
		for (StrawGolemEntity golem : level.getEntitiesOfClass(StrawGolemEntity.class, searchBox)) {
			if (golem.isAlive()) {
				golem.respondToBell(pos);
			}
		}
	}
}
