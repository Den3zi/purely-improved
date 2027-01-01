package purely.improved.client.combat;

import purely.improved.api.PurelyTags;
import net.fabricmc.fabric.api.event.client.player.ClientPreAttackCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import purely.improved.config.ModConfig;

/** When a plant is targeted but a mob is in or behind it, the attack goes to the mob. */
public final class AttackThroughPlants {
	private AttackThroughPlants() {
	}

	public static void register() {
		ClientPreAttackCallback.EVENT.register((client, player, clickCount) -> {
			EntityHitResult target = find(client, player);

			if (target == null) {
				return false;
			}

			// Holding the button must not break the plant in front of the mob.
			if (clickCount == 0) {
				return true;
			}

			client.hitResult = target;
			return false;
		});
	}

	private static EntityHitResult find(Minecraft client, LocalPlayer player) {
		if (!ModConfig.get().attackThroughPlants || client.level == null || player.isSpectator()
				|| !(client.hitResult instanceof BlockHitResult block) || block.getType() != HitResult.Type.BLOCK
				|| !isPlant(client.level.getBlockState(block.getBlockPos()))) {
			return null;
		}

		Vec3 eye = player.getEyePosition();
		Vec3 end = eye.add(player.getViewVector(1.0F).scale(player.entityInteractionRange()));
		Entity best = null;
		Vec3 bestPoint = null;

		for (Entity entity : client.level.getEntities(player, new AABB(eye, end).inflate(1.0))) {
			if (!(entity instanceof Mob || entity instanceof Player) || !entity.isAlive() || !entity.isPickable()) {
				continue;
			}

			AABB box = entity.getBoundingBox().inflate(entity.getPickRadius());
			Vec3 point = box.contains(eye) ? eye : box.clip(eye, end).orElse(null);

			if (point != null && (bestPoint == null || eye.distanceToSqr(point) < eye.distanceToSqr(bestPoint))) {
				best = entity;
				bestPoint = point;
			}
		}

		// Plants have no collision, so only real walls stop this ray.
		if (best == null || client.level.clip(new ClipContext(eye, bestPoint, ClipContext.Block.COLLIDER,
				ClipContext.Fluid.NONE, player)).getType() != HitResult.Type.MISS) {
			return null;
		}

		return new EntityHitResult(best, bestPoint);
	}

	private static boolean isPlant(BlockState state) {
		return state.is(PurelyTags.SWING_THROUGH_BLOCKS);
	}
}
