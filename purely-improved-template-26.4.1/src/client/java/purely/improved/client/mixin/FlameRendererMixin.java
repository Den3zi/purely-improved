package purely.improved.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.feature.FlameFeatureRenderer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import purely.improved.client.fire.FireTyped;
import purely.improved.client.fire.FlameSprites;
import purely.improved.fire.FireTypes;

/** Coloured flames on mobs and other players. */
@Mixin(FlameFeatureRenderer.class)
public class FlameRendererMixin {
	@WrapOperation(method = "buildGroup", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/renderer/feature/FlameFeatureRenderer;prepare(Lnet/minecraft/client/renderer/feature/FlameFeatureRenderer$Submit;Lcom/mojang/blaze3d/vertex/VertexConsumer;Lnet/minecraft/client/renderer/texture/TextureAtlasSprite;Lnet/minecraft/client/renderer/texture/TextureAtlasSprite;)V"))
	private void purelyImproved$colour(FlameFeatureRenderer renderer, FlameFeatureRenderer.Submit submit, VertexConsumer buffer,
			TextureAtlasSprite first, TextureAtlasSprite second, Operation<Void> original) {
		FireTypes.FireType type = ((FireTyped) submit.entityRenderState()).purelyImproved$getFireType();

		if (FlameSprites.isSpecial(type)) {
			first = FlameSprites.get(type, 0);
			second = FlameSprites.get(type, 1);
		}

		original.call(renderer, submit, buffer, first, second);
	}
}
