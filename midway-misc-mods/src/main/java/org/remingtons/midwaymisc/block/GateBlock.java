package org.remingtons.midwaymisc.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A race gate: a 3-wide frame riders pass through. FACING is the way riders travel. The block itself is the
 * middle of the opening; nothing collides with it.
 */
public class GateBlock extends HorizontalDirectionalBlock {
	private static final VoxelShape BASE = Block.box(0, 0, 0, 16, 2, 16);
	public final boolean startFinish;

	public GateBlock(boolean startFinish, Properties properties) {
		super(properties);
		this.startFinish = startFinish;
		registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		return defaultBlockState().setValue(FACING, context.getHorizontalDirection());
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return BASE;
	}

	@Override
	protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return Shapes.empty();
	}

	/**
	 * The gate opening: 3 wide across the travel direction, from one block below the gate block (so a gate placed
	 * just above a rail counts carts on it) to 2.5 blocks above, one block deep.
	 */
	public static AABB opening(int x, int y, int z, Direction facing) {
		if (facing.getAxis() == Direction.Axis.Z) {
			return new AABB(x - 1, y - 1, z, x + 2, y + 2.5, z + 1);
		}
		return new AABB(x, y - 1, z - 1, x + 1, y + 2.5, z + 2);
	}
}
