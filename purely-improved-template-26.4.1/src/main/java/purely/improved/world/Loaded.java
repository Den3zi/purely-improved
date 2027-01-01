package purely.improved.world;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.entity.decoration.ArmorStand;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Keeps short lists of loaded entities, so features do not search the whole world. */
public final class Loaded {
	private static final Set<LivingEntity> LIVING = new LinkedHashSet<>();
	private static final Set<AbstractHorse> HORSES = new LinkedHashSet<>();
	private static final Set<ArmorStand> STANDS = new LinkedHashSet<>();

	private Loaded() {
	}

	public static void register() {
		ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
			if (entity instanceof LivingEntity living) LIVING.add(living);
			if (entity instanceof AbstractHorse horse) HORSES.add(horse);
			if (entity instanceof ArmorStand stand) STANDS.add(stand);
		});
		ServerEntityEvents.ENTITY_UNLOAD.register((entity, level) -> {
			LIVING.remove(entity);
			HORSES.remove(entity);
			STANDS.remove(entity);
		});
	}

	// Copies, because the callers may remove entities while going through them.
	public static List<LivingEntity> living() {
		return alive(LIVING);
	}

	public static List<AbstractHorse> horses() {
		return alive(HORSES);
	}

	public static List<ArmorStand> stands() {
		return alive(STANDS);
	}

	private static <T extends Entity> List<T> alive(Set<T> set) {
		set.removeIf(Entity::isRemoved);
		return List.copyOf(set);
	}
}
