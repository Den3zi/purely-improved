package purely.improved.sort;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.ShulkerBoxMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.component.BundleContents;
import purely.improved.config.ModConfig;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** The server does the moving, so items can not be duplicated or lost. */
public final class Sorting {
	private Sorting() {
	}

	public static void register() {
		PayloadTypeRegistry.serverboundPlay().register(SortPayload.TYPE, SortPayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(SortPayload.TYPE, (payload, context) -> handle(context.player(), payload));
	}

	/** Container slots, or the three main rows of the player. Hotbar, armor and off hand are never touched. */
	public static List<Slot> slots(AbstractContainerMenu menu, boolean container) {
		boolean isContainer = menu instanceof ChestMenu || menu instanceof ShulkerBoxMenu;

		if (container ? !isContainer : !(isContainer || menu instanceof InventoryMenu)) {
			return List.of();
		}

		return menu.slots.stream().filter(slot -> {
			if (slot.container instanceof Inventory) {
				return !container && slot.getContainerSlot() >= 9 && slot.getContainerSlot() < 36;
			}

			// An ender chest is a chest menu too, so every non player slot counts here.
			return container;
		}).toList();
	}

	private static void handle(ServerPlayer player, SortPayload payload) {
		AbstractContainerMenu menu = player.containerMenu;

		if (!ModConfig.get().sorting || player.isSpectator() || menu.containerId != payload.containerId() || !menu.stillValid(player)) {
			return;
		}

		List<Slot> slots = slots(menu, payload.container());

		if (slots.isEmpty()) {
			return;
		}

		List<ItemStack> stacks = new ArrayList<>();
		slots.forEach(slot -> stacks.add(slot.getItem().copy()));
		merge(stacks);

		if (payload.mergeOnly()) {
			fillBundles(stacks);
		} else {
			List<Identifier> ranking = payload.ranking();
			stacks.removeIf(ItemStack::isEmpty);
			stacks.sort(Comparator.<ItemStack>comparingInt(stack -> {
				int rank = ranking.indexOf(BuiltInRegistries.ITEM.getKey(stack.getItem()));
				return rank < 0 ? Integer.MAX_VALUE : rank;
			}).thenComparing(Comparator.comparingInt(ItemStack::getCount).reversed()));
		}

		for (int i = 0; i < slots.size(); i++) {
			slots.get(i).set(i < stacks.size() ? stacks.get(i) : ItemStack.EMPTY);
		}

		menu.broadcastChanges();
	}

	private static void merge(List<ItemStack> stacks) {
		for (int i = 0; i < stacks.size(); i++) {
			ItemStack target = stacks.get(i);

			for (int j = i + 1; j < stacks.size() && !target.isEmpty() && target.getCount() < target.getMaxStackSize(); j++) {
				ItemStack source = stacks.get(j);

				if (ItemStack.isSameItemSameComponents(target, source)) {
					int moved = Math.min(source.getCount(), target.getMaxStackSize() - target.getCount());
					target.grow(moved);
					source.shrink(moved);
				}
			}
		}
	}

	/** A bundle only receives items it already holds. */
	private static void fillBundles(List<ItemStack> stacks) {
		for (ItemStack bundle : stacks) {
			BundleContents contents = bundle.get(DataComponents.BUNDLE_CONTENTS);

			if (contents == null || contents.items().isEmpty() || bundle.getCount() != 1) {
				continue;
			}

			BundleContents.Mutable mutable = contents.asMutable();

			for (ItemStack stack : stacks) {
				if (stack == bundle || stack.isEmpty()) continue;

				for (ItemStackTemplate held : contents.items()) {
					if (ItemStack.isSameItemSameComponents(held.create(), stack)) {
						mutable.tryInsert(stack);
						break;
					}
				}
			}

			bundle.set(DataComponents.BUNDLE_CONTENTS, mutable.toImmutable());
		}
	}
}
