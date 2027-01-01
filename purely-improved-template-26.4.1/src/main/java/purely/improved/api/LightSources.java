package purely.improved.api;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.ToIntFunction;

/** Extra sources for dynamic lighting. Block items that glow work without registering. */
public final class LightSources {
	private static final Map<Item, Integer> ITEMS = new HashMap<>();
	private static final List<ToIntFunction<Entity>> ENTITIES = new ArrayList<>();

	private LightSources() {
	}

	/** An item that glows when held or dropped, light 0 to 15. */
	public static void registerItem(Item item, int light) {
		ITEMS.put(item, light);
	}

	/** Light of an entity, 0 for none. */
	public static void registerEntity(ToIntFunction<Entity> light) {
		ENTITIES.add(light);
	}

	public static int of(Item item) {
		return ITEMS.getOrDefault(item, 0);
	}

	public static int of(Entity entity) {
		int best = 0;
		for (ToIntFunction<Entity> source : ENTITIES) best = Math.max(best, source.applyAsInt(entity));
		return Math.min(best, 15);
	}
}
