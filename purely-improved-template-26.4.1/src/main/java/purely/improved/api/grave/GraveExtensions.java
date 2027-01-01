package purely.improved.api.grave;

import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Lets a mod with its own slots (trinkets, artifacts) put their content into the grave. */
public final class GraveExtensions {
	public interface GraveExtension {
		/** Remove the items from your slots and return them. Do not return anything you leave in place. */
		List<ItemStack> take(ServerPlayer player);

		/** Put the items back. Return what did not fit; it goes to the inventory or drops. */
		default List<ItemStack> giveBack(ServerPlayer player, List<ItemStack> items) {
			return items;
		}
	}

	private static final Map<Identifier, GraveExtension> EXTENSIONS = new LinkedHashMap<>();

	private GraveExtensions() {
	}

	/** The id is saved in the grave, so keep it the same between versions. */
	public static void register(Identifier id, GraveExtension extension) {
		EXTENSIONS.put(id, extension);
	}

	public static Map<Identifier, GraveExtension> all() {
		return Collections.unmodifiableMap(EXTENSIONS);
	}
}
