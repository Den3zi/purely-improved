package purely.improved.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import purely.improved.client.zoom.SpyglassZoom;

/** The extra zoom steps. Applied to the final value, because the game limits its own zoom to x10. */
@Mixin(Camera.class)
public class SpyglassCameraMixin {
	@ModifyReturnValue(method = "calculateFov", at = @At("RETURN"))
	private float purelyImproved$zoom(float original) {
		Minecraft client = Minecraft.getInstance();

		if (SpyglassZoom.isActive(client.player) && client.options.getCameraType().isFirstPerson()) {
			return original / SpyglassZoom.factor();
		}

		return original;
	}
}
