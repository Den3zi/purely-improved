package purely.improved.station;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import purely.improved.PurelyImproved;

import java.util.List;

/** The items on one station. facing is the way the last player looked, 0 to 3. */
public record Stored(BlockPos pos, int facing, List<ItemStack> items) {
	private static final Codec<Stored> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			BlockPos.CODEC.fieldOf("pos").forGetter(Stored::pos),
			Codec.INT.fieldOf("facing").forGetter(Stored::facing),
			ItemStack.OPTIONAL_CODEC.listOf().fieldOf("items").forGetter(Stored::items)
	).apply(instance, Stored::new));

	private static final StreamCodec<RegistryFriendlyByteBuf, Stored> STREAM = StreamCodec.composite(
			BlockPos.STREAM_CODEC, Stored::pos,
			ByteBufCodecs.VAR_INT, Stored::facing,
			ItemStack.OPTIONAL_STREAM_CODEC.apply(ByteBufCodecs.list()), Stored::items,
			Stored::new);

	/** On a chunk: saved with the world and sent to everyone who sees the chunk. */
	public static final AttachmentType<List<Stored>> CHUNK = AttachmentRegistry.create(PurelyImproved.id("stations"),
			builder -> builder.persistent(CODEC.listOf())
					.syncWith(STREAM.apply(ByteBufCodecs.list()), AttachmentSyncPredicate.all()));

	/** On a falling anvil: what it takes with it. */
	public static final AttachmentType<Stored> CARRIED =
			AttachmentRegistry.createPersistent(PurelyImproved.id("station_carried"), CODEC);

	public boolean isEmpty() {
		return items.stream().allMatch(ItemStack::isEmpty);
	}
}
