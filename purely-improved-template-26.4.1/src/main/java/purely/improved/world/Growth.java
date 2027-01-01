package purely.improved.world;

import purely.improved.api.PurelyTags;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockState;

/** Rain speeds plants up by half, snow slows them down by half. Only under the open sky. */
public final class Growth {
	private Growth() {
	}

	public static boolean isPlant(BlockState state) {
		return state.is(PurelyTags.WEATHER_AFFECTED);
	}

	/** 1.5 in rain, 0.5 in snow, otherwise 1. */
	public static double speed(Level level, BlockPos pos) {
		if (!level.isRaining() || !level.canSeeSky(pos.above())) return 1.0;

		Biome.Precipitation falling = level.getBiome(pos).value().getPrecipitationAt(pos, level.getSeaLevel());

		if (falling == Biome.Precipitation.SNOW) return 0.5;

		return falling == Biome.Precipitation.RAIN ? 1.5 : 1.0;
	}
}
