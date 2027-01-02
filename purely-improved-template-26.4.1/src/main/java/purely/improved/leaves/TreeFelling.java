package purely.improved.leaves;

import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import purely.improved.api.PurelyTags;
import purely.improved.config.ModConfig;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * When the last log of a trunk is broken, its whole crown falls. Leaves close to the trunk of
 * another tree stay with that tree.
 */
public final class TreeFelling {
	private static final int REACH = 10;
	private static final int MAX_LEAVES = 1200;
	// How many blocks from another trunk a leaf still counts as part of that tree.
	private static final int KEEP = 4;

	private TreeFelling() {
	}

	private static TagKey<Block> logs() {
		// Logs of other mods are in this tag too.
		return TagKey.create(Registries.BLOCK, Identifier.withDefaultNamespace("logs"));
	}

	public static void register() {
		PlayerBlockBreakEvents.AFTER.register((level, player, pos, state, blockEntity) -> {
			if (level instanceof ServerLevel server && ModConfig.get().leafPiles && state.is(logs()) && !trunkLeft(server, pos)) {
				fell(server, pos);
			}
		});
	}

	private static Iterable<BlockPos> around(BlockPos pos) {
		return BlockPos.betweenClosed(pos.offset(-1, -1, -1), pos.offset(1, 1, 1));
	}

	/** Is another log still touching the broken one? */
	private static boolean trunkLeft(ServerLevel level, BlockPos broken) {
		for (BlockPos next : around(broken)) {
			if (!next.equals(broken) && level.getBlockState(next).is(logs())) return true;
		}

		return false;
	}

	private static void fell(ServerLevel level, BlockPos trunk) {
		// All natural leaves joined to the place of the trunk.
		Set<BlockPos> crown = new LinkedHashSet<>();
		Set<BlockPos> otherLogs = new LinkedHashSet<>();
		ArrayDeque<BlockPos> queue = new ArrayDeque<>();
		queue.add(trunk.immutable());

		while (!queue.isEmpty() && crown.size() < MAX_LEAVES) {
			for (BlockPos next : around(queue.poll())) {
				if (crown.contains(next) || !level.isLoaded(next)
						|| Math.abs(next.getX() - trunk.getX()) > REACH || Math.abs(next.getZ() - trunk.getZ()) > REACH
						|| Math.abs(next.getY() - trunk.getY()) > REACH * 2) {
					continue;
				}

				BlockState state = level.getBlockState(next);

				if (state.is(logs())) {
					otherLogs.add(next.immutable());
				} else if (isNatural(state)) {
					crown.add(next.immutable());
					queue.add(next.immutable());
				}
			}
		}

		// Spread out from the trunks that are still standing; what is near them stays.
		Map<BlockPos, Integer> kept = new HashMap<>();
		ArrayDeque<BlockPos> spread = new ArrayDeque<>(otherLogs);
		otherLogs.forEach(log -> kept.put(log, 0));

		while (!spread.isEmpty()) {
			BlockPos from = spread.poll();
			int distance = kept.get(from) + 1;

			if (distance > KEEP) continue;

			for (BlockPos next : around(from)) {
				if (crown.contains(next) && !kept.containsKey(next)) {
					kept.put(next.immutable(), distance);
					spread.add(next.immutable());
				}
			}
		}

		for (BlockPos pos : crown) {
			if (!kept.containsKey(pos)) fall(level, pos);
		}
	}

	private static boolean isNatural(BlockState state) {
		return state.getBlock() instanceof LeavesBlock && !state.getValue(BlockStateProperties.PERSISTENT);
	}

	/** Turns one leaf block into a falling pile. Returns false if this leaf cannot fall. */
	public static boolean fall(ServerLevel level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);

		if (!isNatural(state) || state.getValue(BlockStateProperties.WATERLOGGED) || state.is(PurelyTags.LEAVES_NEVER_FALL)) {
			return false;
		}

		LeafPileBlock pile = LeafPiles.of(state.getBlock());

		if (pile == null) return false;

		// Saplings, sticks and apples, as when leaves decay. Without this trees could not be replanted.
		Block.dropResources(state, level, pos);
		LeafPileBlock.drop(level, pos, pile.defaultBlockState().setValue(LeafPileBlock.FALLEN, true));
		return true;
	}
}
