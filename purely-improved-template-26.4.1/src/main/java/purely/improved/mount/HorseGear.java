package purely.improved.mount;

import purely.improved.api.PurelyTags;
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
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.equine.AbstractChestedHorse;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import purely.improved.PurelyImproved;
import purely.improved.config.ModConfig;
import purely.improved.mixin.HorseInventoryAccessor;
import purely.improved.world.Loaded;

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
			// Unless the slots were never filled, because the horse upgrade is switched off.
			SimpleContainer slots = ((HorseInventoryAccessor) entity).purelyImproved$getInventory();
			List<Entry> stored = entity.getAttached(STORAGE);

			if (stored != null && (slots == null || slots.getContainerSize() != SIZE)) {
				stored.forEach(entry -> Block.popResource(entity.level(), entity.blockPosition(), entry.stack().copy()));
			}

			Block.popResource(entity.level(), entity.blockPosition(), gear.copy());
			entity.removeAttached(STORAGE);
			entity.removeAttached(GEAR);
		});

		// The game does not save a horse's slots, so they are copied to the horse whenever they change.
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			for (AbstractHorse horse : Loaded.horses()) {
				if (horse.isAlive() && hasChest(horse)) {
					prepare(horse);
					save(horse);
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
				|| !(player.level().getEntity(payload.horseId()) instanceof AbstractHorse horse) || !Horses.has(horse, PurelyTags.MOUNT_GEAR)
				|| !horse.isTamed() || !horse.isAlive() || player.distanceTo(horse) > 8) {
			return;
		}

		ItemStack gear = get(horse);
		ItemStack carried = player.containerMenu.getCarried();

		if (payload.fromSlot() >= 0) {
			// Shift-click on an inventory item: move one into the empty horse slot.
			if (!gear.isEmpty() || payload.fromSlot() >= player.containerMenu.slots.size()) return;

			Slot slot = player.containerMenu.slots.get(payload.fromSlot());

			if (slot.container instanceof Inventory && fits(horse, slot.getItem())) {
				ItemStack one = slot.getItem().copyWithCount(1);
				slot.getItem().shrink(1);
				slot.setChanged();
				change(player, horse, one, carried.copy());
			}
		} else if (payload.shift()) {
			// Shift-click on the horse slot: back into the inventory.
			if (gear.isEmpty() || !canRemove(player, horse)) return;

			ItemStack old = gear.copy();
			change(player, horse, ItemStack.EMPTY, carried.copy());
			give(player, old);
		} else if (fits(horse, carried)) {
			// Put in, or swap with what is there.
			if (!gear.isEmpty() && !canRemove(player, horse)) return;

			ItemStack old = gear.copy();
			ItemStack rest = carried.copy();
			ItemStack one = rest.split(1);

			if (rest.isEmpty()) {
				change(player, horse, one, old);
			} else {
				change(player, horse, one, rest);
				give(player, old);
			}
		} else if (carried.isEmpty() && !gear.isEmpty() && canRemove(player, horse)) {
			change(player, horse, ItemStack.EMPTY, gear.copy());
		}
	}

	private static boolean fits(AbstractHorse horse, ItemStack stack) {
		// Donkeys and mules carry chests of their own.
		return stack.is(ItemTags.BANNERS) || stack.is(Items.CHEST) && !(horse instanceof AbstractChestedHorse);
	}

	private static boolean canRemove(ServerPlayer player, AbstractHorse horse) {
		if (!get(horse).is(Items.CHEST)) return true;

		prepare(horse);

		if (((HorseInventoryAccessor) horse).purelyImproved$getInventory().isEmpty()) return true;

		player.sendSystemMessage(Component.translatable("purely-improved.horse.chestNotEmpty"));
		return false;
	}

	private static void give(ServerPlayer player, ItemStack stack) {
		if (stack.isEmpty()) return;

		player.getInventory().add(stack);

		if (!stack.isEmpty()) {
			Block.popResource(player.level(), player.blockPosition(), stack);
		}
	}

	/** Sets the new content of the slot and leaves cursor on the mouse cursor. */
	private static void change(ServerPlayer player, AbstractHorse horse, ItemStack gear, ItemStack cursor) {
		boolean had = get(horse).is(Items.CHEST);
		boolean has = gear.is(Items.CHEST);

		if (gear.isEmpty()) {
			horse.removeAttached(GEAR);
		} else {
			horse.setAttached(GEAR, gear);
		}

		if (had != has) {
			horse.removeAttached(STORAGE);

			if (has) {
				prepare(horse);
			} else {
				((HorseInventoryAccessor) horse).purelyImproved$setInventory(new SimpleContainer(0));
			}

			// The screen is opened again for the new slots. An item on the cursor would be put away
			// by closing the old one, so it is handed over afterwards.
			player.containerMenu.setCarried(ItemStack.EMPTY);
			// Closing first would grab the mouse and put it in the middle of the screen. The old menu
			// is retired quietly instead, and the new screen simply replaces the old one.
			player.containerMenu.removed(player);
			player.containerMenu = player.inventoryMenu;
			horse.openCustomInventoryScreen(player);
		}

		player.containerMenu.setCarried(cursor);
		player.containerMenu.broadcastChanges();
	}
}
