package purely.improved.client.advancement;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.advancements.AdvancementsScreen;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.network.protocol.game.ServerboundSeenAdvancementsPacket;
import net.minecraft.resources.Identifier;
import purely.improved.advancement.OpenAdvancementPayload;

public final class AdvancementOpener {
	private AdvancementOpener() {
	}

	public static void register() {
		ClientPlayNetworking.registerGlobalReceiver(OpenAdvancementPayload.TYPE, (payload, context) -> {
			Minecraft client = context.client();

			if (client.player == null) return;

			client.gui.setScreen(new AdvancementsScreen(client.player.connection.getAdvancements()));

			// Every tab of the game is named after its first folder: "story/mine_stone" is under "story/root".
			Identifier id = payload.advancement();
			String path = id.getPath();
			int slash = path.indexOf('/');

			if (slash > 0) {
				Identifier root = id.withPath(path.substring(0, slash) + "/root");
				// Ask the server to select that tab; only the id matters here.
				client.player.connection.send(ServerboundSeenAdvancementsPacket.openedTab(new AdvancementHolder(root, null)));
			}
		});
	}
}
