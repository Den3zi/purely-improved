package purely.improved.world;

import purely.improved.api.PurelyTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import purely.improved.config.ModConfig;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;

/** Opens and closes double doors and groups of touching trapdoors together. */
public final class PairedDoors {
	private static final int MAX_TRAPDOORS = 8;

	private PairedDoors() {
	}

	public static void syncDoor(Level level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);

		if (!ModConfig.get().doubleDoors || !state.hasProperty(BlockStateProperties.DOOR_HINGE)
				|| state.is(PurelyTags.NO_PAIRED_OPENING)) return;

		// Always work with the lower halves.
		if (isUpper(state)) {
			pos = pos.below();
			state = level.getBlockState(pos);
			if (!state.hasProperty(BlockStateProperties.DOOR_HINGE)) return;
		}

		Direction facing = state.getValue(BlockStateProperties.HORIZONTAL_FACING);
		boolean left = state.getValue(BlockStateProperties.DOOR_HINGE).getSerializedName().equals("left");
		BlockPos other = pos.relative(left ? facing.getClockWise() : facing.getCounterClockWise());
		BlockState partner = level.getBlockState(other);

		if (partner.is(state.getBlock()) && !isUpper(partner)
				&& partner.getValue(BlockStateProperties.HORIZONTAL_FACING) == facing
				&& partner.getValue(BlockStateProperties.DOOR_HINGE) != state.getValue(BlockStateProperties.DOOR_HINGE)) {
			boolean open = state.getValue(BlockStateProperties.OPEN);
			boolean powered = level.hasNeighborSignal(other) || level.hasNeighborSignal(other.above());
			set(level, other, partner, open || powered);
		}
	}

	public static void syncTrapdoors(Level level, BlockPos start) {
		BlockState state = level.getBlockState(start);

		if (!ModConfig.get().doubleDoors || !state.hasProperty(BlockStateProperties.HALF)
				|| state.is(PurelyTags.NO_PAIRED_OPENING)) return;

		boolean open = state.getValue(BlockStateProperties.OPEN);
		// Nearest first, only through trapdoors that touch each other.
		ArrayDeque<BlockPos> queue = new ArrayDeque<>();
		Set<BlockPos> found = new HashSet<>();
		queue.add(start.immutable());
		found.add(start.immutable());

		while (!queue.isEmpty() && found.size() < MAX_TRAPDOORS) {
			BlockPos pos = queue.poll();

			for (Direction direction : Direction.Plane.HORIZONTAL) {
				BlockPos next = pos.relative(direction);
				BlockState other = level.getBlockState(next);

				if (found.size() >= MAX_TRAPDOORS || found.contains(next) || !other.is(state.getBlock())
						|| other.getValue(BlockStateProperties.HALF) != state.getValue(BlockStateProperties.HALF)) {
					continue;
				}

				found.add(next);
				queue.add(next);
				set(level, next, other, open || level.hasNeighborSignal(next));
			}
		}
	}

	private static boolean isUpper(BlockState state) {
		return state.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF).getSerializedName().equals("upper");
	}

	private static void set(Level level, BlockPos pos, BlockState state, boolean open) {
		if (state.getValue(BlockStateProperties.OPEN) != open) {
			// The same update flags the game uses for doors.
			level.setBlock(pos, state.setValue(BlockStateProperties.OPEN, open), Block.UPDATE_CLIENTS | Block.UPDATE_IMMEDIATE);
		}
	}
}
