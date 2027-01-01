package purely.improved.mount;

import net.minecraft.world.entity.EntityType;
import net.minecraft.tags.TagKey;
import purely.improved.api.PurelyTags;
import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.phys.AABB;
import purely.improved.PurelyImproved;
import purely.improved.config.ModConfig;
import purely.improved.world.Loaded;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Horse upgrade: modes, leaves, a speed boost, higher step and no suffocating while ridden. */
public final class Horses {
	private static final AttachmentType<String> MODE =
			AttachmentRegistry.createPersistent(PurelyImproved.id("horse_mode"), Codec.STRING);
	private static final AttachmentType<BlockPos> ANCHOR =
			AttachmentRegistry.createPersistent(PurelyImproved.id("horse_anchor"), BlockPos.CODEC);

	private static final Identifier LEAVES = PurelyImproved.id("horse_leaves");
	private static final Identifier BOOST = PurelyImproved.id("horse_boost");
	private static final Identifier STEP = PurelyImproved.id("horse_step");
	private static final Identifier WAIT = PurelyImproved.id("horse_wait");

	private static final class Sprint {
		int boostUntil;
		int readyAt;
		double lastX;
		double lastZ;
		int stuckTicks;
	}

	private static final Map<UUID, Sprint> SPRINTS = new HashMap<>();
	// Horses that carry a rider modifier, so it can be taken away after dismounting.
	private static final Map<UUID, AbstractHorse> RIDDEN = new HashMap<>();

	private Horses() {
	}

	public static boolean isHorse(Entity entity) {
		return entity instanceof AbstractHorse && PurelyTags.is(entity, PurelyTags.HORSES);
	}

	public static boolean has(Entity entity, TagKey<EntityType<?>> ability) {
		return isHorse(entity) && PurelyTags.is(entity, ability);
	}

	public static boolean isRiddenHorse(Entity entity) {
		return ModConfig.get().betterHorses && isHorse(entity)
				&& entity.getFirstPassenger() instanceof net.minecraft.world.entity.player.Player;
	}

	/** One press: five seconds of boost, then ten seconds before the next one. */
	private static void sprintPressed(ServerPlayer player) {
		if (player.getVehicle() == null || !isRiddenHorse(player.getVehicle())
				|| !has(player.getVehicle(), PurelyTags.MOUNT_BOOST)) return;

		int time = player.level().getServer().getTickCount();
		Sprint sprint = SPRINTS.computeIfAbsent(player.getUUID(), id -> new Sprint());

		if (time >= sprint.readyAt) {
			sprint.boostUntil = time + 100;
			sprint.readyAt = time + 300;
		}
	}

