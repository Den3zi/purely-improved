package purely.improved.api.grave;

import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;

public final class GraveEvents {
	/** Return false to have no grave; the game then drops the items as usual. */
	public static final Event<AllowCreate> ALLOW_CREATE = EventFactory.createArrayBacked(AllowCreate.class,
			listeners -> (player, level, source) -> {
				for (AllowCreate listener : listeners) {
					if (!listener.allow(player, level, source)) return false;
				}
				return true;
			});

	public static final Event<AfterCreate> AFTER_CREATE = EventFactory.createArrayBacked(AfterCreate.class,
			listeners -> (player, level, pos) -> {
				for (AfterCreate listener : listeners) listener.created(player, level, pos);
			});

	/** Return false to keep the grave closed. */
	public static final Event<AllowLoot> ALLOW_LOOT = EventFactory.createArrayBacked(AllowLoot.class,
			listeners -> (player, pos) -> {
				for (AllowLoot listener : listeners) {
					if (!listener.allow(player, pos)) return false;
				}
				return true;
			});

	public static final Event<AfterLoot> AFTER_LOOT = EventFactory.createArrayBacked(AfterLoot.class,
			listeners -> (player, pos) -> {
				for (AfterLoot listener : listeners) listener.looted(player, pos);
			});

	private GraveEvents() {
	}

	@FunctionalInterface
	public interface AllowCreate {
		boolean allow(ServerPlayer player, ServerLevel level, DamageSource source);
	}

	@FunctionalInterface
	public interface AfterCreate {
		void created(ServerPlayer player, ServerLevel level, BlockPos pos);
	}

	@FunctionalInterface
	public interface AllowLoot {
		boolean allow(ServerPlayer player, BlockPos pos);
	}

	@FunctionalInterface
	public interface AfterLoot {
		void looted(ServerPlayer player, BlockPos pos);
	}
}
