package purely.improved.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import purely.improved.client.grave.GraveLabel;
import purely.improved.client.inventory.FlyingItems;
import purely.improved.client.inventory.ScrollTransfer;
import purely.improved.client.inventory.SortButtons;
import purely.improved.client.light.DynamicLights;
import purely.improved.client.blur.ScreenBlur;
import purely.improved.client.fire.FireParticles;
import purely.improved.client.leaves.LeafPileColours;
import purely.improved.client.mount.BoatJump;
import purely.improved.client.mount.HorseSwim;
import purely.improved.client.mount.HorseSprintKey;
import purely.improved.client.mount.HorseGearClient;
import purely.improved.client.advancement.AdvancementOpener;
import purely.improved.client.station.StationRenderer;
import purely.improved.client.combat.AttackThroughPlants;
import purely.improved.client.nametag.NameTagScreen;
import purely.improved.client.zoom.SpyglassZoom;

public class PurelyImprovedClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		ClientTickEvents.END_CLIENT_TICK.register(DynamicLights::tick);
		GraveLabel.register();
		ScrollTransfer.register();
		FlyingItems.register();
		SortButtons.register();
		SpyglassZoom.register();
		ScreenBlur.register();
		NameTagScreen.register();
		AttackThroughPlants.register();
		FireParticles.register();
		LeafPileColours.register();
		BoatJump.register();
		HorseSwim.register();
		HorseSprintKey.register();
		HorseGearClient.register();
		AdvancementOpener.register();
		StationRenderer.register();
	}
}
