package dev.strawgolem.haylo.network;

import dev.strawgolem.haylo.StrawGolemHayloMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record GolemTogglePayload(int entityId, byte category, String key) implements CustomPacketPayload {
	public static final byte CATEGORY_FOOD = 0;
	public static final byte CATEGORY_CONTAINER = 1;
	public static final byte CATEGORY_CROP = 2;
	public static final byte CATEGORY_SET_HOME = 3;

	public static final Type<GolemTogglePayload> TYPE = new Type<>(
			Identifier.fromNamespaceAndPath(StrawGolemHayloMod.MOD_ID, "golem_toggle")
	);

	public static final StreamCodec<RegistryFriendlyByteBuf, GolemTogglePayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, GolemTogglePayload::entityId,
			ByteBufCodecs.BYTE, GolemTogglePayload::category,
			ByteBufCodecs.stringUtf8(256), GolemTogglePayload::key,
			GolemTogglePayload::new
	);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
