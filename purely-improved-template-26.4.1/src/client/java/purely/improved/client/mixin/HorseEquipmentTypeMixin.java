package purely.improved.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import purely.improved.client.mount.HorseFade;

/** The normal armor drawing cannot be see-through, so it is swapped for the translucent one. */
@Mixin(RenderTypes.class)
public class HorseEquipmentTypeMixin {
	@ModifyReturnValue(method = "armorCutoutNoCull", require = 0, at = @At("RETURN"))
	private static RenderType purelyImproved$translucent(RenderType original, Identifier texture) {
		if (!HorseFade.drawing) return original;

		HorseFade.report("armor texture");
		return RenderTypes.entityTranslucent(texture);
	}
}
