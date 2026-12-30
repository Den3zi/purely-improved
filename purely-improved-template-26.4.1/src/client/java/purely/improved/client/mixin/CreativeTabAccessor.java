package purely.improved.client.mixin;

import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.world.item.CreativeModeTab;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(CreativeModeInventoryScreen.class)
public interface CreativeTabAccessor {
	@Accessor("selectedTab")
	static CreativeModeTab purelyImproved$getSelectedTab() {
		throw new AssertionError();
	}
}
