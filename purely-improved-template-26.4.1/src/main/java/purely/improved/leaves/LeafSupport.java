package purely.improved.leaves;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;

/** Looks for a trunk that a leaf is still joined to, also over edges and corners. */
public final class LeafSupport {
	private static final int STEPS = 8;
	private static final int MAX_BLOCKS = 600;

	private LeafSupport() {
	}

	private record Node(BlockPos pos, int steps) {
	}

	public static boolean hasLog(ServerLevel level, BlockPos start, Block leaves) {
		// Logs of other mods are in this tag too.
		var logs = TagKey.create(Registries.BLOCK, Identifier.withDefaultNamespace("logs"));
		ArrayDeque<Node> queue = new ArrayDeque<>();
		Set<BlockPos> seen = new HashSet<>();
		queue.add(new Node(start.immutable(), 0));
		seen.add(start.immutable());

		while (!queue.isEmpty() && seen.size() < MAX_BLOCKS) {
			Node node = queue.poll();

			for (BlockPos next : BlockPos.betweenClosed(node.pos.offset(-1, -1, -1), node.pos.offset(1, 1, 1))) {
				if (seen.contains(next)) continue;

				// Never judge a tree by a part of the world that is not loaded.
				if (!level.isLoaded(next)) return true;

				BlockState state = level.getBlockState(next);

				if (state.is(logs)) return true;

				if (state.is(leaves) && node.steps + 1 < STEPS) {
					queue.add(new Node(next.immutable(), node.steps + 1));
					seen.add(next.immutable());
				}
			}
		}

		return false;
	}
}
