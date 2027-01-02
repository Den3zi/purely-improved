package purely.improved.mixin;

import net.minecraft.world.inventory.AbstractContainerMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import purely.improved.station.Stations;

@Mixin(AbstractContainerMenu.class)
public class StationMenuMixin {
	@Inject(method = "clicked", at = @At("HEAD"))
	private void purelyImproved$beforeClick(CallbackInfo info) {
		Stations.touched((AbstractContainerMenu) (Object) this);
	}

	@Inject(method = "clicked", at = @At("RETURN"))
	private void purelyImproved$afterClick(CallbackInfo info) {
		Stations.touched((AbstractContainerMenu) (Object) this);
	}

	// Runs before the subclass hands the input items back to the player.
	@Inject(method = "removed", at = @At("HEAD"))
	private void purelyImproved$keepItems(CallbackInfo info) {
		Stations.closing((AbstractContainerMenu) (Object) this);
	}
}
