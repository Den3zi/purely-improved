package purely.improved.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import purely.improved.PurelyImproved;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class ModConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("purely-improved.json");
	private static ModConfig instance = new ModConfig();

	public boolean enabled = true;
	public boolean heldItems = true;
	public boolean droppedItems = true;
	public boolean burningEntities = true;
	public boolean graves = true;
	public boolean paintingSwap = true;
	public boolean advancementLinks = true;
	public boolean weatherGrowth = true;
	public boolean betterHorses = true;
	public boolean boatJump = true;
	public boolean boatBanner = true;
	public boolean colouredFire = true;
	public boolean campfireKeepsFood = true;
	public boolean leafPiles = true;
	public boolean doubleDoors = true;
	public boolean cactusKeepsItems = true;
	public boolean thornProtection = true;
	public boolean nameTags = true;
	public boolean attackThroughPlants = true;
	public boolean spyglassZoom = true;
	public boolean screenBlur = true;
	public boolean sleepCooking = true;
	public boolean sorting = true;
	public boolean safeSleep = true;
	public boolean reusableStrawBed = true;
	public boolean scrollTransfer = true;
	public boolean flyingItems = true;

	public static ModConfig get() {
		return instance;
	}

	public static void load() {
		if (!Files.exists(FILE)) {
			return;
		}

		try {
			ModConfig loaded = GSON.fromJson(Files.readString(FILE), ModConfig.class);
			if (loaded != null) instance = loaded;
		} catch (IOException | RuntimeException e) {
			PurelyImproved.LOGGER.warn("Could not read config, using defaults", e);
		}
	}

	public static void save() {
		try {
			Files.writeString(FILE, GSON.toJson(instance));
		} catch (IOException e) {
			PurelyImproved.LOGGER.warn("Could not save config", e);
		}
	}
}
