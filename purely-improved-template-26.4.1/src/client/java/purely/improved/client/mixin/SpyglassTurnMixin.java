package purely.improved.client.mixin;

import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import purely.improved.client.zoom.SpyglassZoom;

/** Slows the mouse down as much as the view is zoomed in. */
@Mixin(Entity.class)
public class SpyglassTurnMixin {
	@ModifyVariable(method = "turn", at = @At("HEAD"), argsOnly = true, ordinal = 0)
	private double purelyImproved$slowX(double amount) {
		return SpyglassZoom.isActive(this) ? amount / SpyglassZoom.factor() : amount;
	}

	@ModifyVariable(method = "turn", at = @At("HEAD"), argsOnly = true, ordinal = 1)
	private double purelyImproved$slowY(double amount) {
		return SpyglassZoom.isActive(this) ? amount / SpyglassZoom.factor() : amount;
	}
}
