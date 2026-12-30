package purely.improved.client.blur;

import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import purely.improved.config.ModConfig;

/**
 * Blurs the world behind inventories and block screens. The game already does this for its menus,
 * and its "menu background blur" option sets the strength here too.
 */
public final class ScreenBlur {
	private ScreenBlur() {
	}

	public static void register() {
		ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
			if (screen instanceof AbstractContainerScreen<?>) {
				ScreenEvents.beforeExtract(screen).register((current, graphics) -> {
					if (ModConfig.get().screenBlur) {
						graphics.nextStratum();
						graphics.blurBeforeThisStratum();
						graphics.nextStratum();
					}
				});
			}
		});
	}
}
