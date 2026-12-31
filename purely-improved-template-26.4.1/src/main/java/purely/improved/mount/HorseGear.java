package purely.improved.mount;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.equine.AbstractChestedHorse;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import purely.improved.PurelyImproved;
import purely.improved.config.ModConfig;
import purely.improved.mixin.HorseInventoryAccessor;

import java.util.ArrayList;
import java.util.List;

/** A chest or a banner in the horse's extra slot. A chest gives 15 slots, shown in the horse screen. */
public final class HorseGear {
	private record Entry(int slot, ItemStack stack) {
		static final Codec<Entry> CODEC = RecordCodecBuilder.create(instance -> instance.group(
				Codec.INT.fieldOf("slot").forGetter(Entry::slot),
				ItemStack.CODEC.fieldOf("stack").forGetter(Entry::stack)
		).apply(instance, Entry::new));
	}

	private static final AttachmentType<ItemStack> GEAR = AttachmentRegistry.create(PurelyImproved.id("horse_gear"),
			builder -> builder.persistent(ItemStack.CODEC).syncWith(ItemStack.STREAM_CODEC, AttachmentSyncPredicate.all()));
	private static final AttachmentType<List<Entry>> STORAGE =
			AttachmentRegistry.createPersistent(PurelyImproved.id("horse_storage"), Entry.CODEC.listOf());

	public static final int COLUMNS = 5;
	private static final int SIZE = COLUMNS * 3;

	private HorseGear() {
	}

	public static ItemStack get(Entity horse) {
		ItemStack gear = horse.getAttached(GEAR);
		return gear == null ? ItemStack.EMPTY : gear;
	}

	public static boolean hasChest(Entity horse) {
		return ModConfig.get().betterHorses && get(horse).is(Items.CHEST);
	}

	public static void register() {
		PayloadTypeRegistry.serverboundPlay().register(HorseGearPayload.TYPE, HorseGearPayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(HorseGearPayload.TYPE, (payload, context) -> click(context.player(), payload));

		ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
			ItemStack gear = get(entity);

			if (gear.isEmpty()) return;

			// The game itself drops what was in the horse's slots.
			Block.popResource(entity.level(), entity.blockPosition(), gear.copy());
			entity.removeAttached(STORAGE);
			entity.removeAttached(GEAR);
		});

		// The game does not save a horse's slots, so they are copied to the horse whenever they change.
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			for (ServerLevel level : server.getAllLevels()) {
				for (Entity entity : level.getAllEntities()) {
					if (entity instanceof AbstractHorse horse && horse.isAlive() && hasChest(horse)) {
						prepare(horse);
						save(horse);
					}
				}
			}
		});
	}

	/** Gives the horse its 15 slots and fills them with what was saved. */
	private static void prepare(AbstractHorse horse) {
		HorseInventoryAccessor access = (HorseInventoryAccessor) horse;
		SimpleContainer current = access.purelyImproved$getInventory();

		if (current != null && current.getContainerSize() == SIZE) return;

		SimpleContainer container = new SimpleContainer(SIZE);
		List<Entry> stored = horse.getAttached(STORAGE);

		if (stored != null) {
			for (Entry entry : stored) {
				if (entry.slot() < SIZE) {
					container.setItem(entry.slot(), entry.stack().copy());
				} else {
					// Left from the earlier 27 slot chest.
					Block.popResource(horse.level(), horse.blockPosition(), entry.stack().copy());
				}
			}
		}

		access.purelyImproved$setInventory(container);
		save(horse);
	}

	private static void save(AbstractHorse horse) {
		SimpleContainer container = ((HorseInventoryAccessor) horse).purelyImproved$getInventory();
		List<Entry> now = new ArrayList<>();

		for (int i = 0; i < container.getContainerSize(); i++) {
			ItemStack stack = container.getItem(i);
			if (!stack.isEmpty()) now.add(new Entry(i, stack.copy()));
		}

		List<Entry> before = horse.getAttachedOrElse(STORAGE, List.of());
		boolean same = before.size() == now.size();

		for (int i = 0; same && i < now.size(); i++) {
			same = before.get(i).slot() == now.get(i).slot() && ItemStack.matches(before.get(i).stack(), now.get(i).stack());
		}

		if (!same) horse.setAttached(STORAGE, now);
	}

	private static void click(ServerPlayer player, HorseGearPayload payload) {
		if (!ModConfig.get().betterHorses || player.isSpectator()
				|| !(player.level().getEntity(payload.horseId()) instanceof AbstractHorse horse) || !Horses.isHorse(horse)
				|| !horse.isTamed() || !horse.isAlive() || player.distanceTo(horse) > 8) {
			return;
		}

		ItemStack gear = get(horse);
		ItemStack carried = player.containerMenu.getCarried();

		if (gear.isEmpty()) {
			// Donkeys and mules carry chests of their own.
			boolean chest = carried.is(Items.CHEST) && !(horse instanceof AbstractChestedHorse);

			if (chest || carried.is(ItemTags.BANNERS)) {
				horse.setAttached(GEAR, carried.copyWithCount(1));
				carried.shrink(1);
				player.containerMenu.broadcastChanges();

				if (chest) {
					prepare(horse);
					// Opened again, now with the chest slots.
					horse.openCustomInventoryScreen(player);
				}
			}
		} else if (payload.rightClick() && carried.isEmpty()) {
			boolean chest = gear.is(Items.CHEST);

			if (chest) {
				prepare(horse);

				if (!((HorseInventoryAccessor) horse).purelyImproved$getInventory().isEmpty()) {
					player.sendSystemMessage(Component.translatable("purely-improved.horse.chestNotEmpty"));
					return;
				}
			}

			player.containerMenu.setCarried(gear.copy());
			horse.removeAttached(GEAR);
			horse.removeAttached(STORAGE);
			player.containerMenu.broadcastChanges();

			if (chest) {
				((HorseInventoryAccessor) horse).purelyImproved$setInventory(new SimpleContainer(0));
				horse.openCustomInventoryScreen(player);
			}
		}
	}
}
