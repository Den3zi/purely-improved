package purely.improved.client.nametag;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import purely.improved.config.ModConfig;
import purely.improved.nametag.NameMobPayload;
import purely.improved.nametag.NameTags;

/** Name field with Done and Cancel. */
public class NameTagScreen extends Screen {
	private final int entityId;
	private final boolean offHand;
	private final String startName;
	private EditBox field;

	private NameTagScreen(int entityId, boolean offHand, String startName) {
		super(Component.translatable("purely-improved.nametag.title"));
		this.entityId = entityId;
		this.offHand = offHand;
		this.startName = startName;
	}

	public static void register() {
		UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
			ItemStack stack = player.getItemInHand(hand);

			if (!level.isClientSide() || !ModConfig.get().nameTags || player.isSpectator()
					|| !stack.is(Items.NAME_TAG) || !NameTags.canName(entity)) {
				return InteractionResult.PASS;
			}

			Component current = stack.get(DataComponents.CUSTOM_NAME);
			Minecraft.getInstance().gui.setScreen(new NameTagScreen(entity.getId(),
					hand == InteractionHand.OFF_HAND, current == null ? "" : current.getString()));
			// The game must not use the tag by itself.
			return InteractionResult.FAIL;
		});

		ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
			if (screen instanceof NameTagScreen nameScreen) {
				ScreenEvents.afterExtract(screen).register((current, graphics) -> {
					int x = nameScreen.width / 2;
					int y = nameScreen.height / 2;
					graphics.centeredText(client.font, nameScreen.getTitle(), x, y - 34, 0xFFFFFFFF);
				});
			}
		});
	}

	@Override
	protected void init() {
		int x = width / 2;
		int y = height / 2;
		String text = field == null ? startName : field.getValue();

		field = new EditBox(font, x - 100, y - 20, 200, 20, getTitle());
		field.setMaxLength(NameTags.MAX_LENGTH);
		field.setValue(text);
		addRenderableWidget(field);
		setInitialFocus(field);

		addRenderableWidget(Button.builder(Component.translatable("purely-improved.nametag.done"),
				button -> {
					if (!field.getValue().isBlank()) {
						ClientPlayNetworking.send(new NameMobPayload(entityId, field.getValue(), offHand));
						onClose();
					}
				}).bounds(x - 100, y + 10, 98, 20).build());
		addRenderableWidget(Button.builder(Component.translatable("purely-improved.nametag.cancel"),
				button -> onClose()).bounds(x + 2, y + 10, 98, 20).build());
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
