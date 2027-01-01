package purely.improved.mixin;

import purely.improved.api.PurelyTags;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import purely.improved.mount.Horses;

/** A ridden horse and its rider can pass through leaves. */
@Mixin(BlockBehaviour.BlockStateBase.class)
public class HorseLeavesMixin {
	@ModifyReturnValue(method = "getCollisionShape(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/phys/shapes/CollisionContext;)Lnet/minecraft/world/phys/shapes/VoxelShape;",
			at = @At("RETURN"))
	private VoxelShape purelyImproved$throughLeaves(VoxelShape original, BlockGetter level, BlockPos pos, CollisionContext context) {
		if (((BlockBehaviour.BlockStateBase) (Object) this).getBlock() instanceof LeavesBlock
				&& context instanceof EntityCollisionContext entityContext) {
			Entity entity = entityContext.getEntity();

			Entity mount = entity != null && entity.getVehicle() != null ? entity.getVehicle() : entity;

			if (mount != null && Horses.isRiddenHorse(mount) && Horses.has(mount, PurelyTags.MOUNT_LEAVES)) {
				return Shapes.empty();
			}
		}

		return original;
	}
}
