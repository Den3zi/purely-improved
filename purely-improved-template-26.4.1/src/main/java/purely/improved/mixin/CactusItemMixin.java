package purely.improved.mixin;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import purely.improved.config.ModConfig;

/** A cactus no longer destroys dropped items. */
@Mixin(ItemEntity.class)
public class CactusItemMixin {
	@Inject(method = "hurtServer", at = @At("HEAD"), cancellable = true)
	private void purelyImproved$ignoreCactus(ServerLevel level, DamageSource source, float amount,
			CallbackInfoReturnable<Boolean> info) {
		if (ModConfig.get().cactusKeepsItems && source.is(DamageTypes.CACTUS)) {
			info.setReturnValue(false);
		}
	}
}
