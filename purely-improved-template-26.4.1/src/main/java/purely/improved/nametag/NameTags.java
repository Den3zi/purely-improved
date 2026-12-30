package purely.improved.nametag;

import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import purely.improved.PurelyImproved;
import purely.improved.config.ModConfig;

/** Naming a mob uses the tag up; the mob gives a blank one back when it dies. */
public final class NameTags {
	public static final int MAX_LENGTH = 50;
	// Saved with the mob, so only tags that were really used on it come back.
	private static final AttachmentType<Boolean> TAGGED =
			AttachmentRegistry.createPersistent(PurelyImproved.id("name_tagged"), Codec.BOOL);

	private NameTags() {
	}

	public static boolean canName(Entity entity) {
		return entity instanceof Mob
				&& !BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).getPath().equals("ender_dragon");
	}

	public static void register() {
		PayloadTypeRegistry.serverboundPlay().register(NameMobPayload.TYPE, NameMobPayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(NameMobPayload.TYPE, (payload, context) -> name(context.player(), payload));

		ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
			if (Boolean.TRUE.equals(entity.getAttached(TAGGED))) {
				Block.popResource(entity.level(), entity.blockPosition(), new ItemStack(Items.NAME_TAG));
			}
		});
	}

	private static void name(ServerPlayer player, NameMobPayload payload) {
		InteractionHand hand = payload.offHand() ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
		ItemStack held = player.getItemInHand(hand);
		Entity entity = player.level().getEntity(payload.entityId());
		String name = payload.name().strip();

		if (!ModConfig.get().nameTags || player.isSpectator() || !held.is(Items.NAME_TAG) || name.isEmpty()
				|| name.length() > MAX_LENGTH || entity == null || !canName(entity)
				|| !entity.isAlive() || player.distanceTo(entity) > 10) {
			return;
		}

		Mob mob = (Mob) entity;
		boolean hadTag = Boolean.TRUE.equals(mob.getAttached(TAGGED));
		mob.setCustomName(Component.literal(name));
		mob.setPersistenceRequired();
		mob.setAttached(TAGGED, true);

		if (!player.isCreative()) {
			held.shrink(1);

			// The tag that was on the mob before goes back to the player.
			if (hadTag) {
				ItemStack old = new ItemStack(Items.NAME_TAG);
				player.getInventory().add(old);

				if (!old.isEmpty()) {
					Block.popResource(player.level(), player.blockPosition(), old);
				}
			}
		}
	}
}
