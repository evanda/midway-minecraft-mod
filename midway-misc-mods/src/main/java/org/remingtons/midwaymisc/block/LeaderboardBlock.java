package org.remingtons.midwaymisc.block;

import eu.pb4.polymer.blocks.api.PolymerTexturedBlock;
import net.fabricmc.fabric.api.networking.v1.context.PacketContext;
import eu.pb4.polymer.blocks.api.BlockModelType;
import eu.pb4.polymer.virtualentity.api.BlockWithElementHolder;
import eu.pb4.polymer.virtualentity.api.ElementHolder;
import java.util.Map;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import org.remingtons.midwaymisc.poly.Models;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A board that shows a course's top 10 times. Link it with the Course Wand. FACING is the way the board faces. */
public class LeaderboardBlock extends HorizontalDirectionalBlock implements EntityBlock, PolymerTexturedBlock, BlockWithElementHolder {
	/** What plain games see: an open trapdoor against the same wall, drawn with the board model. */
	private static final Map<Direction, BlockState> CLIENT_STATES = Models.byFacing(
			d -> BlockModelType.getTrapdoor(d, false), Identifier.fromNamespaceAndPath("midway_misc", "block/leaderboard"));

	private static final VoxelShape[] SHAPES = {
			Block.box(0, 0, 0, 16, 16, 2), // south-facing board on a north wall... indexed by 2D data value
			Block.box(14, 0, 0, 16, 16, 16),
			Block.box(0, 0, 14, 16, 16, 16),
			Block.box(0, 0, 0, 2, 16, 16)
	};

	public LeaderboardBlock(Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		Direction face = context.getClickedFace();
		Direction facing = face.getAxis().isHorizontal() ? face : context.getHorizontalDirection().getOpposite();
		return defaultBlockState().setValue(FACING, facing);
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		// 2D data values: south 0, west 1, north 2, east 3; the board sits against the wall behind it
		return SHAPES[state.getValue(FACING).get2DDataValue()];
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new LeaderboardBlockEntity(pos, state);
	}

	@Override
	public BlockState getPolymerBlockState(BlockState state, PacketContext context) {
		return CLIENT_STATES.get(state.getValue(FACING));
	}

	@Override
	public ElementHolder createElementHolder(ServerLevel level, BlockPos pos, BlockState state) {
		return new LeaderboardText(level, pos, state.getValue(FACING));
	}

	@Override
	public boolean tickElementHolder(ServerLevel level, BlockPos pos, BlockState state) {
		return true;
	}
}
