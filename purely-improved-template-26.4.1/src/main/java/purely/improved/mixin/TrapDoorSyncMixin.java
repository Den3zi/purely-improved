package purely.improved.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalBooleanRef;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import purely.improved.world.PairedDoors;

/** Tells the partners when a click or redstone opened or closed this block. */
@Mixin(TrapDoorBlock.class)
public class TrapDoorSyncMixin {
	@Unique
	private static boolean purelyImproved$isOpen(Level level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		return state.hasProperty(BlockStateProperties.OPEN) && state.getValue(BlockStateProperties.OPEN);
	}

	@Inject(method = "useWithoutItem", at = @At("HEAD"))
	private void purelyImproved$beforeUse(CallbackInfoReturnable<?> info, @Local(argsOnly = true) Level level,
			@Local(argsOnly = true) BlockPos pos, @Share("open") LocalBooleanRef open) {
		open.set(purelyImproved$isOpen(level, pos));
	}

	@Inject(method = "useWithoutItem", at = @At("RETURN"))
	private void purelyImproved$afterUse(CallbackInfoReturnable<?> info, @Local(argsOnly = true) Level level,
			@Local(argsOnly = true) BlockPos pos, @Share("open") LocalBooleanRef open) {
		if (open.get() != purelyImproved$isOpen(level, pos)) {
			PairedDoors.syncTrapdoors(level, pos);
		}
	}

	@Inject(method = "neighborChanged", at = @At("HEAD"))
	private void purelyImproved$beforeRedstone(CallbackInfo info, @Local(argsOnly = true) Level level,
			@Local(argsOnly = true) BlockPos pos, @Share("open") LocalBooleanRef open) {
		open.set(purelyImproved$isOpen(level, pos));
	}

	@Inject(method = "neighborChanged", at = @At("RETURN"))
	private void purelyImproved$afterRedstone(CallbackInfo info, @Local(argsOnly = true) Level level,
			@Local(argsOnly = true) BlockPos pos, @Share("open") LocalBooleanRef open) {
		if (open.get() != purelyImproved$isOpen(level, pos)) {
			PairedDoors.syncTrapdoors(level, pos);
		}
	}
}
