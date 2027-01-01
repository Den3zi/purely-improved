package purely.improved.grave;

import purely.improved.api.grave.GraveEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class GraveBlock extends Block implements EntityBlock {
	private static final VoxelShape SHAPE = Block.box(2, 0, 5, 14, 14, 11);

	public GraveBlock(Properties properties) {
		super(properties);
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new GraveBlockEntity(pos, state);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPE;
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (!(player instanceof ServerPlayer serverPlayer)) {
			return InteractionResult.SUCCESS;
		}

		if (level.getBlockEntity(pos) instanceof GraveBlockEntity grave) {
			if (!grave.isOwner(serverPlayer)) {
				serverPlayer.sendSystemMessage(Component.translatable("purely-improved.grave.notOwner"));
			} else if (GraveEvents.ALLOW_LOOT.invoker().allow(serverPlayer, pos)) {
				grave.giveBack(serverPlayer);
				level.removeBlock(pos, false);
				GraveEvents.AFTER_LOOT.invoker().looted(serverPlayer, pos);
			}
		}

		return InteractionResult.SUCCESS_SERVER;
	}

	/** Only creative players can break a grave. Its content must not vanish with it. */
	@Override
	public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
		if (!level.isClientSide() && level.getBlockEntity(pos) instanceof GraveBlockEntity grave) {
			grave.dropAll(level, pos);
		}

		return super.playerWillDestroy(level, pos, state, player);
	}
}
