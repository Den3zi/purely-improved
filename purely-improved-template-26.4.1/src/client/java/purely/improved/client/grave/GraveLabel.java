package purely.improved.client.grave;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.BlockHitResult;
import purely.improved.PurelyImproved;
import purely.improved.grave.GraveBlockEntity;

/** Shows whose grave the player is looking at. */
public final class GraveLabel {
	private GraveLabel() {
	}

	public static void register() {
		HudElementRegistry.addLast(PurelyImproved.id("grave_label"), graphics -> {
			Minecraft client = Minecraft.getInstance();

			if (client.level == null || !(client.hitResult instanceof BlockHitResult hit)
					|| !(client.level.getBlockEntity(hit.getBlockPos()) instanceof GraveBlockEntity grave)
					|| grave.getOwnerName().isEmpty()) {
				return;
			}

			Component text = Component.translatable("purely-improved.grave.label", grave.getOwnerName());
			int x = graphics.guiWidth() / 2;
			int y = graphics.guiHeight() / 2 + 12;
			int half = client.font.width(text) / 2 + 4;
			graphics.fill(x - half, y - 3, x + half, y + 11, 0xC0100010);
			graphics.centeredText(client.font, text, x, y, 0xFFFFFFFF);
		});
	}
}
