package purely.improved.mixin;

import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.EnchantmentMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import purely.improved.station.Stations;

/** Enchanting uses up items through a button, so the other players must see it at once too. */
@Mixin(EnchantmentMenu.class)
public class StationEnchantMixin {
	@Inject(method = "clickMenuButton", at = @At("HEAD"))
	private void purelyImproved$before(CallbackInfoReturnable<?> info) {
		Stations.touched((AbstractContainerMenu) (Object) this);
	}

	@Inject(method = "clickMenuButton", at = @At("RETURN"))
	private void purelyImproved$after(CallbackInfoReturnable<?> info) {
		Stations.touched((AbstractContainerMenu) (Object) this);
	}
}
