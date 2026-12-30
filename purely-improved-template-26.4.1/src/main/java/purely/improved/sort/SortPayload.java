package purely.improved.sort;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import purely.improved.PurelyImproved;

import java.util.List;

/** A button press. ranking is the wanted item order; an empty ranking means "only merge stacks". */
public record SortPayload(int containerId, boolean container, boolean mergeOnly, List<Identifier> ranking) implements CustomPacketPayload {
	public static final Type<SortPayload> TYPE = new Type<>(PurelyImproved.id("sort"));
	public static final StreamCodec<RegistryFriendlyByteBuf, SortPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, SortPayload::containerId,
			ByteBufCodecs.BOOL, SortPayload::container,
			ByteBufCodecs.BOOL, SortPayload::mergeOnly,
			Identifier.STREAM_CODEC.apply(ByteBufCodecs.list()), SortPayload::ranking,
			SortPayload::new);

	@Override
	public Type<SortPayload> type() {
		return TYPE;
	}
}
