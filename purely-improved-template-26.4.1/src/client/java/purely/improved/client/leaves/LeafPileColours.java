package purely.improved.client.leaves;

import net.fabricmc.fabric.api.client.rendering.v1.BlockColorRegistry;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.core.BlockPos;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import purely.improved.leaves.LeafPileBlock;
import purely.improved.leaves.LeafPiles;

import java.util.List;
import java.util.Map;

/** Leaf textures are grey, so they get the same colour as the leaves of that tree. */
public final class LeafPileColours {
	// Trees with one fixed colour. The others follow the biome.
	private static final Map<String, Integer> FIXED = Map.of("spruce", 0xFF619961, "birch", 0xFF80A755);
	private static final List<String> BIOME = List.of("oak", "jungle", "acacia", "dark_oak", "mangrove");

	private LeafPileColours() {
	}

	public static void register() {
		for (LeafPileBlock block : LeafPiles.ALL) {
			var id = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(block);

			// Piles of other mods bring their own colours.
			if (!id.getNamespace().equals(purely.improved.PurelyImproved.MOD_ID)) continue;

			String path = id.getPath();
			String wood = path.substring("leaf_pile_".length());

			if (!FIXED.containsKey(wood) && !BIOME.contains(wood)) continue;

			int fallback = FIXED.getOrDefault(wood, 0xFF48B518);
			BlockColorRegistry.register(List.of(new BlockTintSource() {
				@Override
				public int color(BlockState state) {
					return fallback;
				}

				@Override
				public int colorInWorld(BlockState state, BlockAndTintGetter level, BlockPos pos) {
					return FIXED.containsKey(wood) ? fallback : 0xFF000000 | BiomeColors.getAverageFoliageColor(level, pos);
				}
			}), block);
		}
	}
}
