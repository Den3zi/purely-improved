package purely.improved.nametag;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import purely.improved.PurelyImproved;

public record NameMobPayload(int entityId, String name, boolean offHand) implements CustomPacketPayload {
	public static final Type<NameMobPayload> TYPE = new Type<>(PurelyImproved.id("name_mob"));
	public static final StreamCodec<RegistryFriendlyByteBuf, NameMobPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, NameMobPayload::entityId,
			ByteBufCodecs.STRING_UTF8, NameMobPayload::name,
			ByteBufCodecs.BOOL, NameMobPayload::offHand,
			NameMobPayload::new);

	@Override
	public Type<NameMobPayload> type() {
		return TYPE;
	}
}
