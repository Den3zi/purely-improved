package purely.improved.sort;

import purely.improved.api.SortableContainers;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.DispenserMenu;
import net.minecraft.world.inventory.HopperMenu;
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
		boolean isContainer = menu instanceof ChestMenu || menu instanceof ShulkerBoxMenu
				|| menu instanceof HopperMenu || menu instanceof DispenserMenu
				|| SortableContainers.contains(menu);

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

		if (payload.action() == SortPayload.TRANSFER) {
			transfer(player, menu, payload.container());
			menu.broadcastChanges();
			return;
		}

		List<ItemStack> stacks = new ArrayList<>();
		slots.forEach(slot -> stacks.add(slot.getItem().copy()));
		merge(stacks);

		if (payload.action() == SortPayload.MERGE) {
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

	/**
	 * takeAll moves the whole container into the inventory, hotbar included.
	 * Otherwise the three main rows deposit the items the container already holds.
	 */
	private static void transfer(ServerPlayer player, AbstractContainerMenu menu, boolean takeAll) {
		List<Slot> container = slots(menu, true);

		if (container.isEmpty()) return;

		List<Slot> from = takeAll ? container : slots(menu, false);
		List<Slot> to = takeAll ? menu.slots.stream()
				.filter(slot -> slot.container instanceof Inventory && slot.getContainerSlot() < 36).toList() : container;
		// Remembered before moving, so it does not matter in which order the stacks go.
		List<ItemStack> held = container.stream().map(slot -> slot.getItem().copy()).filter(stack -> !stack.isEmpty()).toList();

		for (Slot source : from) {
			ItemStack stack = source.getItem().copy();

			if (stack.isEmpty() || !source.mayPickup(player)
					|| !takeAll && held.stream().noneMatch(item -> ItemStack.isSameItemSameComponents(item, stack))) {
				continue;
			}

			// First top up matching stacks, then use empty slots. What does not fit stays.
			for (int pass = 0; pass < 2; pass++) {
				for (Slot target : to) {
					if (stack.isEmpty() || !target.mayPlace(stack)) continue;

					ItemStack there = target.getItem();

					if (pass == 0 && !there.isEmpty() && ItemStack.isSameItemSameComponents(there, stack)) {
						int moved = Math.max(0, Math.min(stack.getCount(), target.getMaxStackSize(stack) - there.getCount()));
						target.set(there.copyWithCount(there.getCount() + moved));
						stack.shrink(moved);
					} else if (pass == 1 && there.isEmpty()) {
						target.set(stack.split(target.getMaxStackSize(stack)));
					}
				}
			}

			source.set(stack);
		}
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
