package purely.improved.sleep;

import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.EntitySleepEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import purely.improved.PurelyImproved;
import purely.improved.config.ModConfig;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Keeps a slept-in straw bed in the world. The game removes it on waking up,
 * so it is remembered when the player lies down and put back afterwards.
 */
public final class StrawBeds {
	// Positions of used straw beds, saved with the world.
	private static final AttachmentType<List<Long>> USED =
			AttachmentRegistry.createPersistent(PurelyImproved.id("used_straw_beds"), Codec.LONG.listOf());

	private record Part(ServerLevel level, BlockPos pos, BlockState state) {
	}

	private static final Map<UUID, List<Part>> SLEEPING = new HashMap<>();
	private static final List<Part> RESTORE = new ArrayList<>();

	private StrawBeds() {
	}

	public static void register() {
		EntitySleepEvents.START_SLEEPING.register((entity, pos) -> {
			if (!ModConfig.get().reusableStrawBed || !(entity instanceof ServerPlayer player)
					|| !(player.level() instanceof ServerLevel level) || !isStraw(level.getBlockState(pos))) {
				return;
			}

			List<Part> parts = new ArrayList<>();
			parts.add(new Part(level, pos.immutable(), level.getBlockState(pos)));

			for (Direction direction : Direction.Plane.HORIZONTAL) {
				BlockPos other = pos.relative(direction);

				if (isPair(level.getBlockState(pos), level.getBlockState(other), direction)) {
					parts.add(new Part(level, other.immutable(), level.getBlockState(other)));
				}
			}

			SLEEPING.put(player.getUUID(), parts);
		});

		EntitySleepEvents.STOP_SLEEPING.register((entity, pos) -> {
			List<Part> parts = SLEEPING.remove(entity.getUUID());

			if (parts != null) {
				RESTORE.addAll(parts);
			}
		});

		ServerTickEvents.END_SERVER_TICK.register(server -> {
			// One tick later the game is done removing the bed.
			RESTORE.forEach(StrawBeds::restore);
			RESTORE.clear();

			// Forget used beds that are gone, so a new bed in the same place is not treated as used.
			if (server.getTickCount() % 40 != 0) return;

			for (ServerLevel level : server.getAllLevels()) {
				List<Long> used = used(level);

				if (used.isEmpty()) continue;

				List<Long> left = used.stream().filter(value -> {
					BlockPos pos = BlockPos.of(value);
					return !level.isLoaded(pos) || isStraw(level.getBlockState(pos));
				}).toList();

				if (left.size() != used.size()) level.setAttached(USED, new ArrayList<>(left));
			}
		});

		PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, blockEntity) -> {
			if (!(level instanceof ServerLevel serverLevel) || !isStraw(state) || !used(serverLevel).contains(pos.asLong())) {
				return true;
			}

			// A used bed disappears without dropping anything, silk touch or not.
			// 2001 is the game's own "block broken" effect: the sound and particles of that block.
			serverLevel.levelEvent(2001, pos, Block.getId(state));
			for (Direction direction : Direction.Plane.HORIZONTAL) {
				if (isPair(state, level.getBlockState(pos.relative(direction)), direction)) {
					remove(serverLevel, pos.relative(direction));
				}
			}

			remove(serverLevel, pos);
			return false;
		});
	}

	private static boolean isStraw(BlockState state) {
		return BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath().equals("straw_bed");
	}

	/** True if the two blocks are the halves of one bed. */
	private static boolean isPair(BlockState state, BlockState other, Direction towardsOther) {
		if (!isStraw(other)) return false;

		Direction facing = state.getValue(BlockStateProperties.HORIZONTAL_FACING);
		boolean head = state.getValue(BlockStateProperties.BED_PART).getSerializedName().equals("head");
		return towardsOther == (head ? facing.getOpposite() : facing)
				&& other.getValue(BlockStateProperties.HORIZONTAL_FACING) == facing;
	}

	private static void restore(Part part) {
		BlockState now = part.level.getBlockState(part.pos);

		if (!now.canBeReplaced() && !isStraw(now)) return;

		BlockState state = part.state.hasProperty(BlockStateProperties.OCCUPIED)
				? part.state.setValue(BlockStateProperties.OCCUPIED, false) : part.state;
		// Update only the clients, so that one half does not remove the other.
		part.level.setBlock(part.pos, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);

		List<Long> used = new ArrayList<>(used(part.level));
		if (!used.contains(part.pos.asLong())) used.add(part.pos.asLong());
		part.level.setAttached(USED, used);
	}

	private static void remove(ServerLevel level, BlockPos pos) {
		level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
		List<Long> used = new ArrayList<>(used(level));
		used.remove(pos.asLong());
		level.setAttached(USED, used);
	}

	private static List<Long> used(ServerLevel level) {
		List<Long> used = level.getAttached(USED);
		return used == null ? List.of() : used;
	}
}
