package purely.improved.client.mount;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.PlayerRideableJumping;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import purely.improved.config.ModConfig;
import purely.improved.mount.Horses;

/** Colours the last two notches of the jump bar, as part of the bar itself. */
public final class BoatJump {
	// Columns of one notch, shaded like the game's own: light edges, darker middle.
	private static final int[] EDGE = {0xFFFF9A2E, 0xFFF08010, 0xFFFFD27A, 0xFFFFC25C};
	private static final int[] NEAR = {0xFFF58210, 0xFFE06D02, 0xFFFFC560, 0xFFFFB447};
	private static final int[] MIDDLE = {0xFFE87000, 0xFFD06200, 0xFFFFBA45, 0xFFFFA828};

	private BoatJump() {
	}

	public static void register() {
		// Wrapping the bar keeps the colour in its layer: it dims and hides together with it.
		HudElementRegistry.replaceElement(VanillaHudElements.INFO_BAR, original -> graphics -> {
			original.extractRenderState(graphics);
			Minecraft client = Minecraft.getInstance();

			if (client.player == null
					|| !(client.player.getControlledVehicle() instanceof PlayerRideableJumping mount) || !mount.canJump()) {
				return;
			}

			boolean boat = mount instanceof AbstractBoat && ModConfig.get().boatJump;
			boolean horse = ModConfig.get().betterHorses && Horses.isHorse(client.player.getControlledVehicle());

			if (!boat && !horse) return;

			int x = (graphics.guiWidth() - 182) / 2;
			int y = graphics.guiHeight() - 29;
			// The part already charged glows brighter, so the progress stays visible.
			int charged = (int) (client.player.getJumpRidingScale() * 182);

			for (int notch : new int[]{162, 172}) {
				for (int column = 0; column < 9; column++) {
					int[] shades = column == 0 || column == 8 ? EDGE : column == 1 || column == 7 ? NEAR : MIDDLE;
					int light = notch + column < charged ? 2 : 0;
					int left = x + notch + column;
					graphics.fill(left, y + 1, left + 1, y + 2, shades[light]);
					graphics.fill(left, y + 2, left + 1, y + 3, shades[light + 1]);
					graphics.fill(left, y + 3, left + 1, y + 4, shades[light]);
				}
			}
		});
	}
}
