package purely.improved.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import purely.improved.world.ThornProtection;

/** Thorns that armor keeps out do not wear it down every tick. */
@Mixin(Player.class)
public class ThornArmorMixin {
	@Inject(method = "hurtArmor", at = @At("HEAD"), cancellable = true, require = 0)
	private void purelyImproved$spare(CallbackInfo info, @Local(argsOnly = true) DamageSource source) {
		if ((source.is(DamageTypes.CACTUS) || source.is(DamageTypes.SWEET_BERRY_BUSH))
				&& ThornProtection.shields((Player) (Object) this)) {
			info.cancel();
		}
	}
}
