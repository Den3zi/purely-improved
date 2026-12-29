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

	private record Flight(ItemStack stack, int fromX, int fromY, int toX, int toY, long start) {
	}

	private static final List<Flight> FLIGHTS = new ArrayList<>();
	private static List<ItemStack> before;

	private FlyingItems() {
	}

	public static void register() {
		ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
			if (screen instanceof AbstractContainerScreen<?> container) {
				FLIGHTS.clear();
				ScreenEvents.afterExtract(screen).register((current, graphics) -> draw(container, graphics));
			}
		});
	}

	public static void beforeClick(AbstractContainerScreen<?> screen, ContainerInput input) {
		before = null;

		if (ModConfig.get().flyingItems && (input == ContainerInput.QUICK_MOVE || input == ContainerInput.PICKUP_ALL)) {
			before = screen.getMenu().slots.stream().map(slot -> slot.getItem().copy()).toList();
		}
	}

	public static void afterClick(AbstractContainerScreen<?> screen, int slotId, ContainerInput input) {
		List<Slot> slots = screen.getMenu().slots;

		if (before == null || slotId < 0 || slotId >= slots.size() || before.size() != slots.size()) {
			before = null;
			return;
		}

		Slot clicked = slots.get(slotId);

		for (int i = 0; i < slots.size(); i++) {
			if (i == slotId) continue;

			Slot slot = slots.get(i);
			ItemStack old = before.get(i);
			ItemStack now = slot.getItem();

			if (input == ContainerInput.QUICK_MOVE && now.getCount() > (old.isEmpty() ? 0 : old.getCount())) {
				fly(now, clicked, slot);
			} else if (input == ContainerInput.PICKUP_ALL && !old.isEmpty() && now.getCount() < old.getCount()) {
				fly(old, slot, clicked);
			}
		}

		before = null;
	}

	public static void fly(ItemStack stack, Slot from, Slot to) {
		if (ModConfig.get().flyingItems && FLIGHTS.size() < 64) {
			FLIGHTS.add(new Flight(stack.copy(), from.x, from.y, to.x, to.y, System.nanoTime()));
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
