package purely.improved.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.player.AbstractClientPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import purely.improved.client.zoom.SpyglassZoom;

/** Switches off the game's own instant x10, so only the smooth zoom is left. */
@Mixin(AbstractClientPlayer.class)
public class SpyglassModifierMixin {
	@ModifyReturnValue(method = "getFieldOfViewModifier", at = @At("RETURN"))
	private float purelyImproved$noJump(float original) {
		return SpyglassZoom.isActive(this) ? 1.0F : original;
	}
}
