package purely.improved.client.light;

import purely.improved.api.LightSources;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import purely.improved.config.ModConfig;

import java.util.HashMap;
import java.util.Map;

/** Visual-only dynamic lighting. Nothing here changes the light used by the server. */
public final class DynamicLights {
	private static final double RADIUS = 7.75;
	private static final double MAX_SOURCE_DISTANCE = 64.0;

	private record Source(double x, double y, double z, int level) {
	}

	private static final Map<Integer, Source> TRACKED = new HashMap<>();
	// Read by chunk building threads, so it is only ever replaced, never edited.
	private static volatile Source[] snapshot = new Source[0];
	private static ClientLevel lastLevel;

	private DynamicLights() {
	}

	public static void tick(Minecraft client) {
		ClientLevel level = client.level;

		if (level != lastLevel) {
			TRACKED.clear();
			snapshot = new Source[0];
			lastLevel = level;
		}

		if (level == null || client.player == null) {
			return;
		}

		Map<Integer, Source> found = new HashMap<>();

		if (ModConfig.get().enabled) {
			for (Entity entity : level.entitiesForRendering()) {
				if (entity.isSpectator() || entity.distanceTo(client.player) > MAX_SOURCE_DISTANCE) {
					continue;
				}

				int light = lightOf(entity);

				if (light > 0) {
					Vec3 pos = entity.getEyePosition();
					found.put(entity.getId(), new Source(pos.x, pos.y, pos.z, light));
				}
			}
		}

		Map<Integer, Source> next = new HashMap<>();
		java.util.List<Source> dirty = new java.util.ArrayList<>();

		found.forEach((id, now) -> {
			Source before = TRACKED.get(id);

			if (before != null && before.level == now.level && squared(before, now.x, now.y, now.z) < 0.1) {
				next.put(id, before);
			} else {
				next.put(id, now);
				dirty.add(now);
				if (before != null) dirty.add(before);
			}
		});

		TRACKED.forEach((id, before) -> {
			if (!found.containsKey(id)) dirty.add(before);
		});

		if (dirty.isEmpty()) {
			return;
		}

		TRACKED.clear();
		TRACKED.putAll(next);
		snapshot = TRACKED.values().toArray(new Source[0]);
		dirty.forEach(source -> rebuildAround(client, source));
	}

	private static int lightOf(Entity entity) {
		ModConfig config = ModConfig.get();
		int light = 0;

		if (config.burningEntities && entity.isOnFire()) {
			light = 15;
		}

		if (config.heldItems && entity instanceof LivingEntity living) {
			light = Math.max(light, lightOf(living.getMainHandItem()));
			light = Math.max(light, lightOf(living.getOffhandItem()));
		}

		if (config.droppedItems && entity instanceof ItemEntity item) {
			light = Math.max(light, lightOf(item.getItem()));
		}

		return Math.max(light, LightSources.of(entity));
	}

	private static int lightOf(ItemStack stack) {
		int registered = LightSources.of(stack.getItem());

		if (registered > 0) {
			return registered;
		}

		if (stack.getItem() == Items.LAVA_BUCKET) {
			return 15;
		}

		if (stack.getItem() instanceof BlockItem blockItem) {
			return blockItem.getBlock().defaultBlockState().getLightEmission();
		}

		return 0;
	}

	public static double lightAt(BlockPos pos) {
		double best = 0;

		for (Source source : snapshot) {
			double distanceSquared = squared(source, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);

			if (distanceSquared < RADIUS * RADIUS) {
				best = Math.max(best, source.level * (1.0 - Math.sqrt(distanceSquared) / RADIUS));
			}
		}

		return best;
	}

	private static double squared(Source source, double x, double y, double z) {
		double dx = source.x - x;
		double dy = source.y - y;
		double dz = source.z - z;
		return dx * dx + dy * dy + dz * dz;
	}

	private static void rebuildAround(Minecraft client, Source source) {
		for (int x = section(source.x - 8); x <= section(source.x + 8); x++) {
			for (int y = section(source.y - 8); y <= section(source.y + 8); y++) {
				for (int z = section(source.z - 8); z <= section(source.z + 8); z++) {
					client.levelExtractor.setSectionDirty(x, y, z);
				}
			}
		}
	}

	private static int section(double coordinate) {
		return SectionPos.blockToSectionCoord((int) Math.floor(coordinate));
	}
}
