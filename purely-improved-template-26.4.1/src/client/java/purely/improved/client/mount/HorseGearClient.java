package purely.improved.client.mount;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.resources.Identifier;
import purely.improved.PurelyImproved;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import purely.improved.client.mixin.ContainerScreenAccessor;
import purely.improved.config.ModConfig;
import purely.improved.mount.HorseGear;
import purely.improved.mount.HorseGearPayload;
import purely.improved.mount.Horses;

/** The extra slot in the horse screen and the picture of its content on the horse. */
public final class HorseGearClient {
	private static final Identifier SLOT_ICON = PurelyImproved.id("horse_slot");
	private static Entity lastClicked;

	private HorseGearClient() {
	}

	@SuppressWarnings({"unchecked", "rawtypes"})
	public static void register() {
		LivingEntityRenderLayerRegistrationCallback.EVENT.register((entityType, renderer, helper, context) -> {
			String name = BuiltInRegistries.ENTITY_TYPE.getKey(entityType).getPath();

			if (name.equals("horse") || name.equals("donkey") || name.equals("mule")
					|| name.equals("skeleton_horse") || name.equals("zombie_horse")) {
				helper.register(new HorseGearLayer((net.minecraft.client.renderer.entity.RenderLayerParent) renderer));
			}
		});

		UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
			if (level.isClientSide() && Horses.isHorse(entity)) lastClicked = entity;
			return InteractionResult.PASS;
		});

		ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
			if (!ModConfig.get().betterHorses || !(screen instanceof AbstractContainerScreen<?> container)
					|| !screen.getClass().getSimpleName().equals("HorseInventoryScreen")) {
				return;
			}

			Entity horse = horse(client);

			if (horse == null) return;

			ContainerScreenAccessor accessor = (ContainerScreenAccessor) container;

			// A plain slot for now, below the saddle and armor slots.
			// Drawn with the background, so the item on the cursor stays on top.
			ScreenEvents.afterBackground(screen).register((current, graphics) -> {
				int x = accessor.purelyImproved$getLeftPos() + 7;
				int y = accessor.purelyImproved$getTopPos() + 53;
				graphics.fill(x, y, x + 18, y + 18, 0xFF373737);
				graphics.fill(x + 1, y + 1, x + 18, y + 18, 0xFFFFFFFF);
				graphics.fill(x + 1, y + 1, x + 17, y + 17, 0xFF8B8B8B);
				ItemStack gear = HorseGear.get(horse);

				if (gear.isEmpty()) {
					graphics.blitSprite(GuiPipeline.TEXTURED, SLOT_ICON, x + 1, y + 1, 16, 16);
				} else {
					graphics.item(gear, x + 1, y + 1);
				}
			});

			ScreenMouseEvents.allowMouseClick(screen).register((current, event) -> {
				double x = event.x() - accessor.purelyImproved$getLeftPos() - 7;
				double y = event.y() - accessor.purelyImproved$getTopPos() - 53;

				if (x < 0 || y < 0 || x >= 18 || y >= 18) return true;

				ClientPlayNetworking.send(new HorseGearPayload(horse.getId(), event.button() == 1));
				return false;
			});
		});
	}

	private static Entity horse(Minecraft client) {
		if (client.player == null) return null;

		Entity vehicle = client.player.getVehicle();

		if (vehicle != null && Horses.isHorse(vehicle)) return vehicle;

		return lastClicked != null && !lastClicked.isRemoved() && lastClicked.distanceTo(client.player) < 8 ? lastClicked : null;
	}
}
