package purely.improved.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Set;

/** Rain speeds plants up by half, snow slows them down by half. Only under the open sky. */
public final class Growth {
	private static final Set<String> PLANTS = Set.of("wheat", "carrots", "potatoes", "beetroots", "torchflower_crop",
			"pitcher_crop", "melon_stem", "pumpkin_stem", "cactus", "sugar_cane", "bamboo", "bamboo_sapling",
			"sweet_berry_bush", "cocoa", "mangrove_propagule");

	private Growth() {
	}

	public static String name(BlockState state) {
		return BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
	}

	public static boolean isPlant(BlockState state) {
		String name = name(state);
		return PLANTS.contains(name) || name.endsWith("_sapling");
	}

	/** 1.5 in rain, 0.5 in snow, otherwise 1. */
	public static double speed(Level level, BlockPos pos) {
		if (!level.isRaining() || !level.canSeeSky(pos.above())) return 1.0;

		Biome.Precipitation falling = level.getBiome(pos).value().getPrecipitationAt(pos, level.getSeaLevel());

		if (falling == Biome.Precipitation.SNOW) return 0.5;

		return falling == Biome.Precipitation.RAIN ? 1.5 : 1.0;
	}
}
