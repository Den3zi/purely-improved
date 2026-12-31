package purely.improved.mount;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import purely.improved.PurelyImproved;
import purely.improved.config.ModConfig;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/** A chest or a banner in the horse's extra slot. A chest gives the horse 27 slots of storage. */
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

	// One shared container per horse, so two players never work on two copies.
	private static final Map<AbstractHorse, SimpleContainer> OPEN = new WeakHashMap<>();

	private HorseGear() {
	}

	public static ItemStack get(Entity horse) {
		ItemStack gear = horse.getAttached(GEAR);
		return gear == null ? ItemStack.EMPTY : gear;
	}

	public static void register() {
		PayloadTypeRegistry.serverboundPlay().register(HorseGearPayload.TYPE, HorseGearPayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(HorseGearPayload.TYPE, (payload, context) -> click(context.player(), payload));

		ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
			ItemStack gear = get(entity);

			if (gear.isEmpty()) return;

			Block.popResource(entity.level(), entity.blockPosition(), gear.copy());
			List<Entry> stored = entity.getAttached(STORAGE);

			if (stored != null) {
				stored.forEach(entry -> Block.popResource(entity.level(), entity.blockPosition(), entry.stack().copy()));
			}

			entity.removeAttached(STORAGE);
			entity.removeAttached(GEAR);
		});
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
			if (carried.is(Items.CHEST) || carried.is(ItemTags.BANNERS)) {
				horse.setAttached(GEAR, carried.copyWithCount(1));
				carried.shrink(1);
				player.containerMenu.broadcastChanges();
			}
		} else if (!payload.rightClick() && gear.is(Items.CHEST)) {
			open(player, horse);
		} else if (payload.rightClick() && carried.isEmpty()) {
			List<Entry> stored = horse.getAttached(STORAGE);

			if (stored != null && !stored.isEmpty()) {
				player.sendSystemMessage(Component.translatable("purely-improved.horse.chestNotEmpty"));
				return;
			}

			player.containerMenu.setCarried(gear.copy());
			horse.removeAttached(GEAR);
			OPEN.remove(horse);
			player.containerMenu.broadcastChanges();
		}
	}

	private static void open(ServerPlayer player, AbstractHorse horse) {
		SimpleContainer container = OPEN.computeIfAbsent(horse, HorseGear::load);
		player.openMenu(new SimpleMenuProvider((id, inventory, opener) -> ChestMenu.threeRows(id, inventory, container),
				Component.translatable("purely-improved.horse.storage")));
	}

	private static SimpleContainer load(AbstractHorse horse) {
		SimpleContainer container = new SimpleContainer(27) {
			@Override
			public void setChanged() {
				super.setChanged();
				save(horse, this);
			}

			@Override
			public boolean stillValid(Player player) {
				return horse.isAlive() && get(horse).is(Items.CHEST) && player.distanceTo(horse) < 8;
			}
		};
		List<Entry> stored = horse.getAttached(STORAGE);

		if (stored != null) {
			// Copy first: filling the container saves it again.
			for (Entry entry : List.copyOf(stored)) {
				container.setItem(entry.slot(), entry.stack().copy());
			}
		}

		return container;
	}

	private static void save(AbstractHorse horse, SimpleContainer container) {
		List<Entry> stored = new ArrayList<>();

		for (int i = 0; i < container.getContainerSize(); i++) {
			ItemStack stack = container.getItem(i);
			if (!stack.isEmpty()) stored.add(new Entry(i, stack.copy()));
		}

		horse.setAttached(STORAGE, stored);
	}
}
