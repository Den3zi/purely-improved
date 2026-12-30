package purely.improved.mount;

import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.entity.vehicle.boat.AbstractChestBoat;
import purely.improved.PurelyImproved;
import purely.improved.config.ModConfig;

import java.util.ArrayList;
import java.util.List;

/** A banner on the second seat of a boat. An invisible armor stand sits there and wears it. */
public final class BoatBanners {
	private static final AttachmentType<Boolean> HOLDER =
			AttachmentRegistry.createPersistent(PurelyImproved.id("banner_holder"), Codec.BOOL);

	private BoatBanners() {
	}

	public static boolean isHolder(Entity entity) {
		return Boolean.TRUE.equals(entity.getAttached(HOLDER));
	}

	public static void register() {
		UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
			// The click may hit the boat or the banner holder sitting in it.
			Entity target = entity instanceof ArmorStand && entity.getVehicle() instanceof AbstractBoat ? entity.getVehicle() : entity;

			if (!ModConfig.get().boatBanner || player.isSpectator() || !(target instanceof AbstractBoat boat)
					|| boat instanceof AbstractChestBoat) {
				return InteractionResult.PASS;
			}

			ArmorStand holder = boat.getPassengers().stream()
					.filter(passenger -> passenger instanceof ArmorStand).map(passenger -> (ArmorStand) passenger)
					.findFirst().orElse(null);
			ItemStack held = player.getItemInHand(hand);

			if (player.isShiftKeyDown() && holder != null) {
				if (level instanceof ServerLevel server) {
					ItemStack banner = holder.getItemBySlot(EquipmentSlot.HEAD).copy();
					holder.discard();

					if (!player.getInventory().add(banner)) {
						Block.popResource(server, boat.blockPosition(), banner);
					}
				}

				return InteractionResult.SUCCESS;
			}

			if (holder == null && held.is(ItemTags.BANNERS) && boat.getPassengers().size() < 2) {
				if (level instanceof ServerLevel server) {
					ArmorStand stand = new ArmorStand(server, boat.getX(), boat.getY(), boat.getZ());
					stand.setInvisible(true);
					stand.setSilent(true);
					stand.setItemSlot(EquipmentSlot.HEAD, held.copyWithCount(1));
					stand.setAttached(HOLDER, true);
					server.addFreshEntity(stand);

					if (stand.startRiding(boat)) {
						if (!player.isCreative()) held.shrink(1);
					} else {
						stand.discard();
					}
				}

				return InteractionResult.SUCCESS;
			}

			// Touching the holder must not swap its equipment.
			return entity instanceof ArmorStand && holder != null ? InteractionResult.FAIL : InteractionResult.PASS;
		});

		ServerTickEvents.END_SERVER_TICK.register(server -> {
			for (ServerLevel level : server.getAllLevels()) {
				List<ArmorStand> lost = new ArrayList<>();

				for (Entity entity : level.getAllEntities()) {
					if (!(entity instanceof ArmorStand stand) || !Boolean.TRUE.equals(stand.getAttached(HOLDER))) continue;

					if (stand.getVehicle() instanceof AbstractBoat boat) {
						// The banner looks backwards.
						float back = boat.getYRot() + 180.0F;
						stand.setYRot(back);
						stand.setYHeadRot(back);
						stand.setYBodyRot(back);
					} else {
						lost.add(stand);
					}
				}

				// The boat is gone: give the banner back to the world.
				for (ArmorStand stand : lost) {
					Block.popResource(level, stand.blockPosition(), stand.getItemBySlot(EquipmentSlot.HEAD).copy());
					stand.discard();
				}
			}
		});
	}
}
