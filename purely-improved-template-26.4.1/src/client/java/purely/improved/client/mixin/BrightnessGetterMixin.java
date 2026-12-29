package purely.improved.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.core.BlockPos;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.level.BlockAndLightGetter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import purely.improved.client.light.DynamicLights;

/** Adds dynamic light to the light used when drawing blocks. */
@Mixin(LightCoordsUtil.BrightnessGetter.class)
public interface BrightnessGetterMixin {
	@ModifyReturnValue(method = "lambda$static$0", at = @At("RETURN"))
	private static int purelyImproved$addLight(int original, BlockAndLightGetter level, BlockPos pos) {
		if (level.getBlockState(pos).isSolidRender()) {
			return original;
		}

		double light = DynamicLights.lightAt(pos);

		if (light <= LightCoordsUtil.block(original)) {
			return original;
		}

		return (original & 0xfff00000) | ((int) (light * 16.0) & 0x000fffff);
	}
}
