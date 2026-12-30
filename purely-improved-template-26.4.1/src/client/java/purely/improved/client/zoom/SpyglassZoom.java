package purely.improved.client.zoom;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Items;
import purely.improved.config.ModConfig;

/** Right click opens the spyglass, more clicks zoom in, the fifth one closes it. */
public final class SpyglassZoom {
	private static final int STEPS = 4;
	// 0 is closed, 1 is the normal spyglass, every next step doubles the zoom.
	private static int step;
	// Holding the button must count as one click only.
	private static boolean released = true;

	// The zoom on screen right now: 1 is none, 10 is the normal spyglass.
	private static double shown = 1;
	private static long lastFrame = System.nanoTime();

	private SpyglassZoom() {
	}

	public static void register() {
		UseItemCallback.EVENT.register((player, level, hand) -> {
			if (!level.isClientSide() || !ModConfig.get().spyglassZoom || !player.getItemInHand(hand).is(Items.SPYGLASS)) {
				return InteractionResult.PASS;
			}

			if (released) {
				step = (step + 1) % (STEPS + 1);
				released = false;
			}

			// The game must not start its own "hold to look" action.
			return InteractionResult.FAIL;
		});

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			if (!client.options.keyUse.isDown()) {
				released = true;
			}

			LocalPlayer player = client.player;

			if (player == null || !player.isAlive() || !ModConfig.get().spyglassZoom
					|| !player.getMainHandItem().is(Items.SPYGLASS) && !player.getOffhandItem().is(Items.SPYGLASS)) {
				step = 0;
			}
		});

		// Opening any screen puts the spyglass away.
		ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> step = 0);
	}

	public static boolean isActive(Object entity) {
		return step > 0 && entity == Minecraft.getInstance().player;
	}

	/** Called every frame: glides towards the wanted zoom instead of jumping to it. */
	public static float smoothZoom() {
		long now = System.nanoTime();
		double seconds = Math.min((now - lastFrame) / 1.0e9, 0.1);
		lastFrame = now;

		Minecraft client = Minecraft.getInstance();
		boolean visible = step > 0 && client.options.getCameraType().isFirstPerson();
		double wanted = visible ? 10 * factor() : 1;
		// Blending the logarithms makes every doubling feel equally fast.
		double blend = 1 - Math.exp(-10 * seconds);
		shown = Math.exp(Math.log(shown) + (Math.log(wanted) - Math.log(shown)) * blend);

		if (Math.abs(shown - wanted) < wanted * 0.002) shown = wanted;

		return (float) shown;
	}

	/** How much stronger than the normal spyglass: 1, 2, 4 or 8. */
	public static int factor() {
		return step > 1 ? 1 << (step - 1) : 1;
	}
}
