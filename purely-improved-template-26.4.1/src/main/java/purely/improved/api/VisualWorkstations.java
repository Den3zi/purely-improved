package purely.improved.api;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.EnchantmentMenu;
import net.minecraft.world.inventory.GrindstoneMenu;
import net.minecraft.world.inventory.StonecutterMenu;
import net.minecraft.world.inventory.SmithingMenu;
import net.minecraft.world.inventory.LoomMenu;
import net.minecraft.world.inventory.CartographyTableMenu;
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

	public static final Identifier ENCHANTING = PurelyImproved.id("enchanting_table");
	public static final Identifier GRINDSTONE = PurelyImproved.id("grindstone");
	public static final Identifier STONECUTTER = PurelyImproved.id("stonecutter");
	public static final Identifier SMITHING = PurelyImproved.id("smithing_table");
	public static final Identifier LOOM = PurelyImproved.id("loom");
	public static final Identifier CARTOGRAPHY = PurelyImproved.id("cartography_table");

	private static final List<Station> STATIONS = new ArrayList<>();

	static {
		register(new Station(CRAFTING, tag("crafting_stations"), menu -> menu instanceof CraftingMenu, 1, 9));
		register(new Station(ANVIL, tag("anvil_stations"), menu -> menu instanceof AnvilMenu, 0, 2));
		register(new Station(ENCHANTING, tag("enchanting_stations"), menu -> menu instanceof EnchantmentMenu, 0, 2));
		register(new Station(GRINDSTONE, tag("grindstone_stations"), menu -> menu instanceof GrindstoneMenu, 0, 2));
		register(new Station(STONECUTTER, tag("stonecutter_stations"), menu -> menu instanceof StonecutterMenu, 0, 1));
		register(new Station(SMITHING, tag("smithing_stations"), menu -> menu instanceof SmithingMenu, 0, 3));
		register(new Station(LOOM, tag("loom_stations"), menu -> menu instanceof LoomMenu, 0, 3));
		register(new Station(CARTOGRAPHY, tag("cartography_stations"), menu -> menu instanceof CartographyTableMenu, 0, 2));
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
