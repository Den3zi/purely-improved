package purely.improved.leaves;

import net.minecraft.core.BlockPos;
import purely.improved.api.PurelyTags;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Fallable;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.redstone.Orientation;

/** A slab of fallen leaves that falls like sand. Two on top of each other make a full block. */
public class LeafPileBlock extends SlabBlock implements Fallable {
	/** Set on piles that fell from a tree. Piles placed by players stay forever. */
	public static final BooleanProperty FALLEN = BooleanProperty.create("fallen");
	public final Block leaves;

	public LeafPileBlock(Properties properties, Block leaves) {
		super(properties);
		this.leaves = leaves;
		registerDefaultState(defaultBlockState().setValue(FALLEN, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(FALLEN);
	}

	@Override
	protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		// One slab goes after about three days in the game.
		if (!state.getValue(FALLEN) || random.nextInt(53) != 0) return;

		if (state.getValue(TYPE) == SlabType.DOUBLE) {
			level.setBlockAndUpdate(pos, state.setValue(TYPE, SlabType.BOTTOM));
		} else {
			level.removeBlock(pos, false);
		}
	}

	public static void drop(Level level, BlockPos pos, BlockState state) {
		FallingBlockEntity entity = FallingBlockEntity.fall(level, pos, state);
		// Landing on another pile is handled here, not by dropping an item.
		entity.disableDrop();
	}

	@Override
	protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean movedByPiston) {
		level.scheduleTick(pos, this, 2);
	}

	@Override
	protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, Orientation orientation, boolean movedByPiston) {
		level.scheduleTick(pos, this, 2);
	}

	@Override
	protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		if (pos.getY() <= level.getMinY()) return;

		BlockState below = level.getBlockState(pos.below());
		boolean ontoPile = below.getBlock() instanceof LeafPileBlock && below.getValue(TYPE) == SlabType.BOTTOM;

		if (FallingBlock.isFree(below) || below.is(PurelyTags.LEAF_PILE_REPLACEABLE) || ontoPile && state.getValue(TYPE) != SlabType.DOUBLE) {
			BlockState falling = state.getValue(TYPE) == SlabType.TOP ? state.setValue(TYPE, SlabType.BOTTOM) : state;
			drop(level, pos, falling);
		}
	}

	@Override
	public void onBrokenAfterFall(Level level, BlockPos pos, FallingBlockEntity entity) {
		BlockState falling = entity.getBlockState();
		// Soft plants are crushed, so the pile rests on the ground and not on top of them.
		if (level.getBlockState(pos).is(PurelyTags.LEAF_PILE_REPLACEABLE)) {
			level.destroyBlock(pos, true);
		}

		BlockState there = level.getBlockState(pos);
		boolean full = falling.getValue(TYPE) == SlabType.DOUBLE;

		// Any two slabs make one full block; it keeps the colour of the lower one.
		if (there.getBlock() instanceof LeafPileBlock && there.getValue(TYPE) != SlabType.DOUBLE) {
			level.setBlockAndUpdate(pos, there.setValue(TYPE, SlabType.DOUBLE).setValue(WATERLOGGED, false));

			// Half a block is left over if a full one landed on a slab.
			if (full) place(level, pos.above(), falling.setValue(TYPE, SlabType.BOTTOM));
		} else {
			place(level, there.canBeReplaced() ? pos : pos.above(), falling);
		}
	}

	private void place(Level level, BlockPos pos, BlockState state) {
		if (level.getBlockState(pos).canBeReplaced()) {
			level.setBlockAndUpdate(pos, state);
		} else {
			Block.popResource(level, pos, asItem().getDefaultInstance());
		}
	}

	@Override
	public void fallOn(Level level, BlockState state, BlockPos pos, Entity entity, double distance) {
		super.fallOn(level, state, pos, entity, distance * 0.5);
	}
}
