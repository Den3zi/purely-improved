package purely.improved;

import net.fabricmc.api.ModInitializer;

import net.minecraft.resources.Identifier;
import purely.improved.config.ModConfig;
import purely.improved.grave.GraveContent;
import purely.improved.nametag.NameTags;
import purely.improved.sleep.SafeSleep;
import purely.improved.sleep.SleepCooking;
import purely.improved.sleep.StrawBeds;
import purely.improved.sort.Sorting;
import purely.improved.cooking.CampfireFood;
import purely.improved.cooking.ModItems;
import purely.improved.fire.FireTypes;
import purely.improved.leaves.LeafPiles;
import purely.improved.mount.BoatBanners;
import purely.improved.mount.HorseGear;
import purely.improved.advancement.AdvancementLinks;
import purely.improved.world.Loaded;
import purely.improved.world.Paintings;
import purely.improved.station.Stations;
import purely.improved.mount.Horses;
import purely.improved.world.ThornProtection;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class PurelyImproved implements ModInitializer {
	public static final String MOD_ID = "purely-improved";

	// This logger is used to write text to the console and the log file.
	// It is considered best practice to use your mod id as the logger's name.
	// That way, it's clear which mod wrote info, warnings, and errors.
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		// This code runs as soon as Minecraft is in a mod-load-ready state.
		// However, some things (like resources) may still be uninitialized.
		// Proceed with mild caution.

		ModConfig.load();
		Loaded.register();
		GraveContent.register();
		Sorting.register();
		SafeSleep.register();
		StrawBeds.register();
		SleepCooking.register();
		NameTags.register();
		ThornProtection.register();
		ModItems.register();
		CampfireFood.register();
		LeafPiles.register();
		FireTypes.init();
		Horses.register();
		BoatBanners.register();
		HorseGear.register();
		ModCreativeTab.register();
		Paintings.register();
		Stations.register();
		AdvancementLinks.register();
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
