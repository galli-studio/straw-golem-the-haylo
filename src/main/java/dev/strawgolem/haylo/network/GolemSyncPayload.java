package dev.strawgolem.haylo.network;

import dev.strawgolem.haylo.StrawGolemHayloMod;
import dev.strawgolem.haylo.entity.GolemFoodType;
import dev.strawgolem.haylo.entity.StrawGolemEntity;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.List;

public record GolemSyncPayload(
		int entityId,
		boolean allowWheat,
		boolean allowApple,
		boolean allowGoldenApple,
		List<Identifier> disabledContainers,
		List<Identifier> disabledCrops
) implements CustomPacketPayload {
	public static final Type<GolemSyncPayload> TYPE = new Type<>(
			Identifier.fromNamespaceAndPath(StrawGolemHayloMod.MOD_ID, "golem_sync")
	);

	public static final StreamCodec<RegistryFriendlyByteBuf, GolemSyncPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, GolemSyncPayload::entityId,
			ByteBufCodecs.BOOL, GolemSyncPayload::allowWheat,
			ByteBufCodecs.BOOL, GolemSyncPayload::allowApple,
			ByteBufCodecs.BOOL, GolemSyncPayload::allowGoldenApple,
			Identifier.STREAM_CODEC.apply(ByteBufCodecs.list()), GolemSyncPayload::disabledContainers,
			Identifier.STREAM_CODEC.apply(ByteBufCodecs.list()), GolemSyncPayload::disabledCrops,
			GolemSyncPayload::new
	);

	public static GolemSyncPayload fromEntity(StrawGolemEntity golem) {
		return new GolemSyncPayload(
				golem.getId(),
				golem.isFoodAllowed(GolemFoodType.WHEAT),
				golem.isFoodAllowed(GolemFoodType.APPLE),
				golem.isFoodAllowed(GolemFoodType.GOLDEN_APPLE),
				new ArrayList<>(golem.getDisabledContainers()),
				new ArrayList<>(golem.getDisabledCrops())
		);
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
