package purely.improved.advancement;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import purely.improved.PurelyImproved;

public record OpenAdvancementPayload(Identifier advancement) implements CustomPacketPayload {
	public static final Type<OpenAdvancementPayload> TYPE = new Type<>(PurelyImproved.id("open_advancement"));
	public static final StreamCodec<RegistryFriendlyByteBuf, OpenAdvancementPayload> CODEC = StreamCodec.composite(
			Identifier.STREAM_CODEC, OpenAdvancementPayload::advancement, OpenAdvancementPayload::new);

	@Override
	public Type<OpenAdvancementPayload> type() {
		return TYPE;
	}
}
