package purely.improved.client.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import purely.improved.client.fire.FireTyped;
import purely.improved.config.ModConfig;
import purely.improved.fire.FireTypes;

@Mixin(EntityRenderer.class)
public class FireExtractMixin {
	@Inject(method = "extractRenderState", at = @At("RETURN"))
	private void purelyImproved$rememberFire(CallbackInfo info, @Local(argsOnly = true) Entity entity,
			@Local(argsOnly = true) EntityRenderState state) {
		((FireTyped) state).purelyImproved$setFireType(
				ModConfig.get().colouredFire ? FireTypes.of(entity) : FireTypes.NORMAL);
	}
}
