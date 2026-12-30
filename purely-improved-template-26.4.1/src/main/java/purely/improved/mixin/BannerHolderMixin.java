package purely.improved.mixin;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.decoration.ArmorStand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import purely.improved.mount.BoatBanners;

/** The invisible stand holding a boat banner cannot be damaged. */
@Mixin(ArmorStand.class)
public class BannerHolderMixin {
	@Inject(method = "hurtServer", at = @At("HEAD"), cancellable = true)
	private void purelyImproved$protect(ServerLevel level, DamageSource source, float amount,
			CallbackInfoReturnable<Boolean> info) {
		if (BoatBanners.isHolder((ArmorStand) (Object) this)) {
			info.setReturnValue(false);
		}
	}
}
