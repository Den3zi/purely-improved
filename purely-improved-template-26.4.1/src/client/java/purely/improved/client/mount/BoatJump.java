package purely.improved.client.mount;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.phys.Vec3;
import purely.improved.config.ModConfig;

/** Hold jump in a boat to charge, let go to hop. The orange part is exactly one block. */
public final class BoatJump {
	private static final int FULL_TICKS = 24;
	private static final float ZONE_START = 0.80F;
	private static final float ZONE_END = 0.92F;
	// Upward speed that lifts a boat by one block. Tune this if the hop is too low or too high.
	private static final double ONE_BLOCK = 0.38;

	private static final Identifier BACKGROUND = Identifier.withDefaultNamespace("hud/jump_bar_background");
	private static final Identifier PROGRESS = Identifier.withDefaultNamespace("hud/jump_bar_progress");

	private static int charge;
	private static boolean overflowed;

	private BoatJump() {
	}

	/** The boat the player steers, or null. */
	private static AbstractBoat steered(Minecraft client) {
		LocalPlayer player = client.player;

		return ModConfig.get().boatJump && player != null && player.getVehicle() instanceof AbstractBoat boat
				&& boat.getFirstPassenger() == player ? boat : null;
	}

	public static void register() {
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			AbstractBoat boat = steered(client);

			if (boat == null) {
				charge = 0;
				overflowed = false;
				return;
			}

			if (client.options.keyJump.isDown()) {
				if (!overflowed && ++charge > FULL_TICKS) {
					// Past the end: start again with a new press.
					charge = 0;
					overflowed = true;
				}

				return;
			}

			if (charge > 0 && onWater(boat)) {
				float progress = charge / (float) FULL_TICKS;
				double power;

				if (progress < ZONE_START) {
					power = ONE_BLOCK * Math.sqrt(progress / ZONE_START);
				} else if (progress <= ZONE_END) {
					power = ONE_BLOCK;
				} else {
					power = ONE_BLOCK * (1 + (progress - ZONE_END));
				}

				Vec3 movement = boat.getDeltaMovement();
				boat.setDeltaMovement(movement.x, power, movement.z);
			}

			charge = 0;
			overflowed = false;
		});

		// The jump bar takes the place of the experience bar.
		HudElementRegistry.replaceElement(VanillaHudElements.INFO_BAR, original -> graphics -> {
			Minecraft client = Minecraft.getInstance();

			if (steered(client) == null) {
				original.extractRenderState(graphics);
				return;
			}

			int x = (graphics.guiWidth() - 182) / 2;
			int y = graphics.guiHeight() - 29;
			int filled = (int) (182.0F * charge / FULL_TICKS);
			graphics.blitSprite(GuiPipeline.TEXTURED, BACKGROUND, x, y, 182, 5);

			if (filled > 0) {
				graphics.blitSprite(GuiPipeline.TEXTURED, PROGRESS, 182, 5, 0, 0, x, y, filled, 5);
			}

			graphics.fill(x + (int) (182 * ZONE_START), y + 1, x + (int) (182 * ZONE_END), y + 4, 0xB0FF8C00);
		});
	}

	private static boolean onWater(AbstractBoat boat) {
		return !boat.level().getFluidState(BlockPos.containing(boat.getX(), boat.getY() - 0.1, boat.getZ())).isEmpty()
				|| boat.isInWater();
	}
}
