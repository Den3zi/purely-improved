package purely.improved.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import purely.improved.mount.HorseGear;

/** A horse with our chest has the slot columns a donkey with a chest has. */
@Mixin(AbstractHorse.class)
public class HorseColumnsMixin {
	@ModifyReturnValue(method = "getInventoryColumns", at = @At("RETURN"))
	private int purelyImproved$chestColumns(int original) {
		return original == 0 && HorseGear.hasChest((AbstractHorse) (Object) this) ? HorseGear.COLUMNS : original;
	}
}