	public static void register() {
		PayloadTypeRegistry.serverboundPlay().register(HorseSprintPayload.TYPE, HorseSprintPayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(HorseSprintPayload.TYPE,
				(payload, context) -> sprintPressed(context.player()));

		ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> !(source.is(DamageTypes.IN_WALL)
				&& (isRiddenHorse(entity) || entity.getVehicle() != null && isRiddenHorse(entity.getVehicle()))));

		// Sneaking and right clicking your own horse with an empty hand changes its mode.
		UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
			if (!ModConfig.get().betterHorses || hand != InteractionHand.MAIN_HAND || !player.isShiftKeyDown()
					|| !player.getMainHandItem().isEmpty() || player.isSpectator() || !has(entity, PurelyTags.MOUNT_MODES)
					|| !((AbstractHorse) entity).isTamed()) {
				return InteractionResult.PASS;
			}

			if (level.isClientSide()) {
				return InteractionResult.SUCCESS;
			}

			AbstractHorse horse = (AbstractHorse) entity;

			if (horse.getOwner() != player || !(player instanceof ServerPlayer serverPlayer)) {
				return InteractionResult.PASS;
			}

			String mode = switch (horse.getAttached(MODE) == null ? "" : horse.getAttached(MODE)) {
				case "follow" -> "roam";
				case "roam" -> "wait";
				default -> "follow";
			};
			horse.setAttached(MODE, mode);
			horse.setAttached(ANCHOR, horse.blockPosition());
			horse.getNavigation().stop();
			toggle(horse, Attributes.MOVEMENT_SPEED, WAIT, -1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, mode.equals("wait"));
			serverPlayer.sendSystemMessage(Component.translatable("purely-improved.horse." + mode));
			return InteractionResult.SUCCESS_SERVER;
		});

		ServerTickEvents.END_SERVER_TICK.register(server -> {
			int time = server.getTickCount();

			RIDDEN.values().removeIf(horse -> {
				if (!horse.isRemoved() && isRiddenHorse(horse)) return false;
				clearRider(horse);
				return true;
			});

			for (ServerPlayer player : server.getPlayerList().getPlayers()) {
				if (player.getVehicle() != null && isRiddenHorse(player.getVehicle())
						&& player.getVehicle().getFirstPassenger() == player) {
					ride(player, (AbstractHorse) player.getVehicle(), time);
				}
			}

			if (time % 10 != 0 || !ModConfig.get().betterHorses) return;

			for (AbstractHorse horse : Loaded.horses()) {
				if (has(horse, PurelyTags.MOUNT_MODES)) behave(horse);
			}
		});
	}

	private static void ride(ServerPlayer player, AbstractHorse horse, int time) {
		RIDDEN.put(horse.getUUID(), horse);
		Sprint sprint = SPRINTS.computeIfAbsent(player.getUUID(), id -> new Sprint());
		boolean boosting = time < sprint.boostUntil;

		// Running into something ends the boost: the rider pushes forward but the horse stays in place.
		double dx = horse.getX() - sprint.lastX;
		double dz = horse.getZ() - sprint.lastZ;
		sprint.lastX = horse.getX();
		sprint.lastZ = horse.getZ();
		boolean stuck = boosting && player.getLastClientInput().forward() && dx * dx + dz * dz < 0.0025;
		sprint.stuckTicks = stuck ? sprint.stuckTicks + 1 : 0;

		// A few ticks in a row, so one late position update does not count.
		if (sprint.stuckTicks >= 6) {
			sprint.boostUntil = time;
			sprint.readyAt = time + 200;
			boosting = false;
		}

		AABB box = horse.getBoundingBox();
		boolean inLeaves = has(horse, PurelyTags.MOUNT_LEAVES) && BlockPos.betweenClosedStream(box)
				.anyMatch(pos -> horse.level().getBlockState(pos).getBlock() instanceof LeavesBlock);

		var total = AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL;
		// A cobweb slows by about 75%, 70% less than that is 22%.
		toggle(horse, Attributes.MOVEMENT_SPEED, LEAVES, -0.22, total, inLeaves);
		toggle(horse, Attributes.MOVEMENT_SPEED, BOOST, 0.7, total, boosting);
		toggle(horse, Attributes.STEP_HEIGHT, STEP, 0.1, AttributeModifier.Operation.ADD_VALUE, true);
		// A waiting horse moves again as soon as somebody rides it.
		toggle(horse, Attributes.MOVEMENT_SPEED, WAIT, -1.0, total, false);
	}

	private static void clearRider(AbstractHorse horse) {
		for (Identifier id : new Identifier[]{LEAVES, BOOST}) {
			toggle(horse, Attributes.MOVEMENT_SPEED, id, 0, AttributeModifier.Operation.ADD_VALUE, false);
		}

		toggle(horse, Attributes.STEP_HEIGHT, STEP, 0, AttributeModifier.Operation.ADD_VALUE, false);
		toggle(horse, Attributes.MOVEMENT_SPEED, WAIT, -1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL,
				"wait".equals(horse.getAttached(MODE)));
	}

	private static void toggle(AbstractHorse horse, Holder<Attribute> attribute, Identifier id, double amount,
			AttributeModifier.Operation operation, boolean on) {
		AttributeInstance instance = horse.getAttribute(attribute);

		if (instance == null) return;

		if (on) {
			instance.addOrUpdateTransientModifier(new AttributeModifier(id, amount, operation));
		} else {
			instance.removeModifier(id);
		}
	}

	private static void behave(AbstractHorse horse) {
		String mode = horse.getAttached(MODE);

		if (mode == null || horse.isVehicle() || horse.isPassenger() || horse.isLeashed()) return;

		if (mode.equals("wait")) {
			toggle(horse, Attributes.MOVEMENT_SPEED, WAIT, -1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, true);
			horse.getNavigation().stop();
		} else if (mode.equals("roam")) {
			BlockPos anchor = horse.getAttached(ANCHOR);

			if (anchor != null && horse.blockPosition().distSqr(anchor) > 100) {
				horse.getNavigation().moveTo(anchor.getX(), anchor.getY(), anchor.getZ(), 1.0);
			}
		} else if (horse.getOwner() instanceof ServerPlayer owner && owner.level() == horse.level()) {
			double distance = horse.distanceTo(owner);

			if (distance > 32 && owner.onGround()) {
				horse.teleportTo(owner.getX(), owner.getY(), owner.getZ());
			} else if (distance > 4) {
				horse.getNavigation().moveTo(owner, 1.3);
			}
		}
	}
}
