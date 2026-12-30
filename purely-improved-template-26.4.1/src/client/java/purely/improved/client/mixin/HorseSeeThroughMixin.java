package purely.improved.client.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import purely.improved.mount.Horses;

/** Looking down from a horse makes it see-through. */
@Mixin(LivingEntityRenderer.class)
public class HorseSeeThroughMixin {
	@Inject(method = "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V",
			at = @At("RETURN"))
	private void purelyImproved$fade(CallbackInfo info, @Local(argsOnly = true) LivingEntity entity,
			@Local(argsOnly = true) LivingEntityRenderState state) {
		Minecraft client = Minecraft.getInstance();

		if (client.player != null && client.player.getVehicle() == entity && client.player.getXRot() > 60
				&& Horses.isRiddenHorse(entity)) {
			// Invisible but still visible to this player is how the game draws things see-through.
			state.isInvisible = true;
			state.isInvisibleToPlayer = false;
		}
	}
}
