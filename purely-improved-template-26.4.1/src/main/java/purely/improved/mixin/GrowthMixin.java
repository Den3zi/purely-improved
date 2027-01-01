package purely.improved.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import purely.improved.config.ModConfig;
import purely.improved.world.Growth;

/** Plants get extra random ticks in rain and lose some in snow. */
@Mixin(BlockBehaviour.BlockStateBase.class)
public class GrowthMixin {
	@Unique
	private static boolean purelyImproved$extra;

	@Inject(method = "randomTick", at = @At("HEAD"), cancellable = true)
	private void purelyImproved$snow(CallbackInfo info, @Local(argsOnly = true) ServerLevel level,
			@Local(argsOnly = true) BlockPos pos, @Local(argsOnly = true) RandomSource random) {
		if (purelyImproved$applies() && Growth.speed(level, pos) < 1.0 && random.nextBoolean()) {
			info.cancel();
		}
	}

	@Inject(method = "randomTick", at = @At("RETURN"))
	private void purelyImproved$rain(CallbackInfo info, @Local(argsOnly = true) ServerLevel level,
			@Local(argsOnly = true) BlockPos pos, @Local(argsOnly = true) RandomSource random) {
		if (purelyImproved$extra || !purelyImproved$applies() || Growth.speed(level, pos) <= 1.0 || !random.nextBoolean()) return;

		BlockState now = level.getBlockState(pos);

		if (Growth.isPlant(now)) {
			purelyImproved$extra = true;
			now.randomTick(level, pos, random);
			purelyImproved$extra = false;
		}
	}

	@Unique
	private boolean purelyImproved$applies() {
		return ModConfig.get().weatherGrowth && Growth.isPlant((BlockState) (Object) this);
	}
}
