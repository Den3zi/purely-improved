package purely.improved.advancement;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.IdentifierArgument;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

/** The click on a name in chat runs this command, which opens the screen for that player. */
public final class AdvancementLinks {
	public static final String COMMAND = "purelyadvancement";

	private AdvancementLinks() {
	}

	public static void register() {
		PayloadTypeRegistry.clientboundPlay().register(OpenAdvancementPayload.TYPE, OpenAdvancementPayload.CODEC);

		CommandRegistrationCallback.EVENT.register((dispatcher, context, selection) -> dispatcher.register(
				Commands.literal(COMMAND).then(Commands.argument("id", IdentifierArgument.id()).executes(command -> {
					Identifier id = command.getArgument("id", Identifier.class);
					ServerPlayer player = command.getSource().getPlayer();

					if (player != null) {
						ServerPlayNetworking.send(player, new OpenAdvancementPayload(id));
					}

					return 1;
				}))));
	}
}
