package purely.improved.sleep;

import purely.improved.api.SleepTickable;
import purely.improved.api.PurelyTags;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerBlockEntityEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BrewingStandBlockEntity;
import net.minecraft.world.level.block.entity.CampfireBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import purely.improved.config.ModConfig;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * When the night is slept through, loaded furnaces, campfires and brewing stands get the skipped ticks.
 * The game's own tick is repeated, so fuel, results and experience work exactly as usual.
 */
public final class SleepCooking {
	private static final Set<BlockEntity> LOADED = new LinkedHashSet<>();
	private static long timeBefore = -1;

	private SleepCooking() {
	}

	public static void register() {
		ServerBlockEntityEvents.BLOCK_ENTITY_LOAD.register((blockEntity, level) -> {
			// The vanilla classes are listed too, so furnaces of other mods built on them work untagged.
			if (blockEntity instanceof SleepTickable || blockEntity.getBlockState().is(PurelyTags.SLEEP_TICKABLE_BLOCKS)
					|| blockEntity instanceof AbstractFurnaceBlockEntity || blockEntity instanceof CampfireBlockEntity
					|| blockEntity instanceof BrewingStandBlockEntity) {
				LOADED.add(blockEntity);
			}
		});
		ServerBlockEntityEvents.BLOCK_ENTITY_UNLOAD.register((blockEntity, level) -> LOADED.remove(blockEntity));
	}

	public static void beforeSkip(ServerLevel level) {
		timeBefore = level.getDefaultClockTime();
	}

	public static void afterSkip(ServerLevel level) {
		if (timeBefore < 0) return;

		long skipped = Math.min(level.getDefaultClockTime() - timeBefore, 24000L);
		timeBefore = -1;

		if (skipped <= 0 || !ModConfig.get().sleepCooking) return;

		List<BlockEntity> blocks = new ArrayList<>(LOADED);
		blocks.forEach(blockEntity -> run(blockEntity, skipped));
	}

	@SuppressWarnings("unchecked")
	private static <T extends BlockEntity> void run(T blockEntity, long ticks) {
		if (!(blockEntity.getLevel() instanceof ServerLevel level)) return;

		if (blockEntity instanceof SleepTickable tickable) {
			tickable.skipTicks(level, ticks);
			return;
		}

		BlockPos pos = blockEntity.getBlockPos();

		for (long i = 0; i < ticks && !blockEntity.isRemoved(); i++) {
			BlockState state = level.getBlockState(pos);

			if (!(state.getBlock() instanceof EntityBlock block)) return;

			BlockEntityTicker<T> ticker = block.getTicker(level, state, (net.minecraft.world.level.block.entity.BlockEntityType<T>) blockEntity.getType());

			if (ticker == null) return;

			ticker.tick(level, pos, state, blockEntity);

			// A furnace that is still not burning has nothing to do.
			if (i > 1 && blockEntity instanceof AbstractFurnaceBlockEntity
					&& !level.getBlockState(pos).getValue(BlockStateProperties.LIT)) {
				return;
			}
		}
	}
}
