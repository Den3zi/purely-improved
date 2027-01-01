package purely.improved.grave;

import purely.improved.api.grave.GraveExtensions;
import purely.improved.api.grave.GraveEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.material.Fluids;
import purely.improved.PurelyImproved;
import purely.improved.config.ModConfig;

import java.util.ArrayList;
import java.util.List;

public final class GraveCreator {
	private static final int SEARCH_RADIUS = 8;
	private static final int SEARCH_UP = 64;

	private GraveCreator() {
	}

	public static void onDeath(ServerPlayer player, ServerLevel level, DamageSource source) {
		// Dying in lava is punished: no grave. Burning to death after getting out still makes one.
		if (player.isInLava() || source.is(DamageTypes.LAVA)) {
			return;
		}

		if (!ModConfig.get().graves || player.isSpectator() || level.getGameRules().get(GameRules.KEEP_INVENTORY)) {
			return;
		}

		Inventory inventory = player.getInventory();
		ItemStack carried = player.containerMenu.getCarried();
		// The same amount vanilla would drop as orbs.
		int xp = Math.min(player.experienceLevel * 7, 100);

		if (inventory.isEmpty() && carried.isEmpty() && xp == 0 && GraveExtensions.all().isEmpty()) {
			return;
		}

		if (!GraveEvents.ALLOW_CREATE.invoker().allow(player, level, source)) {
			return;
		}

		// Find a place first: if there is none, items drop the normal way.
		BlockPos pos = findPlace(level, player.blockPosition());

		if (pos != null) pos = settle(level, pos);

		if (pos == null || !level.setBlockAndUpdate(pos, GraveContent.BLOCK.defaultBlockState())
				|| !(level.getBlockEntity(pos) instanceof GraveBlockEntity grave)) {
			PurelyImproved.LOGGER.warn("No place for a grave of {}", player.getUUID());
			return;
		}

		List<GraveBlockEntity.Entry> content = new ArrayList<>();

		for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
			ItemStack stack = inventory.getItem(slot);

			if (keeps(stack)) {
				content.add(new GraveBlockEntity.Entry(slot, stack.copy()));
				inventory.setItem(slot, ItemStack.EMPTY);
			}
		}

		if (keeps(carried)) {
			content.add(new GraveBlockEntity.Entry(-1, carried.copy()));
			player.containerMenu.setCarried(ItemStack.EMPTY);
		}

		GraveExtensions.all().forEach((id, extension) -> {
			for (ItemStack stack : extension.take(player)) {
				if (!stack.isEmpty()) content.add(new GraveBlockEntity.Entry(-2, stack.copy(), id.toString()));
			}
		});

		if (content.isEmpty() && xp == 0) {
			level.removeBlock(pos, false);
			return;
		}

		grave.fill(player, content, xp);
		BlockState placed = level.getBlockState(pos);
		level.sendBlockUpdated(pos, placed, placed, 3);

		// Nothing is left for vanilla to drop as orbs.
		player.experienceLevel = 0;
		player.experienceProgress = 0;
		player.totalExperience = 0;

		player.sendSystemMessage(Component.translatable("purely-improved.grave.created", pos.getX(), pos.getY(), pos.getZ()));
		GraveEvents.AFTER_CREATE.invoker().created(player, level, pos);
	}

	/** Items with Curse of Vanishing are left for vanilla to destroy. */
	private static boolean keeps(ItemStack stack) {
		return !stack.isEmpty() && !EnchantmentHelper.has(stack, EnchantmentEffectComponents.PREVENT_EQUIPMENT_DROP);
	}

	private static BlockPos findPlace(ServerLevel level, BlockPos death) {
		// A death in the void puts the grave at height 64.
		BlockPos start = death.getY() < level.getMinY() ? death.atY(64)
				: death.atY(Math.min(death.getY(), level.getMaxY()));

		for (int radius = 0; radius <= SEARCH_RADIUS; radius++) {
			BlockPos best = null;

			for (BlockPos candidate : BlockPos.betweenClosed(start.offset(-radius, -radius, -radius), start.offset(radius, radius, radius))) {
				if (isFree(level, candidate) && (best == null || candidate.distSqr(start) < best.distSqr(start))) {
					best = candidate.immutable();
				}
			}

			if (best != null) {
				return best;
			}
		}

		// For example a deep lava lake: look straight up.
		for (int up = SEARCH_RADIUS + 1; up <= SEARCH_UP; up++) {
			if (isFree(level, start.above(up))) {
				return start.above(up);
			}
		}

		return null;
	}

	/** Lowers the grave onto the ground. Stays where it is if there is nothing below (the void). */
	private static BlockPos settle(ServerLevel level, BlockPos pos) {
		BlockPos low = pos;

		while (low.getY() > level.getMinY() && isFree(level, low.below())) {
			low = low.below();
		}

		return low.getY() > level.getMinY() ? low : pos;
	}

	private static boolean isFree(ServerLevel level, BlockPos pos) {
		if (pos.getY() < level.getMinY() || pos.getY() > level.getMaxY() || !level.getWorldBorder().isWithinBounds(pos)) {
			return false;
		}

		BlockState state = level.getBlockState(pos);
		boolean dryOrWater = state.getFluidState().isEmpty() || state.getFluidState().getType() == Fluids.WATER;
		return state.canBeReplaced() && dryOrWater;
	}
}
