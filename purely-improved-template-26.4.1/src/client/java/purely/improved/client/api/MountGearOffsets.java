package purely.improved.client.api;

import net.minecraft.world.entity.EntityType;

import java.util.HashMap;
import java.util.Map;

/** Where the chest or banner sits on a mount that is shaped differently from a horse. */
public final class MountGearOffsets {
	private static final float[] HORSE = {0.40F, 0.45F, 0.30F};
	private static final Map<EntityType<?>, float[]> OFFSETS = new HashMap<>();

	private MountGearOffsets() {
	}

	/** side: distance from the middle; down: from the model origin; back: towards the tail. */
	public static void register(EntityType<?> type, float side, float down, float back) {
		OFFSETS.put(type, new float[]{side, down, back});
	}

	public static float[] of(EntityType<?> type) {
		return OFFSETS.getOrDefault(type, HORSE);
	}
}
