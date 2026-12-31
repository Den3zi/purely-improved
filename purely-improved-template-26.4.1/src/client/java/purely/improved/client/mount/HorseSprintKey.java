package purely.improved.client.mount;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import purely.improved.mount.HorseSprintPayload;
import purely.improved.mount.Horses;

public final class HorseSprintKey {
	private HorseSprintKey() {
	}

	public static void register() {
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			boolean pressed = false;

			// Counts real presses, also when sprint is set to "toggle" in the options.
			while (client.options.keySprint.consumeClick()) pressed = true;

			if (pressed && client.player != null && client.player.getVehicle() != null
					&& Horses.isRiddenHorse(client.player.getVehicle())) {
				ClientPlayNetworking.send(new HorseSprintPayload(true));
			}
		});
	}
}
