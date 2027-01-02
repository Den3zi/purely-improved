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
	 * upright axis (degrees). A flat item lies down unless upright is set. A floating item turns and
	 * bobs; if it is placed away from the middle of the block, it also circles around the middle.
	 */
	public record Place(float x, float y, float z, float yaw, float scale, boolean upright, boolean floating) {
		public Place(float x, float y, float z, float yaw, float scale, boolean upright) {
			this(x, y, z, yaw, scale, upright, false);
		}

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

	static {
		// The item floats under the book, lapis circles around it.
		register(VisualWorkstations.ENCHANTING, (slot, state, viewer) ->
				new Place(slot == 0 ? 0.5F : 0.82F, 0.8F, 0.5F, 0.0F, slot == 0 ? 0.24F : 0.14F, true, true));
		// On the two bearings beside the wheel.
		register(VisualWorkstations.GRINDSTONE, (slot, state, viewer) -> {
			Direction side = facing(state, viewer).getClockWise();
			float out = slot == 0 ? -0.31F : 0.31F;
			return new Place(0.5F + side.getStepX() * out, 0.8125F, 0.5F + side.getStepZ() * out,
					180.0F - facing(state, viewer).toYRot(), 0.14F, false);
		});
		// In front of the saw blade.
		register(VisualWorkstations.STONECUTTER, (slot, state, viewer) -> {
			Direction front = facing(state, viewer);
			return new Place(0.5F + front.getStepX() * 0.27F, 0.5625F, 0.5F + front.getStepZ() * 0.27F,
					-front.toYRot(), 0.24F, false);
		});
		// Template, equipment and material in a row.
		register(VisualWorkstations.SMITHING, (slot, state, viewer) -> {
			Direction right = viewer.getClockWise();
			float across = (slot - 1) * 0.28F;
			return new Place(0.5F + right.getStepX() * across, 1.0F, 0.5F + right.getStepZ() * across,
					180.0F - viewer.toYRot(), 0.22F, false);
		});
		// The banner hangs on the front, dye and pattern lie on the top edge above it.
		register(VisualWorkstations.LOOM, (slot, state, viewer) -> {
			Direction front = facing(state, viewer);

			if (slot == 0) {
				return new Place(0.5F + front.getStepX() * 0.53F, 0.2F, 0.5F + front.getStepZ() * 0.53F,
						-front.toYRot(), 0.4F, true);
			}

			Direction side = front.getClockWise();
			float across = slot == 1 ? -0.2F : 0.2F;
			return new Place(0.5F + front.getStepX() * 0.32F + side.getStepX() * across, 1.0F,
					0.5F + front.getStepZ() * 0.32F + side.getStepZ() * across, -front.toYRot(), 0.18F, false);
		});
		// The map in the middle, the second item in a corner.
		register(VisualWorkstations.CARTOGRAPHY, (slot, state, viewer) -> {
			Direction right = viewer.getClockWise();
			float across = slot == 0 ? 0.0F : 0.32F;
			float away = slot == 0 ? 0.0F : 0.32F;
			return new Place(0.5F + right.getStepX() * across + viewer.getStepX() * away, slot == 0 ? 1.0F : 1.02F,
					0.5F + right.getStepZ() * across + viewer.getStepZ() * away,
					180.0F - viewer.toYRot(), slot == 0 ? 0.55F : 0.18F, false);
		});
	}

	// The side the block faces, or the viewer for blocks without one.
	private static Direction facing(BlockState state, Direction viewer) {
		return state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)
				? state.getValue(BlockStateProperties.HORIZONTAL_FACING) : viewer.getOpposite();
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
