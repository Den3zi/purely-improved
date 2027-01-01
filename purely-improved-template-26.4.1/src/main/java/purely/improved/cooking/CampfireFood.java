package purely.improved.cooking;

import purely.improved.api.PurelyTags;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.CampfireBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import purely.improved.config.ModConfig;

/**
 * Cooked food waits on the campfire and turns to ash after a while.
 * The moment it was ready is stored on the item itself, so it is saved with the world.
 */
public final class CampfireFood {
	/** Ticks until ready food burns: 6000 = 5 minutes. */
	private static final long BURN_TICKS = 6000;
	private static final String KEY = "purely_improved_ready";

	private CampfireFood() {
	}

	public static void register() {
		UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
			BlockPos pos = hit.getBlockPos();

			if (player.isSpectator() || player.isShiftKeyDown()
					|| !(level.getBlockEntity(pos) instanceof CampfireBlockEntity campfire) || !hasReady(campfire)) {
				return InteractionResult.PASS;
			}

			if (level instanceof ServerLevel server) {
				NonNullList<ItemStack> items = campfire.getItems();

				for (int i = 0; i < items.size(); i++) {
					if (isReady(items.get(i))) {
						ItemStack food = items.get(i).copy();
						strip(food);
						items.set(i, ItemStack.EMPTY);
						Block.popResource(server, pos.above(), food);
					}
				}

				changed(server, pos, campfire);
			}

			return InteractionResult.SUCCESS;
		});

		// Food that drops because the campfire was broken must stack normally again.
		ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
			if (entity instanceof ItemEntity item && isReady(item.getItem())) {
				ItemStack stack = item.getItem().copy();
				strip(stack);
				item.setItem(stack);
			}
		});
	}

	public static boolean isReady(ItemStack stack) {
		CustomData data = stack.get(DataComponents.CUSTOM_DATA);
		return data != null && data.copyTag().contains(KEY);
	}

	public static ItemStack markReady(ItemStack stack, long time) {
		ItemStack marked = stack.copy();

		if (!isReady(marked)) {
			CustomData.update(DataComponents.CUSTOM_DATA, marked, tag -> tag.putLong(KEY, time));
		}

		return marked;
	}

	private static void strip(ItemStack stack) {
		CompoundTag tag = stack.get(DataComponents.CUSTOM_DATA).copyTag();
		tag.remove(KEY);

		if (tag.isEmpty()) {
			stack.remove(DataComponents.CUSTOM_DATA);
		} else {
			stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
		}
	}

	private static boolean hasReady(CampfireBlockEntity campfire) {
		return campfire.getItems().stream().anyMatch(CampfireFood::isReady);
	}

	/** Burns old food. Returns true if only ready food is left, so there is nothing to cook. */
	public static boolean tick(ServerLevel level, BlockPos pos, CampfireBlockEntity campfire) {
		NonNullList<ItemStack> items = campfire.getItems();
		boolean cooking = false;

		for (int i = 0; i < items.size(); i++) {
			ItemStack stack = items.get(i);

			if (!isReady(stack)) {
				cooking |= !stack.isEmpty();
				continue;
			}

			long readyAt = stack.get(DataComponents.CUSTOM_DATA).copyTag().getLongOr(KEY, 0L);

			if (!stack.is(ModItems.ASH) && !stack.is(PurelyTags.NEVER_BURNS) && level.getGameTime() - readyAt >= BURN_TICKS) {
				items.set(i, markReady(new ItemStack(ModItems.ASH), level.getGameTime()));
				changed(level, pos, campfire);
			}
		}

		return !cooking && hasReady(campfire);
	}

	private static void changed(ServerLevel level, BlockPos pos, CampfireBlockEntity campfire) {
		campfire.setChanged();
		BlockState state = level.getBlockState(pos);
		level.sendBlockUpdated(pos, state, state, 3);
	}

	public static boolean enabled() {
		return ModConfig.get().campfireKeepsFood;
	}
}
