package purely.improved.client.mount;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import purely.improved.PurelyImproved;
import purely.improved.config.ModConfig;

/** The game draws the jump bar itself; this only marks the last two notches orange. */
public final class BoatJump {
	private BoatJump() {
	}

	public static void register() {
		HudElementRegistry.addLast(PurelyImproved.id("boat_jump_zone"), graphics -> {
			Minecraft client = Minecraft.getInstance();

			if (!ModConfig.get().boatJump || client.player == null
					|| !(client.player.getVehicle() instanceof AbstractBoat boat) || boat.getFirstPassenger() != client.player) {
				return;
			}

			int x = (graphics.guiWidth() - 182) / 2;
			int y = graphics.guiHeight() - 29;
			graphics.fill(x + 162, y + 1, x + 181, y + 4, 0xB0FF8C00);
		});
	}
}
