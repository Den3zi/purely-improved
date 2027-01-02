package purely.improved.mixin;

import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import purely.improved.station.Stations;

@Mixin(ServerPlayer.class)
public class StationOpenMixin {
	@Inject(method = "openMenu", at = @At("RETURN"))
	private void purelyImproved$opened(CallbackInfoReturnable<?> info) {
		Stations.opened((ServerPlayer) (Object) this);
	}
}
