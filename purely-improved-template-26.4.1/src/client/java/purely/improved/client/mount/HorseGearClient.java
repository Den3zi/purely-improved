package purely.improved.client.mount;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Items;
import net.minecraft.world.inventory.Slot;
import purely.improved.client.inventory.FlyingItems;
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
	// Where the extra slot is, for the flying item animation.
	private static final int GEAR_X = 8;
	private static final int GEAR_Y = 54;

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
				ItemStack gear = FlyingItems.displayedAt(GEAR_X, GEAR_Y, HorseGear.get(horse));

				if (gear.isEmpty()) {
					graphics.blitSprite(GuiPipeline.TEXTURED, SLOT_ICON, x + 1, y + 1, 16, 16);
				} else {
					graphics.item(gear, x + 1, y + 1);
				}
			});

			ScreenMouseEvents.allowMouseClick(screen).register((current, event) -> {
				double x = event.x() - accessor.purelyImproved$getLeftPos() - 7;
				double y = event.y() - accessor.purelyImproved$getTopPos() - 53;
				boolean shift = event.hasShiftDown();

				if (x >= 0 && y >= 0 && x < 18 && y < 18) {
					if (shift) flyBack(container, horse);

					ClientPlayNetworking.send(new HorseGearPayload(horse.getId(), shift, -1));
					return false;
				}

				// Shift-click on a chest or banner in the inventory fills the empty slot.
				SlotWidget hovered = accessor.purelyImproved$getHoveredSlot();

				if (shift && hovered != null && HorseGear.get(horse).isEmpty()
						&& hovered.slot().container instanceof Inventory
						&& (hovered.slot().getItem().is(Items.CHEST) || hovered.slot().getItem().is(ItemTags.BANNERS))) {
					FlyingItems.fly(hovered.slot().getItem().copyWithCount(1), hovered.slot().x, hovered.slot().y,
							GEAR_X, GEAR_Y, ItemStack.EMPTY);
					ClientPlayNetworking.send(new HorseGearPayload(horse.getId(), true, hovered.slot().index));
					return false;
				}

				return true;
			});
		});
	}

	/** Animates the slot content going to the place the server will put it. */
	private static void flyBack(AbstractContainerScreen<?> screen, Entity horse) {
		ItemStack gear = HorseGear.get(horse);

		if (gear.isEmpty()) return;

		Slot target = null;
		int best = Integer.MAX_VALUE;

		for (Slot slot : screen.getMenu().slots) {
			if (!(slot.container instanceof Inventory) || slot.getContainerSlot() >= 36) continue;

			// Same order as the game: a matching stack first, then the first free place, hotbar first.
			boolean matching = ItemStack.isSameItemSameComponents(slot.getItem(), gear)
					&& slot.getItem().getCount() < slot.getItem().getMaxStackSize();

			if (!matching && slot.hasItem()) continue;

			int rank = slot.getContainerSlot() + (matching ? 0 : 100);

			if (rank < best) {
				best = rank;
				target = slot;
			}
		}

		if (target != null) {
			FlyingItems.fly(gear, GEAR_X, GEAR_Y, target.x, target.y, target.getItem().copy());
		}
	}

	private static Entity horse(Minecraft client) {
		if (client.player == null) return null;

		Entity vehicle = client.player.getVehicle();

		if (vehicle != null && Horses.isHorse(vehicle)) return vehicle;

		return lastClicked != null && !lastClicked.isRemoved() && lastClicked.distanceTo(client.player) < 8 ? lastClicked : null;
	}
}
