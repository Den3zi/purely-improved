package purely.improved.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import purely.improved.client.light.DynamicLights;

/** Lights up mobs, players, dropped items and the hand. */
@Mixin(EntityRenderer.class)
public class EntityRendererMixin<T extends Entity> {
	@ModifyReturnValue(method = "getBlockLightLevel", at = @At("RETURN"))
	private int purelyImproved$addLight(int original, T entity, BlockPos pos) {
		return Math.max(original, (int) DynamicLights.lightAt(pos));
	}
}
