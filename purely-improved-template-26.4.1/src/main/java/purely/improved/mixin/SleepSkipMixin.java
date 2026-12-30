package purely.improved.mixin;

import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import purely.improved.sleep.SleepCooking;

import java.util.function.BooleanSupplier;

/** Notices how much time a night of sleep skips. */
@Mixin(ServerLevel.class)
public class SleepSkipMixin {
	@Inject(method = "tick", at = @At(value = "INVOKE", target = "moveToTimeMarker"), require = 0)
	private void purelyImproved$before(BooleanSupplier haveTime, CallbackInfo info) {
		SleepCooking.beforeSkip((ServerLevel) (Object) this);
	}

	@Inject(method = "tick", at = @At(value = "INVOKE", target = "wakeUpAllPlayers"), require = 0)
	private void purelyImproved$after(BooleanSupplier haveTime, CallbackInfo info) {
		SleepCooking.afterSkip((ServerLevel) (Object) this);
	}
}
