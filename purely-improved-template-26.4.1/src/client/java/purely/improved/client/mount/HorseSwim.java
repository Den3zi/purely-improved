package purely.improved.client.mount;

import purely.improved.api.PurelyTags;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import purely.improved.mount.Horses;

/** Keeps a ridden horse on the water surface. The rider's game moves the horse, so this is done here. */
public final class HorseSwim {
	private HorseSwim() {
	}

	public static void register() {
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			if (client.player == null || client.player.getVehicle() == null) return;

			Entity horse = client.player.getVehicle();

			if (Horses.isRiddenHorse(horse) && Horses.has(horse, PurelyTags.MOUNT_SWIM) && horse.level()
					.getFluidState(BlockPos.containing(horse.getX(), horse.getY() + 1.0, horse.getZ())).is(FluidTags.WATER)) {
				Vec3 movement = horse.getDeltaMovement();
				horse.setDeltaMovement(movement.x, Math.max(movement.y, 0.12), movement.z);
			}
		});
	}
}
