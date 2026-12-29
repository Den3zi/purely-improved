package purely.improved.client.mixin;

import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.world.inventory.ContainerInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import purely.improved.client.inventory.FlyingItems;

/** Watches shift-clicks and double clicks to animate the moved items. */
// The creative screen has its own slotClicked, so both are needed.
@Mixin({AbstractContainerScreen.class, CreativeModeInventoryScreen.class})
public abstract class SlotClickMixin {
	@Inject(method = "slotClicked", at = @At("HEAD"))
	private void purelyImproved$before(SlotWidget widget, int slotId, int button, ContainerInput input, CallbackInfo info) {
		FlyingItems.beforeClick((AbstractContainerScreen<?>) (Object) this, input);
	}

	@Inject(method = "slotClicked", at = @At("RETURN"))
	private void purelyImproved$after(SlotWidget widget, int slotId, int button, ContainerInput input, CallbackInfo info) {
		if (widget != null) {
			FlyingItems.afterClick((AbstractContainerScreen<?>) (Object) this, widget.slot(), input);
		}
	}
}
