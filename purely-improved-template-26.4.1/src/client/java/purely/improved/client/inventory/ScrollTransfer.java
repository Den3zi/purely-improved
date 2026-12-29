package purely.improved.client.inventory;

import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.gui.components.inventory.SlotGroup;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import purely.improved.client.mixin.ContainerScreenAccessor;
import purely.improved.config.ModConfig;

/**
 * Scroll down sends one item from the hovered slot to the other side, scroll up brings one back.
 * The sides are inventory and container, or hotbar and the rest in the player's own inventory.
 * It only uses normal clicks, so it also works on servers.
 */
public final class ScrollTransfer {
	private ScrollTransfer() {
	}

	public static void register() {
		ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
			if (screen instanceof AbstractContainerScreen<?> container && !(screen instanceof CreativeModeInventoryScreen)) {
				ScreenMouseEvents.allowMouseScroll(screen).register((current, mouseX, mouseY, horizontal, vertical) ->
						!scroll(container, vertical));
			}
		});
	}

	/** Returns true if the scroll was used to move an item. */
	private static boolean scroll(AbstractContainerScreen<?> screen, double amount) {
		if (!ModConfig.get().scrollTransfer || amount == 0 || !screen.getMenu().getCarried().isEmpty()) {
			return false;
		}

		SlotWidget hovered = ((ContainerScreenAccessor) screen).purelyImproved$getHoveredSlot();

		if (hovered == null || !hovered.slot().hasItem() || side(screen, hovered.slot()) < 0) {
			return false;
		}

		if (amount < 0) {
			sendOne(screen, hovered);
		} else {
			bringOne(screen, hovered);
		}

		return true;
	}

	/** 0 or 1 for the two sides, -1 for slots that are never a target (armor, off hand, crafting). */
	private static int side(AbstractContainerScreen<?> screen, Slot slot) {
		boolean ownInventory = screen.getMenu() instanceof InventoryMenu;

		if (slot.container instanceof Inventory) {
			int index = slot.getContainerSlot();
			if (index >= 36) return -1;
			return ownInventory && index >= 9 ? 1 : 0;
		}

		return ownInventory ? -1 : 1;
	}

	private static void sendOne(AbstractContainerScreen<?> screen, SlotWidget from) {
		ItemStack stack = from.slot().getItem().copy();
		SlotWidget target = find(screen, from, stack, false);

		if (target == null) target = find(screen, from, stack, true);
		if (target == null) return;

		// A result slot cannot take items back, so its whole stack is moved at once.
		if (!from.slot().mayPlace(stack)) {
			click(screen, from, 0, ContainerInput.QUICK_MOVE);
			return;
		}

		moveOne(screen, from, target);
	}

	private static void bringOne(AbstractContainerScreen<?> screen, SlotWidget to) {
		Slot slot = to.slot();
		ItemStack stack = slot.getItem().copy();

		if (!slot.mayPlace(stack) || stack.getCount() >= slot.getMaxStackSize(stack)) return;

		for (SlotGroup group : ((ContainerScreenAccessor) screen).purelyImproved$getSlotGroups()) {
			for (SlotWidget widget : group.children()) {
				Slot source = widget.slot();

				if (side(screen, source) >= 0 && side(screen, source) != side(screen, slot)
						&& source.mayPlace(stack) && ItemStack.isSameItemSameComponents(source.getItem(), stack)) {
					moveOne(screen, widget, to);
					return;
				}
			}
		}
	}

	private static SlotWidget find(AbstractContainerScreen<?> screen, SlotWidget from, ItemStack stack, boolean empty) {
		for (SlotGroup group : ((ContainerScreenAccessor) screen).purelyImproved$getSlotGroups()) {
			for (SlotWidget widget : group.children()) {
				Slot slot = widget.slot();
				int side = side(screen, slot);

				if (side < 0 || side == side(screen, from.slot()) || !slot.mayPlace(stack)) continue;

				ItemStack there = slot.getItem();
				boolean fits = empty ? there.isEmpty()
						: ItemStack.isSameItemSameComponents(there, stack) && there.getCount() < slot.getMaxStackSize(stack);

				if (fits) return widget;
			}
		}

		return null;
	}

	/** Pick up the stack, put one item down, put the rest back. */
	private static void moveOne(AbstractContainerScreen<?> screen, SlotWidget from, SlotWidget to) {
		ItemStack one = from.slot().getItem().copyWithCount(1);
		ItemStack previous = to.slot().getItem().copy();
		click(screen, from, 0, ContainerInput.PICKUP);
		click(screen, to, 1, ContainerInput.PICKUP);

		if (!screen.getMenu().getCarried().isEmpty()) {
			click(screen, from, 0, ContainerInput.PICKUP);
		}

		FlyingItems.fly(one, from.slot(), to.slot(), previous);
	}

	private static void click(AbstractContainerScreen<?> screen, SlotWidget widget, int button, ContainerInput input) {
		((ContainerScreenAccessor) screen).purelyImproved$slotClicked(widget, widget.slot().index, button, input);
	}
}
