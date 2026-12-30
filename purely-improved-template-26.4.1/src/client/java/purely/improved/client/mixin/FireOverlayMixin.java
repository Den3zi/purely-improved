package purely.improved.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.ModelBakery;
import net.minecraft.client.resources.model.sprite.SpriteGetter;
import net.minecraft.client.resources.model.sprite.SpriteId;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import purely.improved.client.fire.FlameSprites;
import purely.improved.config.ModConfig;
import purely.improved.fire.FireTypes;

/** Coloured flames in front of your own eyes. */
@Mixin(ScreenEffectRenderer.class)
public class FireOverlayMixin {
	@WrapOperation(method = "submit", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/resources/model/sprite/SpriteGetter;get(Lnet/minecraft/client/resources/model/sprite/SpriteId;)Lnet/minecraft/client/renderer/texture/TextureAtlasSprite;"))
	private TextureAtlasSprite purelyImproved$colour(SpriteGetter sprites, SpriteId id, Operation<TextureAtlasSprite> original) {
		Minecraft client = Minecraft.getInstance();

		if (id.equals(ModelBakery.FIRE_1) && client.player != null && ModConfig.get().colouredFire) {
			FireTypes.FireType type = FireTypes.of(client.player);

			if (FlameSprites.isSpecial(type)) {
				return FlameSprites.get(type, 1);
			}
		}

		return original.call(sprites, id);
	}
}
