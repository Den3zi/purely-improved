package purely.improved.client.nametag;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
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

/** Name field with Cancel and a Done button that has to be held for three seconds. */
public class NameTagScreen extends Screen {
	private static final long HOLD = 3_000_000_000L;

	private final int entityId;
	private final boolean offHand;
	private final String startName;
	private EditBox field;
	private Button done;
	private long holdingSince = -1;
	private boolean mouseDown;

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
				// Tracks whether the mouse button is still held.
				ScreenMouseEvents.allowMouseClick(screen).register((current, event) -> {
					nameScreen.mouseDown = true;
					return true;
				});
				ScreenMouseEvents.allowMouseRelease(screen).register((current, event) -> {
					nameScreen.mouseDown = false;
					return true;
				});
				ScreenEvents.afterExtract(screen).register((current, graphics) -> {
					int x = nameScreen.width / 2;
					int y = nameScreen.height / 2;
					graphics.centeredText(client.font, nameScreen.getTitle(), x, y - 34, 0xFFFFFFFF);

					// The loading bar over the Done button.
					float progress = nameScreen.progress();

					if (progress > 0) {
						Button button = nameScreen.done;
						int left = button.getX() + 2;
						int bottom = button.getY() + button.getHeight() - 2;
						graphics.fill(left, bottom - 3, left + (int) ((button.getWidth() - 4) * progress), bottom, 0xFF55DD55);
					}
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

		done = addRenderableWidget(Button.builder(Component.translatable("purely-improved.nametag.done"),
				button -> holdingSince = System.nanoTime()).bounds(x - 100, y + 10, 98, 20).build());
		addRenderableWidget(Button.builder(Component.translatable("purely-improved.nametag.cancel"),
				button -> onClose()).bounds(x + 2, y + 10, 98, 20).build());
	}

	/** 0 to 1; goes back to 0 as soon as the mouse button is let go or leaves Done. */
	private float progress() {
		if (holdingSince < 0) return 0;

		if (!mouseDown || !done.isHovered() || field.getValue().isBlank()) {
			holdingSince = -1;
			return 0;
		}

		return Math.min(1.0F, (System.nanoTime() - holdingSince) / (float) HOLD);
	}

	@Override
	public void tick() {
		if (progress() >= 1.0F) {
			holdingSince = -1;
			ClientPlayNetworking.send(new NameMobPayload(entityId, field.getValue(), offHand));
			onClose();
		}
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
