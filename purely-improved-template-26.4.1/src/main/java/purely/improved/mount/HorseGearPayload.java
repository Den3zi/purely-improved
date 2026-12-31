package purely.improved.mount;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import purely.improved.PurelyImproved;

/** A click on the extra horse slot. */
public record HorseGearPayload(int horseId, boolean rightClick) implements CustomPacketPayload {
	public static final Type<HorseGearPayload> TYPE = new Type<>(PurelyImproved.id("horse_gear"));
	public static final StreamCodec<RegistryFriendlyByteBuf, HorseGearPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, HorseGearPayload::horseId,
			ByteBufCodecs.BOOL, HorseGearPayload::rightClick,
			HorseGearPayload::new);

	@Override
	public Type<HorseGearPayload> type() {
		return TYPE;
	}
}
