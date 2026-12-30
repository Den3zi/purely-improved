package purely.improved.client.fire;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.sprite.SpriteId;
import net.minecraft.resources.Identifier;
import purely.improved.fire.FireTypes;

/** The flame textures drawn over a burning entity. */
public final class FlameSprites {
	private FlameSprites() {
	}

	public static boolean isSpecial(FireTypes.FireType type) {
		return !type.texture().isEmpty();
	}

	public static TextureAtlasSprite get(FireTypes.FireType type, int layer) {
		return Minecraft.getInstance().getAtlasManager()
				.get(new SpriteId(TextureAtlas.LOCATION_BLOCKS, Identifier.parse(type.texture() + "_" + layer)));
	}
}
