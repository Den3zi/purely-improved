package purely.improved.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import purely.improved.client.inventory.FlyingItems;

/** Keeps a flying item from being drawn twice. */
@Mixin(SlotWidget.class)
public abstract class SlotWidgetMixin {
	// require = 0: if the game changes here, the item shows twice instead of the game crashing.
	@ModifyExpressionValue(method = "extractWidgetRenderState", require = 0,
			at = @At(value = "INVOKE", target = "Lnet/minecraft/world/inventory/Slot;getItem()Lnet/minecraft/world/item/ItemStack;"))
	private ItemStack purelyImproved$hideArriving(ItemStack original) {
		return FlyingItems.displayed(((SlotWidget) (Object) this).slot(), original);
	}
}
