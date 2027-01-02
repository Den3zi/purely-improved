package purely.improved.client.api;

import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import purely.improved.api.VisualWorkstations;

import java.util.HashMap;
import java.util.Map;

/** Where the items of a station are drawn. */
public final class StationLayouts {
	/**
	 * x, y, z are measured from the block's lower north west corner. yaw turns the item around the
	 * upright axis (degrees). A flat item lies down unless upright is set.
	 */
	public record Place(float x, float y, float z, float yaw, float scale, boolean upright) {
	}

	@FunctionalInterface
	public interface Layout {
		/** slot counts from 0 within the station's input slots; viewer is where the last player looked. */
		Place place(int slot, BlockState state, Direction viewer);
	}

	private static final Map<Identifier, Layout> LAYOUTS = new HashMap<>();

	static {
		// The squares drawn on the table are three texture pixels apart (3/16 of a block).
		// A 3 x 3 grid on them, readable from the side of the last player.
		register(VisualWorkstations.CRAFTING, (slot, state, viewer) -> {
			Direction right = viewer.getClockWise();
			float across = (slot % 3 - 1) * 0.1875F;
			float away = (1 - slot / 3) * 0.1875F;
			return new Place(0.5F + right.getStepX() * across + viewer.getStepX() * away, 1.0F,
					0.5F + right.getStepZ() * across + viewer.getStepZ() * away,
					180.0F - viewer.toYRot(), 0.16F, false);
		});
		// Side by side along the length of the anvil.
		register(VisualWorkstations.ANVIL, (slot, state, viewer) -> {
			Direction length = state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)
					? state.getValue(BlockStateProperties.HORIZONTAL_FACING) : viewer.getClockWise();
			float along = slot == 0 ? -0.2F : 0.2F;
			return new Place(0.5F + length.getStepX() * along, 1.0F, 0.5F + length.getStepZ() * along,
					180.0F - viewer.toYRot(), 0.3F, false);
		});
	}

	private StationLayouts() {
	}

	public static void register(Identifier station, Layout layout) {
		LAYOUTS.put(station, layout);
	}

	public static Layout of(Identifier station) {
		return LAYOUTS.get(station);
	}
}
