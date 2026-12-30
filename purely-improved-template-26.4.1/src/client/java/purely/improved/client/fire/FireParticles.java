package purely.improved.client.fire;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import purely.improved.config.ModConfig;
import purely.improved.fire.FireTypes;

/** Flames and coloured smoke behind burning mobs, more of it when they run. */
public final class FireParticles {
	private FireParticles() {
	}

	public static void register() {
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			if (client.level == null || client.isPaused() || !ModConfig.get().colouredFire) return;

			for (Entity entity : client.level.entitiesForRendering()) {
				// Not for yourself in first person, the particles would cover the view.
				if (!(entity instanceof LivingEntity) || !entity.isOnFire()
						|| entity == client.player && client.options.getCameraType().isFirstPerson()) {
					continue;
				}

				FireTypes.FireType type = FireTypes.of(entity);
				RandomSource random = entity.getRandom();
				double dx = entity.getX() - entity.xo;
				double dz = entity.getZ() - entity.zo;
				boolean running = dx * dx + dz * dz > 0.02;

				for (int i = 0; i < (running ? 4 : 1); i++) {
					// While running the particles spread backwards into a trail.
					double back = running ? i * 0.35 : 0;
					double x = entity.getRandomX(0.6) - dx * back * 4;
					double y = entity.getRandomY();
					double z = entity.getRandomZ(0.6) - dz * back * 4;

					client.level.addParticle(new DustParticleOptions(type.smokeColor(), 1.3F), x, y + 0.3, z, 0, 0.05, 0);

					if (random.nextBoolean()) {
						client.level.addParticle(type.flame(), x, y, z, 0, 0.02, 0);
					}
				}
			}
		});
	}
}
