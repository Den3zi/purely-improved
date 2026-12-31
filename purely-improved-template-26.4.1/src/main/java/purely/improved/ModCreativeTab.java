package purely.improved;

import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** One creative tab with every item of the mod. */
public final class ModCreativeTab {
	private ModCreativeTab() {
	}

	public static void register() {
		// Only used as the picture of the tab.
		Identifier iconId = PurelyImproved.id("gear_icon");
		Item icon = Registry.register(BuiltInRegistries.ITEM, iconId,
				new Item(new Item.Properties().setId(ResourceKey.create(Registries.ITEM, iconId))));

		Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, PurelyImproved.id("main"), FabricCreativeModeTab.builder()
				.title(Component.translatable("purely-improved.tab"))
				.icon(() -> new ItemStack(icon))
				// Every item registered by the mod shows up on its own, also future ones.
				.displayItems((context, entries) -> BuiltInRegistries.ITEM.stream()
						.filter(item -> item != icon
								&& BuiltInRegistries.ITEM.getKey(item).getNamespace().equals(PurelyImproved.MOD_ID))
						.forEach(item -> entries.accept(item)))
				.build());
	}
}
