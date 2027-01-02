package purely.improved.station;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import purely.improved.api.VisualWorkstations;
import purely.improved.config.ModConfig;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;

/**
 * Keeps the open menus of one station showing the same items, which also live in the chunk.
 * Everything runs on the server thread, and menus are synced before and after every click,
 * so an item is never in two places.
 */
public final class Stations {
	private static final class Open {
		final ServerLevel level;
		final BlockPos pos;
		final VisualWorkstations.Station station;
		final int facing;
		List<ItemStack> last;

		Open(ServerLevel level, BlockPos pos, VisualWorkstations.Station station, int facing) {
			this.level = level;
			this.pos = pos;
			this.station = station;
			this.facing = facing;
		}
	}

	private record Landing(ServerLevel level, BlockPos pos, Stored stored) {
	}

	private static final Map<AbstractContainerMenu, Open> OPEN = new IdentityHashMap<>();
	private static final Map<UUID, BlockPos> CLICKED = new WeakHashMap<>();
	private static final Set<LevelChunk> CHUNKS = new LinkedHashSet<>();
	private static final List<Landing> LANDING = new ArrayList<>();
	// Set while menus are filled from here, so that does not count as a change.
	private static boolean filling;

	private Stations() {
	}

	public static void register() {
		UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
			if (player instanceof ServerPlayer) CLICKED.put(player.getUUID(), hit.getBlockPos().immutable());
			return InteractionResult.PASS;
		});

		ServerChunkEvents.CHUNK_LOAD.register((level, chunk, generated) -> {
			if (chunk.getAttached(Stored.CHUNK) != null) CHUNKS.add(chunk);
		});
		ServerChunkEvents.CHUNK_UNLOAD.register((level, chunk) -> CHUNKS.remove(chunk));

		ServerEntityEvents.ENTITY_UNLOAD.register((entity, level) -> {
			Stored carried = entity.getAttached(Stored.CARRIED);

			if (carried != null && entity instanceof FallingBlockEntity && entity.getRemovalReason() != null
					&& entity.getRemovalReason().shouldDestroy()) {
				LANDING.add(new Landing(level, entity.blockPosition(), carried));
			}
		});

		ServerTickEvents.END_SERVER_TICK.register(server -> {
			for (Open open : List.copyOf(OPEN.values())) {
				sync(open.level, open.pos);
			}

			List<Landing> landed = List.copyOf(LANDING);
			LANDING.clear();
			landed.forEach(Stations::land);

			// Whatever removed a station (player, explosion, piston, falling), its items are dealt with here.
			for (LevelChunk chunk : List.copyOf(CHUNKS)) {
				if (!(chunk.getLevel() instanceof ServerLevel level)) continue;

				for (Stored stored : entries(chunk)) {
					if (VisualWorkstations.of(level.getBlockState(stored.pos())) == null) {
						gone(level, stored.pos());
					}
				}
			}
		});
	}

	/** Called after the game opened a menu for the player. */
	public static void opened(ServerPlayer player) {
		BlockPos pos = CLICKED.remove(player.getUUID());
		AbstractContainerMenu menu = player.containerMenu;

		if (pos == null || !ModConfig.get().visualWorkstations || !(player.level() instanceof ServerLevel level)) return;

		VisualWorkstations.Station station = VisualWorkstations.of(level.getBlockState(pos));

		if (station == null || !station.menu().test(menu)) return;

		sync(level, pos);
		Open open = new Open(level, pos, station, player.getDirection().get2DDataValue());
		Stored stored = find(level, pos);
		open.last = read(menu, station);
		OPEN.put(menu, open);

		if (stored != null) {
			fill(menu, open, stored.items());
			// The items turn towards the player who opened last.
			put(level, new Stored(pos, open.facing, stored.items()));
		}

		menu.broadcastChanges();
	}

	/** Before and after a click. */
	public static void touched(AbstractContainerMenu menu) {
		Open open = OPEN.get(menu);

		if (open != null && !filling) sync(open.level, open.pos);
	}

	/** The menu is closing: the items stay on the station instead of going back to the player. */
	public static void closing(AbstractContainerMenu menu) {
		Open open = OPEN.get(menu);

		if (open == null) return;

		sync(open.level, open.pos);
		OPEN.remove(menu);
		fill(menu, open, List.of());
	}

	private static void sync(ServerLevel level, BlockPos pos) {
		for (Map.Entry<AbstractContainerMenu, Open> entry : List.copyOf(OPEN.entrySet())) {
			Open open = entry.getValue();

			if (open.level != level || !open.pos.equals(pos)) continue;

			List<ItemStack> now = read(entry.getKey(), open.station);

			if (same(now, open.last)) continue;

			// This menu changed: store it and show it in the other menus of the block.
			open.last = now;
			put(level, new Stored(pos, open.facing, now));

			OPEN.forEach((other, view) -> {
				if (other != entry.getKey() && view.level == level && view.pos.equals(pos)) {
					fill(other, view, now);
					other.broadcastChanges();
				}
			});
		}
	}

	private static List<ItemStack> read(AbstractContainerMenu menu, VisualWorkstations.Station station) {
		List<ItemStack> items = new ArrayList<>();

		for (int i = 0; i < station.slots(); i++) {
			items.add(menu.getSlot(station.firstSlot() + i).getItem().copy());
		}

		return items;
	}

	private static void fill(AbstractContainerMenu menu, Open open, List<ItemStack> items) {
		filling = true;

		for (int i = 0; i < open.station.slots(); i++) {
			ItemStack stack = i < items.size() ? items.get(i).copy() : ItemStack.EMPTY;
			menu.getSlot(open.station.firstSlot() + i).set(stack);
		}

		open.last = read(menu, open.station);
		filling = false;
	}

	private static boolean same(List<ItemStack> first, List<ItemStack> second) {
		if (first.size() != second.size()) return false;

		for (int i = 0; i < first.size(); i++) {
			if (!ItemStack.matches(first.get(i), second.get(i))) return false;
		}

		return true;
	}

	private static List<Stored> entries(LevelChunk chunk) {
		List<Stored> list = chunk.getAttached(Stored.CHUNK);
		return list == null ? List.of() : list;
	}

	private static Stored find(ServerLevel level, BlockPos pos) {
		for (Stored stored : entries(level.getChunkAt(pos))) {
			if (stored.pos().equals(pos)) return stored;
		}

		return null;
	}

	private static void put(ServerLevel level, Stored stored) {
		LevelChunk chunk = level.getChunkAt(stored.pos());
		List<Stored> list = new ArrayList<>(entries(chunk));
		list.removeIf(other -> other.pos().equals(stored.pos()));

		if (!stored.isEmpty()) list.add(stored);

		chunk.setAttached(Stored.CHUNK, list);
		CHUNKS.add(chunk);
	}

	/** The block at pos is no station any more. */
	private static void gone(ServerLevel level, BlockPos pos) {
		sync(level, pos);

		for (Map.Entry<AbstractContainerMenu, Open> entry : List.copyOf(OPEN.entrySet())) {
			if (entry.getValue().level == level && entry.getValue().pos.equals(pos)) {
				OPEN.remove(entry.getKey());
				fill(entry.getKey(), entry.getValue(), List.of());
			}
		}

		Stored stored = find(level, pos);

		if (stored == null) return;

		put(level, new Stored(pos, stored.facing(), List.of()));

		// A falling anvil takes its items along.
		for (FallingBlockEntity falling : level.getEntitiesOfClass(FallingBlockEntity.class, new AABB(pos).inflate(0.5))) {
			if (VisualWorkstations.of(falling.getBlockState()) != null && falling.getAttached(Stored.CARRIED) == null) {
				falling.setAttached(Stored.CARRIED, stored);
				return;
			}
		}

		drop(level, pos, stored);
	}

	private static void land(Landing landing) {
		BlockPos pos = landing.pos();

		if (VisualWorkstations.of(landing.level().getBlockState(pos)) != null && find(landing.level(), pos) == null) {
			put(landing.level(), new Stored(pos, landing.stored().facing(), landing.stored().items()));
		} else {
			drop(landing.level(), pos, landing.stored());
		}
	}

	private static void drop(ServerLevel level, BlockPos pos, Stored stored) {
		for (ItemStack stack : stored.items()) {
			if (!stack.isEmpty()) Block.popResource(level, pos, stack.copy());
		}
	}
}
