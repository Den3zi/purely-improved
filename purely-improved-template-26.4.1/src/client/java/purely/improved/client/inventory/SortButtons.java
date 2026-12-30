package purely.improved.client.inventory;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import purely.improved.client.mixin.ContainerScreenAccessor;
import purely.improved.client.mixin.CreativeTabAccessor;
import purely.improved.config.ModConfig;
import purely.improved.sort.SortPayload;
import purely.improved.sort.Sorting;

import java.text.Collator;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** Three small buttons: A-Z, merge stacks, sort by type. */
public final class SortButtons {
	private static final int SIZE = 11;
	private static final String[] LABELS = {"A", "+", "T"};
	private static final String[] TOOLTIPS = {"name", "merge", "type"};

	private SortButtons() {
	}

	public static void register() {
		ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
			if (!ModConfig.get().sorting || !(screen instanceof AbstractContainerScreen<?> containerScreen)) {
				return;
			}

			for (boolean container : new boolean[]{true, false}) {
				List<Button> buttons = new ArrayList<>();

				if (Sorting.slots(menu(containerScreen), container).isEmpty()) continue;

				for (int i = 0; i < 3; i++) {
					int mode = i;
					Button button = Button.builder(Component.literal(LABELS[i]), pressed -> press(containerScreen, container, mode))
							.bounds(0, 0, SIZE, SIZE)
							.tooltip(Tooltip.create(Component.translatable("purely-improved.sort." + TOOLTIPS[i])))
							.build();
					buttons.add(button);
					Screens.getWidgets(screen).add(button);
				}

				place(containerScreen, container, buttons);
				// The recipe book moves the window and creative tabs change, so keep following.
				ScreenEvents.afterTick(screen).register(current -> place(containerScreen, container, buttons));
			}
		});
	}

	/** The creative screen shows its own menu, the server only knows the player's inventory menu. */
	private static AbstractContainerMenu menu(AbstractContainerScreen<?> screen) {
		return screen instanceof CreativeModeInventoryScreen
				? Minecraft.getInstance().player.inventoryMenu : screen.getMenu();
	}

	private static void place(AbstractContainerScreen<?> screen, boolean container, List<Button> buttons) {
		ContainerScreenAccessor accessor = (ContainerScreenAccessor) screen;
		boolean creative = screen instanceof CreativeModeInventoryScreen;
		boolean visible = !creative || CreativeTabAccessor.purelyImproved$getSelectedTab().getType() == CreativeModeTab.Type.INVENTORY;

		// Just above the slots they belong to, at the right edge of the window.
		int top = creative ? 54 : Sorting.slots(screen.getMenu(), container).stream().mapToInt(slot -> slot.y).min().orElse(18);
		int x = accessor.purelyImproved$getLeftPos() + accessor.purelyImproved$getImageWidth() - 7 - 3 * (SIZE + 1);
		int y = accessor.purelyImproved$getTopPos() + top - SIZE - 1;

		for (int i = 0; i < buttons.size(); i++) {
			Button button = buttons.get(i);
			button.setX(x + i * (SIZE + 1));
			button.setY(y);
			button.setVisible(visible);
		}
	}

	private static void press(AbstractContainerScreen<?> screen, boolean container, int mode) {
		AbstractContainerMenu menu = menu(screen);
		List<ItemStack> stacks = Sorting.slots(menu, container).stream().map(Slot::getItem).filter(stack -> !stack.isEmpty()).toList();
		List<Identifier> ranking = new ArrayList<>();

		if (mode != 1) {
			String language = Minecraft.getInstance().getLanguageManager().getSelected();
			Collator collator = Collator.getInstance(Locale.forLanguageTag(language.substring(0, 2)));
			Comparator<ItemStack> order = Comparator.comparing(stack -> stack.getHoverName().getString(), collator::compare);

			if (mode == 2) {
				order = Comparator.<ItemStack>comparingInt(SortButtons::category).thenComparing(order);
			}

			stacks.stream().sorted(order)
					.map(stack -> BuiltInRegistries.ITEM.getKey(stack.getItem()))
					.distinct()
					.forEach(ranking::add);
		}

		ClientPlayNetworking.send(new SortPayload(menu.containerId, container, mode == 1, ranking));
	}

	// Tools, weapons, armor, food, blocks, everything else.
	private static int category(ItemStack stack) {
		if (stack.is(ItemTags.PICKAXES) || stack.is(ItemTags.AXES) || stack.is(ItemTags.SHOVELS) || stack.is(ItemTags.HOES)
				|| stack.is(Items.SHEARS) || stack.is(Items.FISHING_ROD) || stack.is(Items.FLINT_AND_STEEL)) return 0;
		if (stack.is(ItemTags.SWORDS) || stack.is(Items.BOW) || stack.is(Items.CROSSBOW) || stack.is(Items.TRIDENT)
				|| stack.is(Items.MACE) || stack.is(ItemTags.ARROWS)) return 1;
		if (stack.is(ItemTags.HEAD_ARMOR) || stack.is(ItemTags.CHEST_ARMOR) || stack.is(ItemTags.LEG_ARMOR)
				|| stack.is(ItemTags.FOOT_ARMOR)) return 2;
		if (stack.has(DataComponents.FOOD)) return 3;
		if (stack.getItem() instanceof BlockItem) return 4;
		return 5;
	}
}
