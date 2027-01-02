package purely.improved.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import purely.improved.config.ModConfig;
import purely.improved.leaves.LeafSupport;
import purely.improved.leaves.TreeFelling;

/** Leaves the game is about to let decay fall down instead, for example after a fire. */
@Mixin(LeavesBlock.class)
public class LeavesFallMixin {
	@Inject(method = "randomTick", at = @At("HEAD"), cancellable = true)
	private void purelyImproved$fall(CallbackInfo info, @Local(argsOnly = true) ServerLevel level,
			@Local(argsOnly = true) BlockPos pos) {
		BlockState state = level.getBlockState(pos);

		if (ModConfig.get().leafPiles && state.getBlock() instanceof LeavesBlock
				&& !state.getValue(BlockStateProperties.PERSISTENT) && state.getValue(BlockStateProperties.DISTANCE) == 7
				&& !LeafSupport.hasLog(level, pos, state.getBlock()) && TreeFelling.fall(level, pos)) {
			info.cancel();
		}
	}
}
