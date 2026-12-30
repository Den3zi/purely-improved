package purely.improved.cooking;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import purely.improved.PurelyImproved;

public final class ModItems {
	public static Item ASH;

	private ModItems() {
	}

	public static void register() {
		Identifier id = PurelyImproved.id("ash");
		ASH = Registry.register(BuiltInRegistries.ITEM, id,
				new Item(new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id))));
	}
}
