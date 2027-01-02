package purely.improved.client.config;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import me.shedaniel.clothconfig2.api.ConfigBuilder;
import me.shedaniel.clothconfig2.api.ConfigCategory;
import me.shedaniel.clothconfig2.api.ConfigEntryBuilder;
import me.shedaniel.clothconfig2.impl.builders.SubCategoryBuilder;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import purely.improved.client.api.ConfigSections;
import purely.improved.config.ModConfig;

import java.lang.reflect.Field;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;

/** Builds the screen from the marked fields of ModConfig, so new switches appear by themselves. */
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
				.setSavingRunnable(() -> {
					ModConfig.save();
					ConfigSections.all().forEach(toggle -> toggle.save().run());
				});
		ConfigCategory category = builder.getOrCreateCategory(Component.translatable("purely-improved.config.general"));
		ConfigEntryBuilder entries = builder.entryBuilder();
		// Title key to section, in the order they first appear.
		Map<String, SubCategoryBuilder> sections = new LinkedHashMap<>();

		for (Field field : ModConfig.class.getDeclaredFields()) {
			ModConfig.Option option = field.getAnnotation(ModConfig.Option.class);

			if (option == null) continue;

			add(sections, entries, "purely-improved.config." + option.value(), "purely-improved.config." + field.getName(),
					read(field, config), value -> write(field, config, value));
		}

		for (ConfigSections.Toggle toggle : ConfigSections.all()) {
			add(sections, entries, toggle.sectionKey(), toggle.labelKey(), toggle.get().getAsBoolean(), toggle.set());
		}

		sections.values().forEach(section -> {
			section.setExpanded(false);
			category.addEntry(section.build());
		});

		return builder.build();
	}

	private static void add(Map<String, SubCategoryBuilder> sections, ConfigEntryBuilder entries, String sectionKey,
			String labelKey, boolean current, Consumer<Boolean> save) {
		sections.computeIfAbsent(sectionKey, key -> entries.startSubCategory(Component.translatable(key)))
				.add(entries.startBooleanToggle(Component.translatable(labelKey), current)
						.setDefaultValue(true)
						.setSaveConsumer(save)
						.build());
	}

	private static boolean read(Field field, ModConfig config) {
		try {
			return field.getBoolean(config);
		} catch (IllegalAccessException e) {
			throw new IllegalStateException(e);
		}
	}

	private static void write(Field field, ModConfig config, boolean value) {
		try {
			field.setBoolean(config, value);
		} catch (IllegalAccessException e) {
			throw new IllegalStateException(e);
		}
	}
}
