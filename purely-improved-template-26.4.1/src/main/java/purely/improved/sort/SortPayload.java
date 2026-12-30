package purely.improved.sort;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import purely.improved.PurelyImproved;

import java.util.List;

/** A button press. ranking is the wanted item order, used only when sorting. */
public record SortPayload(int containerId, boolean container, int action, List<Identifier> ranking) implements CustomPacketPayload {
	public static final int SORT = 0;
	public static final int MERGE = 1;
	/** Pressed by the inventory: deposit. Pressed by the container: take everything. */
	public static final int TRANSFER = 2;

	public static final Type<SortPayload> TYPE = new Type<>(PurelyImproved.id("sort"));
	public static final StreamCodec<RegistryFriendlyByteBuf, SortPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, SortPayload::containerId,
			ByteBufCodecs.BOOL, SortPayload::container,
			ByteBufCodecs.VAR_INT, SortPayload::action,
			Identifier.STREAM_CODEC.apply(ByteBufCodecs.list()), SortPayload::ranking,
			SortPayload::new);

	@Override
	public Type<SortPayload> type() {
		return TYPE;
	}
}
