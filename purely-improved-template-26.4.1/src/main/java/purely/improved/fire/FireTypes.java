package purely.improved.fire;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import purely.improved.PurelyImproved;
import purely.improved.config.ModConfig;
import purely.improved.world.Loaded;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Predicate;

/**
 * Kinds of fire. A new one (for example a magic fire) only needs a call to register():
 * which blocks set it, its flame particle, the colour of its smoke and the fire texture (name without _0 and _1).
 */
public final class FireTypes {
	public record FireType(String id, Predicate<BlockState> source, ParticleOptions flame, int smokeColor, String texture) {
	}

	private static final Map<String, FireType> TYPES = new LinkedHashMap<>();
	public static final FireType NORMAL = new FireType("normal", state -> false, ParticleTypes.FLAME, 0x555555, "");
	/** Which fire an entity burns with; absent means normal. Sent to players. */
	public static final AttachmentType<String> BURNING = AttachmentRegistry.create(PurelyImproved.id("fire_type"),
			builder -> builder.syncWith(ByteBufCodecs.STRING_UTF8, AttachmentSyncPredicate.all()));

	static {
		register(new FireType("soul", state -> state.is(Blocks.SOUL_FIRE) || state.is(Blocks.SOUL_CAMPFIRE),
				ParticleTypes.SOUL_FIRE_FLAME, 0x3FD8E8, "minecraft:block/soul_fire"));
	}

	private FireTypes() {
	}

	public static void register(FireType type) {
		TYPES.put(type.id(), type);
	}

	public static FireType of(Entity entity) {
		String id = entity.getAttached(BURNING);
		return id == null ? NORMAL : TYPES.getOrDefault(id, NORMAL);
	}

	public static void init() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 4 != 0 || !ModConfig.get().colouredFire) return;

			for (LivingEntity entity : Loaded.living()) {
				// Almost nothing burns, so everything else is skipped at once.
				if ((entity.isOnFire() || entity.getAttached(BURNING) != null)
						&& entity.level() instanceof ServerLevel level) {
					update(level, entity);
				}
			}
		});
	}

	private static void update(ServerLevel level, Entity entity) {
		String current = entity.getAttached(BURNING);

		if (!entity.isOnFire()) {
			if (current != null) entity.removeAttached(BURNING);
			return;
		}

		AABB box = entity.getBoundingBox().inflate(0.05);

		// The fire touched last wins; away from any fire the entity keeps the one it had.
		for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(box.minX, box.minY - 0.2, box.minZ),
				BlockPos.containing(box.maxX, box.maxY, box.maxZ))) {
			BlockState state = level.getBlockState(pos);
			boolean lit = !state.hasProperty(BlockStateProperties.LIT) || state.getValue(BlockStateProperties.LIT);

			for (FireType type : TYPES.values()) {
				if (lit && type.source().test(state)) {
					if (!type.id().equals(current)) entity.setAttached(BURNING, type.id());
					return;
				}
			}

			if (state.is(Blocks.FIRE) || state.is(Blocks.LAVA) || lit && state.is(Blocks.CAMPFIRE)) {
				if (current != null) entity.removeAttached(BURNING);
				return;
			}
		}
	}
}
