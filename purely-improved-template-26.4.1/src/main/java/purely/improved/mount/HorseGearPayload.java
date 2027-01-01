package purely.improved.mount;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import purely.improved.PurelyImproved;

/** A click on the extra horse slot, or a shift-click on the inventory slot fromSlot (-1 if none). */
public record HorseGearPayload(int horseId, boolean shift, int fromSlot) implements CustomPacketPayload {
	public static final Type<HorseGearPayload> TYPE = new Type<>(PurelyImproved.id("horse_gear"));
	public static final StreamCodec<RegistryFriendlyByteBuf, HorseGearPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, HorseGearPayload::horseId,
			ByteBufCodecs.BOOL, HorseGearPayload::shift,
			ByteBufCodecs.VAR_INT, HorseGearPayload::fromSlot,
			HorseGearPayload::new);

	@Override
	public Type<HorseGearPayload> type() {
		return TYPE;
	}
}
