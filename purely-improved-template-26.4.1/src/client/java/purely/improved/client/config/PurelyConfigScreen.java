package purely.improved.client.config;

import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import purely.improved.client.api.ConfigSections;
import purely.improved.config.ModConfig;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

/**
 * The settings screen, made only of the game's own widgets. It is built from the marked fields of
 * ModConfig and from the switches add-ons register, in collapsible sections.
 */
public class PurelyConfigScreen extends Screen {
	private static final int ROW = 22;
	private static final int WIDTH = 260;
	private static final int TOP = 32;

	/** One switch with the value picked on this screen; nothing is stored before Done. */
	private static final class Switch {
		final String label;
		final Consumer<Boolean> store;
		boolean value;

		Switch(String label, boolean value, Consumer<Boolean> store) {
			this.label = label;
			this.value = value;
			this.store = store;
		}
	}

	private static boolean eventsRegistered;

	private final Screen parent;
	private final Map<String, List<Switch>> sections = new LinkedHashMap<>();
	private final Set<String> open = new HashSet<>();
	private int scroll;

	public PurelyConfigScreen(Screen parent) {
		super(Component.translatable("purely-improved.config.title"));
		this.parent = parent;
		collect();
		registerEvents();
	}

	private void collect() {
		ModConfig config = ModConfig.get();

		for (Field field : ModConfig.class.getDeclaredFields()) {
			ModConfig.Option option = field.getAnnotation(ModConfig.Option.class);

			if (option == null) continue;

			try {
				section("purely-improved.config." + option.value()).add(new Switch("purely-improved.config." + field.getName(),
						field.getBoolean(config), value -> write(field, config, value)));
			} catch (IllegalAccessException e) {
				throw new IllegalStateException(e);
			}
		}

		for (ConfigSections.Toggle toggle : ConfigSections.all()) {
			section(toggle.sectionKey()).add(new Switch(toggle.labelKey(), toggle.get().getAsBoolean(), toggle.set()));
		}
	}

	private List<Switch> section(String key) {
		return sections.computeIfAbsent(key, k -> new ArrayList<>());
	}

	private static void write(Field field, ModConfig config, boolean value) {
		try {
			field.setBoolean(config, value);
		} catch (IllegalAccessException e) {
			throw new IllegalStateException(e);
		}
	}

	// The title and the mouse wheel are handled through Fabric events.
	private static void registerEvents() {
		if (eventsRegistered) return;

		eventsRegistered = true;
		ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
			if (screen instanceof PurelyConfigScreen config) {
				ScreenEvents.afterExtract(screen).register((current, graphics) ->
						graphics.centeredText(client.font, config.getTitle(), config.width / 2, 12, 0xFFFFFFFF));
				ScreenMouseEvents.allowMouseScroll(screen).register((current, mouseX, mouseY, horizontal, vertical) -> {
					config.scrollBy(vertical > 0 ? -1 : 1);
					return false;
				});
			}
		});
	}

	private int visibleRows() {
		return Math.max(1, (height - TOP - 36) / ROW);
	}

	private int totalRows() {
		int rows = 0;

		for (Map.Entry<String, List<Switch>> section : sections.entrySet()) {
			rows += 1 + (open.contains(section.getKey()) ? section.getValue().size() : 0);
		}

		return rows;
	}

	private void scrollBy(int rows) {
		int target = Math.max(0, Math.min(scroll + rows, totalRows() - visibleRows()));

		if (target != scroll) {
			scroll = target;
			rebuildWidgets();
		}
	}

	@Override
	protected void init() {
		scroll = Math.max(0, Math.min(scroll, totalRows() - visibleRows()));
		int row = 0;

		for (Map.Entry<String, List<Switch>> section : sections.entrySet()) {
			String key = section.getKey();
			boolean expanded = open.contains(key);
			Component title = Component.literal(expanded ? "- " : "+ ").append(Component.translatable(key));
			addRow(row++, 0, title, button -> {
				if (!open.remove(key)) open.add(key);
				rebuildWidgets();
			});

			if (!expanded) continue;

			for (Switch entry : section.getValue()) {
				addRow(row++, 16, text(entry), button -> {
					entry.value = !entry.value;
					button.setMessage(text(entry));
				});
			}
		}

		int x = width / 2;
		int y = height - 28;
		addRenderableWidget(Button.builder(Component.translatable("purely-improved.config.defaults"), button -> {
			sections.values().forEach(list -> list.forEach(entry -> entry.value = true));
			rebuildWidgets();
		}).bounds(x - 154, y, 100, 20).build());
		addRenderableWidget(Button.builder(Component.translatable("purely-improved.config.cancel"),
				button -> onClose()).bounds(x - 50, y, 100, 20).build());
		addRenderableWidget(Button.builder(Component.translatable("purely-improved.config.done"), button -> {
			save();
			onClose();
		}).bounds(x + 54, y, 100, 20).build());
	}

	private void addRow(int row, int indent, Component text, Button.OnPress action) {
		int place = row - scroll;

		if (place < 0 || place >= visibleRows()) return;

		addRenderableWidget(Button.builder(text, action)
				.bounds(width / 2 - WIDTH / 2 + indent, TOP + place * ROW, WIDTH - indent, 20).build());
	}

	private static Component text(Switch entry) {
		return Component.translatable(entry.label).append(": ").append(
				Component.translatable(entry.value ? "purely-improved.config.on" : "purely-improved.config.off"));
	}

	private void save() {
		sections.values().forEach(list -> list.forEach(entry -> entry.store.accept(entry.value)));
		ModConfig.save();
		ConfigSections.all().forEach(toggle -> toggle.save().run());
	}

	@Override
	public void onClose() {
		Minecraft.getInstance().gui.setScreen(parent);
	}
}
