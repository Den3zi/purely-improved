package purely.improved.mixin;

import purely.improved.api.PurelyTags;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import purely.improved.config.ModConfig;
import purely.improved.leaves.LeafPileBlock;
import purely.improved.leaves.LeafPiles;
import purely.improved.leaves.LeafSupport;

/** Leaves that lost their tree fall down instead of slowly disappearing. */
@Mixin(LeavesBlock.class)
public class LeavesFallMixin {
	@Inject(method = "tick", at = @At("RETURN"))
	private void purelyImproved$fall(CallbackInfo info, @Local(argsOnly = true) ServerLevel level,
			@Local(argsOnly = true) BlockPos pos) {
		BlockState state = level.getBlockState(pos);

		// Distance 7 means no log is close enough any more. Placed leaves are persistent.
		if (!ModConfig.get().leafPiles || !(state.getBlock() instanceof LeavesBlock)
				|| state.is(PurelyTags.LEAVES_NEVER_FALL) || state.getValue(BlockStateProperties.PERSISTENT) || state.getValue(BlockStateProperties.DISTANCE) != 7
				|| state.getValue(BlockStateProperties.WATERLOGGED)) {
			return;
		}

		LeafPileBlock pile = LeafPiles.of(state.getBlock());

		// The distance alone is not reliable for wide crowns: a leaf still joined to a trunk stays.
		if (pile != null && !LeafSupport.hasLog(level, pos, state.getBlock())) {
			// Saplings, sticks and apples, as when leaves decay. Without this trees could not be replanted.
			Block.dropResources(state, level, pos);
			LeafPileBlock.drop(level, pos, pile.defaultBlockState().setValue(LeafPileBlock.FALLEN, true));
		}
	}
}
