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

	/** How much stronger than the normal spyglass: 1, 2, 4 or 8. */
	public static int factor() {
		return step > 1 ? 1 << (step - 1) : 1;
	}
}
