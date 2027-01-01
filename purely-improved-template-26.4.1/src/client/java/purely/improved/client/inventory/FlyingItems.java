package purely.improved.client.inventory;

import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import purely.improved.client.mixin.ContainerScreenAccessor;
import purely.improved.config.ModConfig;

import java.util.ArrayList;
import java.util.List;

/** Purely visual: the item is already in its new slot while a copy flies there. */
public final class FlyingItems {
	private static final long DURATION = 180_000_000L;

	private record Flight(ItemStack stack, ItemStack previous, int fromX, int fromY, int toX, int toY, long start) {
	}

	private static final List<Flight> FLIGHTS = new ArrayList<>();
	private static List<ItemStack> before;

	private FlyingItems() {
	}

	public static void register() {
		ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
			if (screen instanceof AbstractContainerScreen<?> container) {
				watched = null;
				ScreenEvents.afterExtract(screen).register((current, graphics) -> draw(container, graphics));
			}
		});
	}

	// For moves done by the server: remember the slots and animate when the answer arrives.
	private static List<ItemStack> watched;
	private static List<Slot> watchedSlots;
	private static long watchedSince;

	public static void watch(AbstractContainerScreen<?> screen) {
		watchedSlots = List.copyOf(screen.getMenu().slots);
		watched = new ArrayList<>(watchedSlots.stream().map(slot -> slot.getItem().copy()).toList());
		watchedSince = System.nanoTime();
	}

	private static boolean gained(ItemStack old, ItemStack now) {
		return !now.isEmpty() && (old.isEmpty() || now.getCount() > old.getCount());
	}

	/** Called before a slot is drawn, so a new item is never shown ahead of its flight. */
	private static void checkWatched() {
		if (watched == null) return;

		if (System.nanoTime() - watchedSince > 500_000_000L) {
			watched = null;
			return;
		}

		for (int i = 0; i < watchedSlots.size(); i++) {
			ItemStack old = watched.get(i);
			ItemStack now = watchedSlots.get(i).getItem();

			if (!gained(old, now)) continue;

			// This slot gained items: fly them from a slot that lost the same item.
			for (int j = 0; j < watchedSlots.size(); j++) {
				ItemStack source = watched.get(j);

				if (ItemStack.isSameItemSameComponents(source, now) && watchedSlots.get(j).getItem().getCount() < source.getCount()) {
					fly(now, watchedSlots.get(j), watchedSlots.get(i), old);
					watched.set(i, now.copy());
					break;
				}
			}
		}
	}

	public static void beforeClick(AbstractContainerScreen<?> screen, ContainerInput input) {
		before = null;

		if (ModConfig.get().flyingItems && (input == ContainerInput.QUICK_MOVE || input == ContainerInput.PICKUP_ALL)) {
			before = screen.getMenu().slots.stream().map(slot -> slot.getItem().copy()).toList();
		}
	}

	public static void afterClick(AbstractContainerScreen<?> screen, Slot clicked, ContainerInput input) {
		List<Slot> slots = screen.getMenu().slots;

		if (before == null || before.size() != slots.size()) {
			before = null;
			return;
		}

		for (int i = 0; i < slots.size(); i++) {
			if (slots.get(i) == clicked) continue;

			Slot slot = slots.get(i);
			ItemStack old = before.get(i);
			ItemStack now = slot.getItem();

			if (input == ContainerInput.QUICK_MOVE && now.getCount() > (old.isEmpty() ? 0 : old.getCount())) {
				fly(now, clicked, slot, old);
			} else if (input == ContainerInput.PICKUP_ALL && !old.isEmpty() && now.getCount() < old.getCount()) {
				fly(old, slot, clicked, null);
			}
		}

		before = null;
	}

	/** While something flies into a slot, the slot still shows what it held before. */
	public static ItemStack displayed(Slot slot, ItemStack actual) {
		checkWatched();

		// Still waiting for the rest of the server's answer: keep new items hidden.
		if (watched != null) {
			int index = watchedSlots.indexOf(slot);

			if (index >= 0 && gained(watched.get(index), actual)) {
				return watched.get(index);
			}
		}

		long now = System.nanoTime();

		for (Flight flight : FLIGHTS) {
			// Compared by place: a screen opened again has new slot objects.
			if (flight.toX == slot.x && flight.toY == slot.y && flight.previous != null && now - flight.start <= DURATION) {
				return flight.previous;
			}
		}

		return actual;
	}

	/** The same for a place that is not a real slot, like the extra horse slot. */
	public static ItemStack displayedAt(int x, int y, ItemStack actual) {
		long now = System.nanoTime();

		for (Flight flight : FLIGHTS) {
			if (flight.toX == x && flight.toY == y && flight.previous != null && now - flight.start <= DURATION) {
				return flight.previous;
			}
		}

		return actual;
	}

	/** previous is what the target slot shows until the item lands, or null to leave the slot as it is. */
	public static void fly(ItemStack stack, Slot from, Slot to, ItemStack previous) {
		fly(stack, from.x, from.y, to.x, to.y, previous);
	}

	public static void fly(ItemStack stack, int fromX, int fromY, int toX, int toY, ItemStack previous) {
		if (ModConfig.get().flyingItems && FLIGHTS.size() < 64) {
			FLIGHTS.add(new Flight(stack.copy(), previous, fromX, fromY, toX, toY, System.nanoTime()));
		}
	}

	private static void draw(AbstractContainerScreen<?> screen, GuiGraphicsExtractor graphics) {
		long now = System.nanoTime();
		FLIGHTS.removeIf(flight -> now - flight.start > DURATION);
		ContainerScreenAccessor accessor = (ContainerScreenAccessor) screen;

		for (Flight flight : FLIGHTS) {
			float t = (now - flight.start) / (float) DURATION;
			float eased = 1 - (1 - t) * (1 - t);
			int x = accessor.purelyImproved$getLeftPos() + Math.round(flight.fromX + (flight.toX - flight.fromX) * eased);
			int y = accessor.purelyImproved$getTopPos() + Math.round(flight.fromY + (flight.toY - flight.fromY) * eased);
			graphics.item(flight.stack, x, y);
		}
	}
}
