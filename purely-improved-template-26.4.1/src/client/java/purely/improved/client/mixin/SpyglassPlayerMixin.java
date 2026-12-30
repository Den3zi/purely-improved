package purely.improved.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import purely.improved.client.zoom.SpyglassZoom;

/** Makes the game draw the spyglass view while it is toggled on. */
@Mixin(Player.class)
public class SpyglassPlayerMixin {
	@ModifyReturnValue(method = "isScoping", at = @At("RETURN"))
	private boolean purelyImproved$toggled(boolean original) {
		return original || SpyglassZoom.isActive(this);
	}
}
