package purely.improved.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import purely.improved.PurelyImproved;

import java.io.IOException;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.nio.file.Files;
import java.nio.file.Path;

public class ModConfig {
	/** Marks a switch for the settings screen. A new feature only needs such a field and its name in the language files. */
	@Retention(RetentionPolicy.RUNTIME)
	@Target(ElementType.FIELD)
	public @interface Option {
		/** The section it is listed in. */
		String value();
	}

	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("purely-improved.json");
	private static ModConfig instance = new ModConfig();

	@Option("lighting")
	public boolean enabled = true;
	@Option("lighting")
	public boolean heldItems = true;
	@Option("lighting")
	public boolean droppedItems = true;
	@Option("lighting")
	public boolean burningEntities = true;
	@Option("gravesSection")
	public boolean graves = true;
	@Option("inventory")
	public boolean scrollTransfer = true;
	@Option("inventory")
	public boolean flyingItems = true;
	@Option("sortingSection")
	public boolean sorting = true;
	@Option("sleeping")
	public boolean safeSleep = true;
	@Option("sleeping")
	public boolean reusableStrawBed = true;
	@Option("sleeping")
	public boolean sleepCooking = true;
	@Option("view")
	public boolean spyglassZoom = true;
	@Option("view")
	public boolean screenBlur = true;
	@Option("mobs")
	public boolean nameTags = true;
	@Option("mobs")
	public boolean attackThroughPlants = true;
	@Option("world")
	public boolean visualWorkstations = true;
	@Option("world")
	public boolean doubleDoors = true;
	@Option("world")
	public boolean cactusKeepsItems = true;
	@Option("world")
	public boolean thornProtection = true;
	@Option("world")
	public boolean colouredFire = true;
	@Option("world")
	public boolean campfireKeepsFood = true;
	@Option("world")
	public boolean leafPiles = true;
	@Option("riding")
	public boolean betterHorses = true;
	@Option("riding")
	public boolean boatJump = true;
	@Option("riding")
	public boolean boatBanner = true;
	@Option("extras")
	public boolean paintingSwap = true;
	@Option("extras")
	public boolean advancementLinks = true;
	@Option("extras")
	public boolean weatherGrowth = true;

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
