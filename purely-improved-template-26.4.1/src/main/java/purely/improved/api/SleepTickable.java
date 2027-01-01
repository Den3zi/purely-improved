package purely.improved.api;

import net.minecraft.server.level.ServerLevel;

/**
 * For a block entity that wants to handle a slept night itself, in one step. Blocks that only need
 * their normal tick repeated go into the block tag sleep_tickable_blocks instead.
 */
public interface SleepTickable {
	void skipTicks(ServerLevel level, long ticks);
}
