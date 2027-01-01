package purely.improved.api;

import net.minecraft.world.inventory.AbstractContainerMenu;

import java.util.ArrayList;
import java.util.List;

/** Menus of other mods that should get the sort, take all and deposit buttons. */
public final class SortableContainers {
	private static final List<Class<? extends AbstractContainerMenu>> MENUS = new ArrayList<>();

	private SortableContainers() {
	}

	/** Every slot of such a menu that is not the player's inventory counts as storage. */
	public static void register(Class<? extends AbstractContainerMenu> menu) {
		MENUS.add(menu);
	}

	public static boolean contains(AbstractContainerMenu menu) {
		return MENUS.stream().anyMatch(type -> type.isInstance(menu));
	}
}
