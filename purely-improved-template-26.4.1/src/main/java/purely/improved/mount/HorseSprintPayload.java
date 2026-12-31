package purely.improved.mount;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import purely.improved.PurelyImproved;

/** The rider pressed the sprint key. */
public record HorseSprintPayload(boolean pressed) implements CustomPacketPayload {
	public static final Type<HorseSprintPayload> TYPE = new Type<>(PurelyImproved.id("horse_sprint"));
	public static final StreamCodec<RegistryFriendlyByteBuf, HorseSprintPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.BOOL, HorseSprintPayload::pressed, HorseSprintPayload::new);

	@Override
	public Type<HorseSprintPayload> type() {
		return TYPE;
	}
}
