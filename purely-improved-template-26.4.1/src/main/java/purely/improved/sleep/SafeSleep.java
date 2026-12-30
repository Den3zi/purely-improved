package purely.improved.sleep;

import net.fabricmc.fabric.api.entity.event.v1.EntitySleepEvents;
import net.fabricmc.fabric.api.util.EventResult;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import purely.improved.config.ModConfig;

import java.util.Set;

/** A monster only stops you from sleeping if it can walk to you or shoot you. */
public final class SafeSleep {
	// These always attack from a distance. Others count if they hold a ranged weapon.
	private static final Set<String> SHOOTERS = Set.of("witch", "blaze", "ghast", "breeze", "shulker",
			"guardian", "elder_guardian", "wither", "evoker", "phantom", "vex", "ender_dragon");

	private SafeSleep() {
	}

	public static void register() {
		EntitySleepEvents.ALLOW_NEARBY_MONSTERS.register((player, pos, vanillaResult) -> {
			if (!ModConfig.get().safeSleep) {
				return EventResult.PASS;
			}

			return isThreatened(player, pos) ? EventResult.DENY : EventResult.ALLOW;
		});
	}

	private static boolean isThreatened(Player player, BlockPos bed) {
		Level level = player.level();
		AABB area = new AABB(bed).inflate(16, 8, 16);

		return !level.getEntitiesOfClass(Mob.class, area, mob -> mob instanceof Enemy && mob.isAlive()
				&& isHostile(mob, player) && canReach(level, mob, bed)).isEmpty();
	}

	private static boolean isHostile(Mob mob, Player player) {
		String type = type(mob);

		// Calm endermen and zombified piglins never bothered a sleeper.
		if (type.equals("enderman") || type.equals("zombified_piglin")) {
			return mob.getTarget() == player;
		}

		return true;
	}

	private static boolean canReach(Level level, Mob mob, BlockPos bed) {
		boolean shooter = SHOOTERS.contains(type(mob))
				|| mob.getMainHandItem().is(Items.BOW)
				|| mob.getMainHandItem().is(Items.CROSSBOW)
				|| mob.getMainHandItem().is(Items.TRIDENT);

		if (shooter && level.clip(new ClipContext(mob.getEyePosition(), Vec3.atCenterOf(bed),
				ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mob)).getType() == HitResult.Type.MISS) {
			return true;
		}

		// The game's own path finding knows about doors, including zombies that break them on hard.
		Path path = mob.getNavigation().createPath(bed, 1);
		return path != null && path.canReach();
	}

	private static String type(Mob mob) {
		return BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()).getPath();
	}
}
