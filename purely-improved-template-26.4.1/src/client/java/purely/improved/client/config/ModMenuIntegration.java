package purely.improved.client.config;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import me.shedaniel.clothconfig2.api.ConfigBuilder;
import me.shedaniel.clothconfig2.api.ConfigCategory;
import me.shedaniel.clothconfig2.api.ConfigEntryBuilder;
import me.shedaniel.clothconfig2.impl.builders.SubCategoryBuilder;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import purely.improved.config.ModConfig;

import java.util.function.Consumer;

public class ModMenuIntegration implements ModMenuApi {
	@Override
	public ConfigScreenFactory<?> getModConfigScreenFactory() {
		return ModMenuIntegration::createScreen;
	}

	private static Screen createScreen(Screen parent) {
		ModConfig config = ModConfig.get();
		ConfigBuilder builder = ConfigBuilder.create()
				.setParentScreen(parent)
				.setTitle(Component.translatable("purely-improved.config.title"))
				.setSavingRunnable(ModConfig::save);
		ConfigCategory category = builder.getOrCreateCategory(Component.translatable("purely-improved.config.general"));
		ConfigEntryBuilder entries = builder.entryBuilder();

		// Every feature group gets its own collapsible section.
		SubCategoryBuilder lighting = entries.startSubCategory(Component.translatable("purely-improved.config.lighting"));
		add(lighting, entries, "enabled", config.enabled, value -> config.enabled = value);
		add(lighting, entries, "heldItems", config.heldItems, value -> config.heldItems = value);
		add(lighting, entries, "droppedItems", config.droppedItems, value -> config.droppedItems = value);
		add(lighting, entries, "burningEntities", config.burningEntities, value -> config.burningEntities = value);
		lighting.setExpanded(false);
		category.addEntry(lighting.build());

		SubCategoryBuilder graves = entries.startSubCategory(Component.translatable("purely-improved.config.gravesSection"));
		add(graves, entries, "graves", config.graves, value -> config.graves = value);
		graves.setExpanded(false);
		category.addEntry(graves.build());

		SubCategoryBuilder inventory = entries.startSubCategory(Component.translatable("purely-improved.config.inventory"));
		add(inventory, entries, "scrollTransfer", config.scrollTransfer, value -> config.scrollTransfer = value);
		add(inventory, entries, "flyingItems", config.flyingItems, value -> config.flyingItems = value);
		inventory.setExpanded(false);
		category.addEntry(inventory.build());

		SubCategoryBuilder sorting = entries.startSubCategory(Component.translatable("purely-improved.config.sortingSection"));
		add(sorting, entries, "sorting", config.sorting, value -> config.sorting = value);
		sorting.setExpanded(false);
		category.addEntry(sorting.build());

		SubCategoryBuilder sleeping = entries.startSubCategory(Component.translatable("purely-improved.config.sleeping"));
		add(sleeping, entries, "safeSleep", config.safeSleep, value -> config.safeSleep = value);
		add(sleeping, entries, "reusableStrawBed", config.reusableStrawBed, value -> config.reusableStrawBed = value);
		add(sleeping, entries, "sleepCooking", config.sleepCooking, value -> config.sleepCooking = value);
		sleeping.setExpanded(false);
		category.addEntry(sleeping.build());

		SubCategoryBuilder view = entries.startSubCategory(Component.translatable("purely-improved.config.view"));
		add(view, entries, "spyglassZoom", config.spyglassZoom, value -> config.spyglassZoom = value);
		add(view, entries, "screenBlur", config.screenBlur, value -> config.screenBlur = value);
		view.setExpanded(false);
		category.addEntry(view.build());

		SubCategoryBuilder mobs = entries.startSubCategory(Component.translatable("purely-improved.config.mobs"));
		add(mobs, entries, "nameTags", config.nameTags, value -> config.nameTags = value);
		add(mobs, entries, "attackThroughPlants", config.attackThroughPlants, value -> config.attackThroughPlants = value);
		mobs.setExpanded(false);
		category.addEntry(mobs.build());

		SubCategoryBuilder blocks = entries.startSubCategory(Component.translatable("purely-improved.config.world"));
		add(blocks, entries, "doubleDoors", config.doubleDoors, value -> config.doubleDoors = value);
		add(blocks, entries, "cactusKeepsItems", config.cactusKeepsItems, value -> config.cactusKeepsItems = value);
		add(blocks, entries, "thornProtection", config.thornProtection, value -> config.thornProtection = value);
		add(blocks, entries, "colouredFire", config.colouredFire, value -> config.colouredFire = value);
		add(blocks, entries, "campfireKeepsFood", config.campfireKeepsFood, value -> config.campfireKeepsFood = value);
		add(blocks, entries, "leafPiles", config.leafPiles, value -> config.leafPiles = value);
		blocks.setExpanded(false);
		category.addEntry(blocks.build());

		SubCategoryBuilder riding = entries.startSubCategory(Component.translatable("purely-improved.config.riding"));
		add(riding, entries, "betterHorses", config.betterHorses, value -> config.betterHorses = value);
		add(riding, entries, "boatJump", config.boatJump, value -> config.boatJump = value);
		add(riding, entries, "boatBanner", config.boatBanner, value -> config.boatBanner = value);
		riding.setExpanded(false);
		category.addEntry(riding.build());

		SubCategoryBuilder extras = entries.startSubCategory(Component.translatable("purely-improved.config.extras"));
		add(extras, entries, "paintingSwap", config.paintingSwap, value -> config.paintingSwap = value);
		add(extras, entries, "advancementLinks", config.advancementLinks, value -> config.advancementLinks = value);
		add(extras, entries, "weatherGrowth", config.weatherGrowth, value -> config.weatherGrowth = value);
		extras.setExpanded(false);
		category.addEntry(extras.build());

		return builder.build();
	}

	private static void add(SubCategoryBuilder section, ConfigEntryBuilder entries, String key, boolean current, Consumer<Boolean> save) {
		section.add(entries.startBooleanToggle(Component.translatable("purely-improved.config." + key), current)
				.setDefaultValue(true)
				.setSaveConsumer(save)
				.build());
	}
}
