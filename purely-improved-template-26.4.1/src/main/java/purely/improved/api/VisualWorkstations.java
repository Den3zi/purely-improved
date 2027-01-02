package purely.improved.api;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.level.block.state.BlockState;
import purely.improved.PurelyImproved;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/**
 * Workstations that keep their input items in the world and share them between players.
 * Register yours while your mod is starting; for the picture on the block see client.api.StationLayouts.
 */
public final class VisualWorkstations {
	/** firstSlot and slots name the input slots inside the menu; never include a result slot. */
	public record Station(Identifier id, Predicate<BlockState> block, Predicate<AbstractContainerMenu> menu,
			int firstSlot, int slots) {
	}

	public static final Identifier CRAFTING = PurelyImproved.id("crafting_table");
	public static final Identifier ANVIL = PurelyImproved.id("anvil");

	private static final List<Station> STATIONS = new ArrayList<>();

	static {
		register(new Station(CRAFTING, tag("crafting_stations"), menu -> menu instanceof CraftingMenu, 1, 9));
		register(new Station(ANVIL, tag("anvil_stations"), menu -> menu instanceof AnvilMenu, 0, 2));
	}

	private VisualWorkstations() {
	}

	private static Predicate<BlockState> tag(String name) {
		var key = TagKey.create(Registries.BLOCK, PurelyImproved.id(name));
		return state -> state.is(key);
	}

	/** Later registrations win, so an add-on can replace a station of the base mod. */
	public static void register(Station station) {
		STATIONS.add(0, station);
	}

	public static Station of(BlockState state) {
		for (Station station : STATIONS) {
			if (station.block().test(state)) return station;
		}

		return null;
	}
}
