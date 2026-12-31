package purely.improved.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.renderer.entity.layers.EquipmentLayerRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import purely.improved.client.mount.HorseFade;

/** The colour of saddle and armor fades together with the horse. */
@Mixin(EquipmentLayerRenderer.class)
public class HorseEquipmentFadeMixin {
	@ModifyReturnValue(method = "getColorForLayer", require = 0, at = @At("RETURN"))
	private static int purelyImproved$alpha(int original) {
		if (!HorseFade.drawing || original == 0) return original;

		HorseFade.report("armor colour");
		return original & 0x00FFFFFF | HorseFade.ALPHA << 24;
	}
}
